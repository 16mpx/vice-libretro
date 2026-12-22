// Runs one VICE libretro core: video to a Surface, sound to AAudio, keys from the UI.
// A process hosts a single core for its whole life, because VICE keeps global state.
#include <aaudio/AAudio.h>
#include <android/log.h>
#include <android/native_window_jni.h>
#include <dlfcn.h>
#include <jni.h>

#include <atomic>
#include <chrono>
#include <condition_variable>
#include <cstdarg>
#include <cstring>
#include <deque>
#include <mutex>
#include <string>
#include <thread>
#include <unordered_map>
#include <vector>

#include "libretro.h"

#define LOG(prio, ...) __android_log_print(prio, "vicehost", __VA_ARGS__)

namespace {

constexpr int KEY_HOLD_FRAMES = 3;  // the emulated machine needs time to see each key change

struct Core {
    decltype(&retro_init) init;
    decltype(&retro_deinit) deinit;
    decltype(&retro_run) run;
    decltype(&retro_reset) reset;
    decltype(&retro_load_game) load_game;
    decltype(&retro_unload_game) unload_game;
    decltype(&retro_get_system_av_info) get_av_info;
    decltype(&retro_set_environment) set_environment;
    decltype(&retro_set_video_refresh) set_video;
    decltype(&retro_set_audio_sample) set_audio;
    decltype(&retro_set_audio_sample_batch) set_audio_batch;
    decltype(&retro_set_input_poll) set_poll;
    decltype(&retro_set_input_state) set_state;
} core;

struct KeyEvent { unsigned code; bool down; };

std::thread emu;
std::atomic<bool> running{false}, paused{false}, reset_requested{false};
std::atomic<float> aspect{4.0f / 3.0f};
std::atomic<long> frames{0};
std::mutex pause_mutex;
std::condition_variable pause_cv;

std::mutex window_mutex;
ANativeWindow *window = nullptr;
int window_w = 0, window_h = 0;

std::mutex key_mutex;
std::deque<KeyEvent> key_queue;
long key_changed_at[RETROK_LAST];
retro_keyboard_event_t key_callback = nullptr;
bool key_state[RETROK_LAST];

std::string system_dir, save_dir;
std::unordered_map<std::string, std::string> options;
std::vector<int16_t> audio_frame;
AAudioStream *audio = nullptr;
int audio_rate = 0;

void core_log(enum retro_log_level level, const char *fmt, ...) {
    if (level == RETRO_LOG_DEBUG) return;
    va_list args;
    va_start(args, fmt);
    __android_log_vprint(level == RETRO_LOG_ERROR ? ANDROID_LOG_ERROR : ANDROID_LOG_INFO, "vice", fmt, args);
    va_end(args);
}

void set_aspect(const retro_game_geometry &g) {
    if (g.aspect_ratio > 0) aspect = g.aspect_ratio;
    else if (g.base_height) aspect = float(g.base_width) / g.base_height;
}

bool environment(unsigned cmd, void *data) {
    switch (cmd) {
        case RETRO_ENVIRONMENT_GET_LOG_INTERFACE:
            static_cast<retro_log_callback *>(data)->log = core_log;
            return true;
        case RETRO_ENVIRONMENT_GET_SYSTEM_DIRECTORY:
            *static_cast<const char **>(data) = system_dir.c_str();
            return true;
        case RETRO_ENVIRONMENT_GET_SAVE_DIRECTORY:
            *static_cast<const char **>(data) = save_dir.c_str();
            return true;
        case RETRO_ENVIRONMENT_SET_PIXEL_FORMAT:
            return *static_cast<retro_pixel_format *>(data) == RETRO_PIXEL_FORMAT_XRGB8888;
        case RETRO_ENVIRONMENT_SET_SUPPORT_NO_GAME:
            return true;
        case RETRO_ENVIRONMENT_SET_KEYBOARD_CALLBACK:
            key_callback = static_cast<retro_keyboard_callback *>(data)->callback;
            return true;
        case RETRO_ENVIRONMENT_SET_VARIABLES:
            // "Description; default|other|..."
            for (auto *v = static_cast<retro_variable *>(data); v->key; v++) {
                const char *values = v->value ? strstr(v->value, "; ") : nullptr;
                if (!values) continue;
                values += 2;
                options.emplace(v->key, std::string(values, strcspn(values, "|")));
            }
            return true;
        case RETRO_ENVIRONMENT_GET_VARIABLE: {
            auto *v = static_cast<retro_variable *>(data);
            auto it = options.find(v->key);
            v->value = it == options.end() ? nullptr : it->second.c_str();
            return v->value != nullptr;
        }
        case RETRO_ENVIRONMENT_GET_VARIABLE_UPDATE:
            *static_cast<bool *>(data) = false;
            return true;
        case RETRO_ENVIRONMENT_SET_GEOMETRY:
            set_aspect(*static_cast<retro_game_geometry *>(data));
            return true;
        case RETRO_ENVIRONMENT_SET_SYSTEM_AV_INFO:
            set_aspect(static_cast<retro_system_av_info *>(data)->geometry);
            return true;
        case RETRO_ENVIRONMENT_SHUTDOWN:
            running = false;
            return true;
        default:
            return false;
    }
}

void video_refresh(const void *data, unsigned w, unsigned h, size_t pitch) {
    if (!data || !w || !h) return;
    std::lock_guard<std::mutex> lock(window_mutex);
    if (!window) return;
    if (window_w != int(w) || window_h != int(h)) {
        ANativeWindow_setBuffersGeometry(window, w, h, WINDOW_FORMAT_RGBX_8888);
        window_w = w;
        window_h = h;
    }
    ANativeWindow_Buffer out;
    if (ANativeWindow_lock(window, &out, nullptr) != 0) return;
    unsigned rows = std::min<unsigned>(h, out.height), cols = std::min<unsigned>(w, out.width);
    for (unsigned y = 0; y < rows; y++) {
        auto *src = reinterpret_cast<const uint32_t *>(static_cast<const uint8_t *>(data) + y * pitch);
        auto *dst = static_cast<uint32_t *>(out.bits) + y * out.stride;
        for (unsigned x = 0; x < cols; x++) {
            uint32_t p = src[x];  // 0x00RRGGBB to bytes R,G,B,X
            dst[x] = 0xff000000u | (p & 0xff) << 16 | (p & 0xff00) | ((p >> 16) & 0xff);
        }
    }
    ANativeWindow_unlockAndPost(window);
}

size_t audio_batch(const int16_t *data, size_t count) {
    audio_frame.insert(audio_frame.end(), data, data + count * 2);
    return count;
}

void audio_sample(int16_t left, int16_t right) {
    audio_frame.push_back(left);
    audio_frame.push_back(right);
}

void input_poll() {
    std::lock_guard<std::mutex> lock(key_mutex);
    while (!key_queue.empty()) {
        KeyEvent e = key_queue.front();
        if (frames - key_changed_at[e.code] < KEY_HOLD_FRAMES) break;
        key_queue.pop_front();
        if (key_state[e.code] == e.down) continue;
        key_state[e.code] = e.down;
        key_changed_at[e.code] = frames;
        if (key_callback) key_callback(e.down, e.code, 0, 0);
    }
}

int16_t input_state(unsigned, unsigned device, unsigned, unsigned id) {
    return device == RETRO_DEVICE_KEYBOARD && id < RETROK_LAST && key_state[id];
}

void close_audio() {
    if (audio) AAudioStream_close(audio);
    audio = nullptr;
}

void open_audio() {
    AAudioStreamBuilder *b;
    if (AAudio_createStreamBuilder(&b) != AAUDIO_OK) return;
    AAudioStreamBuilder_setFormat(b, AAUDIO_FORMAT_PCM_I16);
    AAudioStreamBuilder_setChannelCount(b, 2);
    AAudioStreamBuilder_setSampleRate(b, audio_rate);
    AAudioStreamBuilder_setUsage(b, AAUDIO_USAGE_GAME);
    AAudioStreamBuilder_setBufferCapacityInFrames(b, audio_rate / 8);
    if (AAudioStreamBuilder_openStream(b, &audio) == AAUDIO_OK) {
        AAudioStream_setBufferSizeInFrames(audio, audio_rate / 20);  // 50 ms
        AAudioStream_requestStart(audio);
    } else {
        audio = nullptr;
    }
    AAudioStreamBuilder_delete(b);
}

// Writing blocks while the buffer is full, which keeps the emulation at its real speed.
bool play_audio() {
    if (!audio || audio_frame.empty()) return false;
    int total = int(audio_frame.size() / 2), done = 0;
    while (done < total) {
        aaudio_result_t n = AAudioStream_write(audio, audio_frame.data() + done * 2, total - done, 200000000);
        if (n <= 0) {  // output device changed or stalled
            close_audio();
            return false;
        }
        done += n;
    }
    return true;
}

void emu_loop() {
    core.set_environment(environment);
    core.set_video(video_refresh);
    core.set_audio(audio_sample);
    core.set_audio_batch(audio_batch);
    core.set_poll(input_poll);
    core.set_state(input_state);
    core.init();
    if (!core.load_game(nullptr)) {
        LOG(ANDROID_LOG_ERROR, "core failed to start");
        running = false;
        core.deinit();
        return;
    }
    retro_system_av_info info{};
    core.get_av_info(&info);
    set_aspect(info.geometry);
    audio_rate = int(info.timing.sample_rate);
    double fps = info.timing.fps > 1 ? info.timing.fps : 50;
    LOG(ANDROID_LOG_INFO, "started: %.3f fps, %d Hz", fps, audio_rate);

    using clock = std::chrono::steady_clock;
    auto frame_time = std::chrono::duration_cast<clock::duration>(std::chrono::duration<double>(1 / fps));
    auto next = clock::now();
    long last_open = -1000;
    while (running) {
        if (paused) {
            close_audio();
            std::unique_lock<std::mutex> lock(pause_mutex);
            pause_cv.wait(lock, [] { return !paused || !running; });
            next = clock::now();
            last_open = -1000;
            continue;
        }
        if (!audio && frames - last_open > 50) {
            last_open = frames;
            open_audio();
        }
        if (reset_requested.exchange(false)) core.reset();
        audio_frame.clear();
        core.run();
        frames++;
        next += frame_time;
        if (play_audio()) next = clock::now();
        else std::this_thread::sleep_until(next);
    }
    close_audio();
    core.unload_game();
    core.deinit();
}

template <typename T> bool load(void *lib, T &fn, const char *name) {
    fn = reinterpret_cast<T>(dlsym(lib, name));
    return fn != nullptr;
}

std::string str(JNIEnv *env, jstring s) {
    const char *c = env->GetStringUTFChars(s, nullptr);
    std::string r(c);
    env->ReleaseStringUTFChars(s, c);
    return r;
}

}  // namespace

#define JNI(ret, name) extern "C" JNIEXPORT ret JNICALL Java_dev_c64hobby_emulator_Host_##name

JNI(jboolean, start)(JNIEnv *env, jobject, jstring library, jstring system, jstring save) {
    if (running || emu.joinable()) return false;
    void *lib = dlopen(str(env, library).c_str(), RTLD_NOW | RTLD_LOCAL);
    if (!lib) {
        LOG(ANDROID_LOG_ERROR, "%s", dlerror());
        return false;
    }
    bool ok = load(lib, core.init, "retro_init") && load(lib, core.deinit, "retro_deinit") &&
              load(lib, core.run, "retro_run") && load(lib, core.reset, "retro_reset") &&
              load(lib, core.load_game, "retro_load_game") &&
              load(lib, core.unload_game, "retro_unload_game") &&
              load(lib, core.get_av_info, "retro_get_system_av_info") &&
              load(lib, core.set_environment, "retro_set_environment") &&
              load(lib, core.set_video, "retro_set_video_refresh") &&
              load(lib, core.set_audio, "retro_set_audio_sample") &&
              load(lib, core.set_audio_batch, "retro_set_audio_sample_batch") &&
              load(lib, core.set_poll, "retro_set_input_poll") &&
              load(lib, core.set_state, "retro_set_input_state");
    if (!ok) return false;
    system_dir = str(env, system);
    save_dir = str(env, save);
    options["vice_gfx_colors"] = "24bit";  // Android cores default to 16-bit colour
    for (long &t : key_changed_at) t = -KEY_HOLD_FRAMES;
    running = true;
    emu = std::thread(emu_loop);
    return true;
}

JNI(void, stop)(JNIEnv *, jobject) {
    {
        std::lock_guard<std::mutex> lock(pause_mutex);
        running = false;
    }
    pause_cv.notify_all();
    if (emu.joinable()) emu.join();
}

JNI(void, setPaused)(JNIEnv *, jobject, jboolean value) {
    {
        std::lock_guard<std::mutex> lock(pause_mutex);
        paused = value;
    }
    pause_cv.notify_all();
}

JNI(void, setSurface)(JNIEnv *env, jobject, jobject surface) {
    std::lock_guard<std::mutex> lock(window_mutex);
    if (window) ANativeWindow_release(window);
    window = surface ? ANativeWindow_fromSurface(env, surface) : nullptr;
    window_w = window_h = 0;
}

JNI(void, key)(JNIEnv *, jobject, jint code, jboolean down) {
    if (code <= 0 || code >= RETROK_LAST) return;
    std::lock_guard<std::mutex> lock(key_mutex);
    key_queue.push_back({unsigned(code), bool(down)});
}

JNI(void, reset)(JNIEnv *, jobject) { reset_requested = true; }
JNI(jfloat, aspect)(JNIEnv *, jobject) { return aspect; }
JNI(jboolean, isRunning)(JNIEnv *, jobject) { return running; }
