package dev.c64hobby.emulator

import android.app.Activity
import android.app.AlertDialog
import android.content.ContentValues
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.hardware.input.InputManager
import android.os.Bundle
import android.os.Environment
import android.os.Process
import android.provider.MediaStore
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.io.File

/** Shows one running machine. Lives in its own process, which ends when the machine is closed. */
class EmulatorActivity : Activity(), SurfaceHolder.Callback {
    private lateinit var screen: AspectLayout
    private lateinit var bar: LinearLayout
    private lateinit var corner: LinearLayout
    private lateinit var keyboardFrame: FrameLayout
    private lateinit var keyboard: MachineKeyboard
    private lateinit var keyboardLayout: KeyboardLayout
    private lateinit var joystick: JoystickView
    private lateinit var overlays: FrameLayout
    private lateinit var drawer: MenuDrawer
    private lateinit var diskButton: ImageButton
    private var title: TextView? = null
    private lateinit var speedButton: ImageButton
    private val swapButtons = ArrayList<ImageButton>()

    private lateinit var machine: Machine
    private lateinit var states: States
    private lateinit var roms: Roms
    private lateinit var content: Content
    private lateinit var filters: Filters
    private val settings by lazy { getSharedPreferences("app", MODE_PRIVATE) }

    /** The game that was started, if any. */
    private var game: File? = null
    /** Disks or tapes to swap between, and the one in the drive. */
    private val images = ArrayList<File>()
    private var inserted: File? = null
        set(value) { field = value; showTitle() }

    private var overlay: Overlay? = null
    private var inFront = false
    private var fullscreen = false
    private var lightOn = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        machine = Machine.valueOf(intent.getStringExtra(MACHINE) ?: Machine.C64.name)
        images += intent.getStringArrayExtra(IMAGES).orEmpty().map { File(it) }
        game = images.getOrNull(intent.getIntExtra(START, 0))
        inserted = game
        if (game?.let { swappable(it) } == false) images.clear()
        val system = File(filesDir, "system").apply { mkdirs() }
        val saves = File(filesDir, "saves").apply { mkdirs() }
        states = States(filesDir, machine, game)
        roms = Roms(system, machine)
        roms.unpack(assets)
        content = Content(this, machine)
        filters = Filters(this)
        filters.apply()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        buildViews()

        if (!Host.isRunning()) {
            if (!intent.getBooleanExtra(SAFE, false)) Option.restore(this, machine)
            if (!Host.start(machine.library, system.path, saves.path, game?.path)) finish()
        }
        getSystemService(InputManager::class.java).registerInputDeviceListener(controllers, null)
        if (intent.getBooleanExtra(PROBLEM, false)) toast(getString(
            if (intent.getBooleanExtra(SAFE, false)) R.string.started_safely else R.string.game_stopped))
        screen.post(object : Runnable {
            override fun run() {
                if (isDestroyed) return
                if (!Host.isRunning() && !isFinishing) return finish()
                Host.takeMessage()?.let { toast(it) }
                screen.aspect = Host.aspect()
                if (Host.driveLight() != lightOn) {
                    lightOn = !lightOn
                    diskButton.setImageDrawable(Ui.icon(this@EmulatorActivity, R.drawable.ic_disk,
                        if (lightOn) Ui.ACTIVE else Ui.TEXT))
                }
                followModel()
                screen.postDelayed(this, 200)
            }
        })
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    // The screen

    private fun buildViews() {
        val surface = SurfaceView(this)
        surface.holder.addCallback(this)
        screen = AspectLayout(this).apply { addView(surface) }
        joystick = JoystickView(this)
        keyboardFrame = FrameLayout(this)
        createKeyboard()
        drawer = MenuDrawer(this).apply { onChanged = { updatePause() } }
        overlays = FrameLayout(this)

        bar = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            title = TextView(context).apply {
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.MIDDLE
                textSize = 14f
                setTextColor(Ui.MUTED)
                setPadding(dp(16), 0, dp(16), 0)
            }
            showTitle()
            addView(title, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addIcon(R.drawable.ic_folder, R.string.open_file) { openGame() }
            diskButton = addIcon(R.drawable.ic_disk, R.string.disks) { drawer.show(getString(R.string.disks), disksPage) }
            swapButtons += addIcon(R.drawable.ic_swap, R.string.next_disk) { nextDisk() }
            addIcon(R.drawable.ic_bookmark, R.string.states) { drawer.show(getString(R.string.states), statesPage) }
            addIcon(R.drawable.ic_chip, R.string.machine) { drawer.show(getString(R.string.machine), machinePage) }
            addIcon(R.drawable.ic_joystick, R.string.joystick) { show(JOYSTICK, !shown(JOYSTICK)) }
            addIcon(R.drawable.ic_keyboard, R.string.keyboard) { show(KEYBOARD, !shown(KEYBOARD)) }
            speedButton = addIcon(R.drawable.ic_fast_forward, R.string.fast_forward) { toggleSpeed() }
            addIcon(R.drawable.ic_fullscreen, R.string.fullscreen) { setFullscreen(true) }
            addIcon(R.drawable.ic_menu, R.string.menu) { drawer.show("", rootPage) }
        }
        corner = LinearLayout(this).apply {
            background = GradientDrawable().apply { setColor(Ui.SCRIM); cornerRadius = dp(22).toFloat() }
            swapButtons += addIcon(R.drawable.ic_swap, R.string.next_disk) { nextDisk() }
            addIcon(R.drawable.ic_fullscreen_exit, R.string.leave_fullscreen) { setFullscreen(false) }
            addIcon(R.drawable.ic_menu, R.string.menu) { drawer.show("", rootPage) }
        }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(bar)
            addView(FrameLayout(context).apply {
                addView(screen)
                addView(joystick)
                addView(corner, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.TOP or Gravity.END)
                    .apply { setMargins(dp(8), dp(8), dp(8), dp(8)) })
            }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
            addView(keyboardFrame, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }
        setContentView(FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(column)
            addView(overlays)
            addView(drawer)
            setOnApplyWindowInsetsListener { v, insets ->
                val i = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                v.setPadding(i.left, i.top, i.right, i.bottom)
                insets
            }
        })
        arrange()

        // Only available once the content view is set
        window.insetsController?.apply {
            systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsets.Type.systemBars())
        }
    }

    /** The machine, and the program or the disk in the drive. */
    private fun showTitle() {
        val file = game?.takeUnless { swappable(it) } ?: inserted
        title?.text = listOfNotNull(machine.title, file?.name).joinToString(" · ")
    }

    private fun LinearLayout.addIcon(icon: Int, name: Int, action: () -> Unit): ImageButton {
        val button = Ui.iconButton(context, icon, getString(name), action = action)
        button.isFocusable = false
        addView(button, LinearLayout.LayoutParams(button.dp(46), button.dp(44)))
        return button
    }

    private fun shown(part: String) = settings.getBoolean(part, true)

    private fun show(part: String, value: Boolean) {
        settings.edit().putBoolean(part, value).apply()
        arrange()
    }

    private fun setFullscreen(value: Boolean) {
        fullscreen = value
        arrange()
    }

    /** Shows and hides the parts of the screen according to the current choices. */
    private fun arrange() {
        fun View.showIf(value: Boolean) { visibility = if (value) View.VISIBLE else View.GONE }
        joystick.release()
        keyboard.releaseAll()
        bar.showIf(!fullscreen)
        corner.showIf(fullscreen)
        keyboardFrame.showIf(!fullscreen && shown(KEYBOARD))
        joystick.showIf(shown(JOYSTICK))
        screen.atTop = settings.getBoolean(PICTURE_TOP, false) &&
            resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
        swapButtons.forEach { it.showIf(images.size > 1) }
        speedButton.setImageDrawable(Ui.icon(this, R.drawable.ic_fast_forward,
            if (Host.isFastForward()) Ui.ACTIVE else Ui.TEXT))
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        arrange()
    }

    private fun createKeyboard() {
        keyboardLayout = modelKeyboard()
        keyboard = MachineKeyboard(this, keyboardLayout, keyboardStyle).apply { onEightyColumns = ::setEightyColumns }
        keyboardFrame.removeAllViews()
        keyboardFrame.addView(keyboard)
    }

    private fun modelKeyboard() =
        machine.keyboard(machine.modelOption?.let { key -> Option.all().find { it.key == key }?.current })

    /** Another model of the machine can have another keyboard. */
    private fun followModel() {
        if (modelKeyboard() == keyboardLayout) return
        keyboard.releaseAll()
        createKeyboard()
    }

    /** The 40/80 key is the core's video output setting, so it stays as it was left, like the real key. */
    private fun setEightyColumns(on: Boolean) {
        Option.set(this, machine, VIDEO_OUTPUT, if (on) "VDC" else "VICII")
        toast(getString(if (on) R.string.eighty_columns else R.string.forty_columns))
    }

    private fun showEightyColumns() {
        if (machine == Machine.C128) keyboard.eightyColumns =
            Option.all().find { it.key == VIDEO_OUTPUT }?.current == "VDC"
    }

    private val keyboardStyle get() =
        keyboardLayout.styles.run { find { it.name == settings.getString(keyboardStyleKey, null) } ?: first() }

    /** The C64 and its relatives share one choice; the VIC-20 has its own. */
    private val keyboardStyleKey get() =
        if (machine == Machine.VIC20) "${KEYBOARD_STYLE}_${machine.name}" else KEYBOARD_STYLE

    // Screens over the machine

    private fun open(view: View) {
        overlays.removeAllViews()
        overlays.addView(view, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        overlay = view as Overlay
        updatePause()
    }

    private fun closeOverlay() {
        currentFocus?.let {
            getSystemService(android.view.inputmethod.InputMethodManager::class.java)
                .hideSoftInputFromWindow(it.windowToken, 0)
        }
        overlays.removeAllViews()
        overlay = null
        updatePause()
    }

    private val menuOpen get() = overlay != null || drawer.isOpen

    private fun updatePause() {
        if (menuOpen) {
            keyboard.releaseAll()
            joystick.release()
        } else showEightyColumns()
        Host.setPaused(!inFront || menuOpen)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when {
            drawer.back() -> Unit
            overlay != null -> if (overlay?.back() == false) closeOverlay()
            fullscreen -> setFullscreen(false)
            else -> drawer.show("", rootPage)
        }
    }

    // Menu pages

    private val rootPage: Page = {
        item(getString(R.string.open_file) + "…", R.drawable.ic_folder) { openGame() }
        if (recents().isNotEmpty()) submenu(getString(R.string.open_recent), R.drawable.ic_history, page = recentPage)
        submenu(getString(R.string.disks) + "…", R.drawable.ic_disk, inserted?.takeIf { swappable(it) }?.name, disksPage)
        if (machine.hasCartridges) submenu(getString(R.string.cartridge) + "…", R.drawable.ic_card, cartridge(), cartridgePage)
        submenu(getString(R.string.machine) + "…", R.drawable.ic_chip, "${machine.title}, ${machine.detail}", machinePage)
        submenu(getString(R.string.states) + "…", R.drawable.ic_bookmark, page = statesPage)
        submenu(getString(R.string.reset) + "…", R.drawable.ic_reset, page = resetPage)
        item(getString(R.string.save_picture), R.drawable.ic_camera) { savePicture() }
        rule()
        submenu(getString(R.string.controls) + "…", R.drawable.ic_controls, page = controlsPage)
        item(getString(R.string.settings) + "…", R.drawable.ic_settings) { openSettings() }
        item(getString(R.string.about), R.drawable.ic_info) { about() }
        rule()
        item(getString(R.string.quit), R.drawable.ic_quit) { setResult(QUIT); finish() }
    }

    private val recentPage: Page = {
        for (pick in recents()) item(pick.name, R.drawable.ic_file, pick.entry?.let { pick.file.name }) { start(pick) }
    }

    private val disksPage: Page = {
        for (image in images) choice(Files.stem(image.name), image == inserted) { insert(image) }
        if (images.isEmpty()) note(getString(R.string.no_disks))
        else rule()
        if (images.size > 1) item(getString(R.string.next_disk), R.drawable.ic_swap) { nextDisk() }
        item(getString(R.string.insert_other), R.drawable.ic_folder) {
            browse(R.string.insert_other, { Files.isFloppy(it) || Files.isTape(it) }) { pick ->
                working({ content.prepare(pick) }) { set ->
                    set.images.forEach { if (it !in images) images += it }
                    closeOverlay()
                    insert(set.images[set.start])
                }
            }
        }
        if (inserted?.let { swappable(it) } == true) item(getString(R.string.eject), R.drawable.ic_eject) {
            if (Host.eject()) { inserted = null; toast(getString(R.string.ejected)) }
        }
    }

    private val machinePage: Page = {
        for (m in Machine.entries) choice(m.title, m == machine, m.detail) {
            if (m != machine) relaunch(Intent().putExtra(MACHINE, m.name))
        }
    }

    private val statesPage: Page = {
        item(getString(R.string.save_state), R.drawable.ic_save) { save(false) }
        item(getString(R.string.load_state) + "…", R.drawable.ic_load) {
            open(StatesScreen(this@EmulatorActivity, states, ::closeOverlay) { state ->
                closeOverlay()
                loaded(Host.loadState(state.path))
            })
        }
        rule()
        item(getString(R.string.quick_save), R.drawable.ic_save) { save(true) }
        if (states.hasQuick) item(getString(R.string.quick_load), R.drawable.ic_load) { loaded(states.loadQuick()) }
    }

    private val resetPage: Page = {
        if (game != null) item(getString(R.string.restart_game), R.drawable.ic_reset, getString(R.string.restart_detail)) {
            Host.reset()
            inserted = game
        }
        item(getString(R.string.soft_reset), R.drawable.ic_reset, getString(R.string.soft_detail)) { Host.resetMachine(1) }
        item(getString(R.string.hard_reset), R.drawable.ic_reset, getString(R.string.hard_detail)) { Host.resetMachine(2) }
    }

    private val controlsPage: Page = {
        val port = Option.all().find { it.key == "vice_joyport" }
        toggle(getString(if (shown(JOYSTICK)) R.string.hide_joystick else R.string.show_joystick), R.drawable.ic_joystick) {
            show(JOYSTICK, !shown(JOYSTICK))
        }
        toggle(getString(if (shown(KEYBOARD)) R.string.hide_keyboard else R.string.show_keyboard), R.drawable.ic_keyboard) {
            show(KEYBOARD, !shown(KEYBOARD))
        }
        if (port != null) item(getString(R.string.joystick_port, port.current), R.drawable.ic_swap,
            getString(R.string.joystick_port_detail)) {
            Option.set(this@EmulatorActivity, machine, port.key, if (port.current == "1") "2" else "1")
        }
        submenu(getString(R.string.joystick_style), R.drawable.ic_controls, page = stylePage)
        item(getString(R.string.move_joystick) + "…", R.drawable.ic_joystick) { moveJoystick() }
        if (keyboardLayout.styles.size > 1) submenu(getString(R.string.keyboard_style), R.drawable.ic_keyboard, page = keyboardPage)
    }

    private val stylePage: Page = {
        for (style in JoystickView.Style.entries) choice(styleName(style), style == joystick.style) {
            joystick.style = style
            refreshSettings()
        }
    }

    private fun styleName(style: JoystickView.Style) = resources.getStringArray(R.array.joystick_styles)[style.ordinal]

    private fun moveJoystick() {
        show(JOYSTICK, true)
        open(JoystickMover(this, joystick, ::closeOverlay))
    }

    private val filterPage: Page = {
        for (filter in filters.all()) choice(filter.title, filter.id == filters.current, filter.detail, stay = true,
            remove = if (!filter.added) null else ({ filters.remove(filter.id); drawer.refresh() })) {
            if (!filters.choose(filter.id)) toast(getString(R.string.filter_failed))
        }
        rule()
        item(getString(R.string.add_filter), R.drawable.ic_folder) {
            browse(R.string.add_filter, { it.endsWith(".glsl", true) }) { pick ->
                working({ filters.add(pick.name, content.bytes(pick, 1 shl 20)) }) { id ->
                    closeOverlay()
                    if (!filters.choose(id)) {
                        filters.remove(id)
                        toast(getString(R.string.filter_failed))
                    }
                    showFilters()
                }
            }
        }
        note(getString(R.string.filter_note))
    }

    /** The machine stays in view beside the list, to compare the filters. */
    private fun showFilters() {
        closeOverlay()
        drawer.show(getString(R.string.filter), filterPage, dim = false)
    }

    private val positionPage: Page = {
        val atTop = settings.getBoolean(PICTURE_TOP, false)
        for (top in listOf(false, true)) choice(positionName(top), top == atTop) {
            show(PICTURE_TOP, top)
            refreshSettings()
        }
    }

    private fun positionName(top: Boolean) = getString(if (top) R.string.position_top else R.string.position_middle)

    private val keyboardPage: Page = {
        for (style in keyboardLayout.styles) {
            choice(getString(style.title), style == keyboardStyle) {
                settings.edit().putString(keyboardStyleKey, style.name).apply()
                keyboard.releaseAll()
                createKeyboard()
                refreshSettings()
            }
        }
    }

    private val cartridgePage: Page = {
        val current = Option.all().find { it.key == CARTRIDGE }?.current ?: "none"
        choice(getString(R.string.no_cartridge), current == "none") { useCartridge("none") }
        for (name in roms.cartridges()) choice(Files.stem(name), name == current, remove = {
            if (name == current) useCartridge("none")
            roms.removeCartridge(name)
            drawer.refresh()
        }) { useCartridge(name) }
        rule()
        item(getString(R.string.add_cartridge), R.drawable.ic_folder) {
            browse(R.string.add_cartridge, { if (machine == Machine.VIC20) Files.isMemory(it) else Files.isCartridge(it) }) { pick ->
                working({ roms.addCartridge(pick.name, content.bytes(pick, 32 shl 20)) }) { name ->
                    closeOverlay()
                    useCartridge(name)
                }
            }
        }
        if (current != "none" || game?.let { Files.isCartridge(it.name) } == true) {
            item(getString(R.string.freeze), R.drawable.ic_bolt, getString(R.string.freeze_detail)) { Host.resetMachine(3) }
        }
        note(getString(R.string.cartridge_note))
    }

    private val jiffyPage: Page = {
        val on = jiffyOn()
        if (roms.jiffyReady) toggle(getString(if (on) R.string.jiffy_turn_off else R.string.jiffy_turn_on),
            if (on) R.drawable.ic_tick else R.drawable.ic_bolt, getString(R.string.jiffy_restarts)) { setJiffy(!on) }
        else note(getString(R.string.jiffy_missing))
        rule()
        for (rom in roms.jiffy) {
            val there = roms.has(rom)
            val detail = getString(when {
                there -> R.string.file_added
                rom.needed -> R.string.file_needed
                else -> R.string.file_optional
            })
            item(getString(rom.title), if (there) R.drawable.ic_tick else R.drawable.ic_folder, detail,
                remove = if (!there) null else ({
                    if (rom.needed && jiffyOn()) setJiffy(false)
                    roms.remove(rom)
                    drawer.refresh()
                })) { chooseRom(rom) }
        }
        note(getString(R.string.jiffy_note))
    }

    private fun jiffyOn() = Option.all().find { it.key == JIFFYDOS }?.current == "enabled"

    private fun setJiffy(on: Boolean) {
        val value = if (on) "enabled" else "disabled"
        if (on) Option.set(this, machine, "vice_drive_true_emulation", "enabled")
        if (machine == Machine.SCPU64) Option.set(this, machine, "vice_supercpu_kernal", if (on) "2" else "0")
        Option.set(this, machine, JIFFYDOS, value)
        Host.reset()  // the core reloads its ROMs when it resets
        refreshSettings()
    }

    private fun chooseRom(rom: Roms.Rom) {
        val before = overlay as? View
        browse(getString(R.string.choose_rom, getString(rom.title)), { true }, false) { pick ->
            working({ roms.install(rom, content.bytes(pick)) }) { problem ->
                if (problem != null) return@working toast(getString(problem, getString(rom.title), rom.size / 1024))
                val restart = jiffyOn()
                if (before is SettingsScreen) { open(before); before.refresh() } else closeOverlay()
                drawer.show(getString(R.string.jiffydos), jiffyPage)
                // The core only reads the files when JiffyDOS is switched on
                if (restart) {
                    setJiffy(false)
                    screen.postDelayed({ setJiffy(true); drawer.refresh() }, 500)
                }
            }
        }
    }

    private fun cartridge() = Option.all().find { it.key == CARTRIDGE }?.current?.takeIf { it != "none" }?.let { Files.stem(it) }

    private fun useCartridge(name: String) {
        Option.set(this, machine, CARTRIDGE, name)
        refreshSettings()
    }

    private fun refreshSettings() {
        screen.postDelayed({ (overlay as? SettingsScreen)?.refresh() }, 150)
    }

    private fun openSettings() {
        val extras = listOf(
            ExtraSetting(JIFFYDOS, SettingsScreen.Tab.SYSTEM, getString(R.string.jiffydos), {
                getString(if (jiffyOn()) R.string.on else if (roms.jiffyReady) R.string.off else R.string.jiffy_add_files)
            }) { drawer.show(getString(R.string.jiffydos), jiffyPage) },
            ExtraSetting(CARTRIDGE, SettingsScreen.Tab.MEDIA, getString(R.string.cartridge), {
                cartridge() ?: getString(R.string.no_cartridge)
            }) { drawer.show(getString(R.string.cartridge), cartridgePage) },
            ExtraSetting(null, SettingsScreen.Tab.DISPLAY, getString(R.string.filter), { filters.title() }) { showFilters() },
            ExtraSetting(null, SettingsScreen.Tab.DISPLAY, getString(R.string.position), {
                positionName(settings.getBoolean(PICTURE_TOP, false))
            }) { drawer.show(getString(R.string.position), positionPage) },
            ExtraSetting(null, SettingsScreen.Tab.CONTROLS, getString(R.string.controllers), {
                Pad.connected().joinToString().ifEmpty { getString(R.string.no_controllers) }
            }) { runCatching { startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) } },
            ExtraSetting(null, SettingsScreen.Tab.CONTROLS, getString(R.string.joystick_style), { styleName(joystick.style) }) {
                drawer.show(getString(R.string.joystick_style), stylePage)
            },
            ExtraSetting(null, SettingsScreen.Tab.CONTROLS, getString(R.string.move_joystick), {
                getString(R.string.move_detail)
            }) { moveJoystick() },
        ) + if (keyboardLayout.styles.size == 1) emptyList() else listOf(
            ExtraSetting(null, SettingsScreen.Tab.CONTROLS, getString(R.string.keyboard_style), {
                getString(keyboardStyle.title)
            }) { drawer.show(getString(R.string.keyboard_style), keyboardPage) })
        open(SettingsScreen(this, machine, extras, ::closeOverlay))
    }

    // Games and disks

    private fun swappable(file: File) = Files.isFloppy(file.name) || Files.isTape(file.name)

    private fun browse(title: Int, accepts: (String) -> Boolean, onPick: (Pick) -> Unit) =
        browse(getString(title), accepts, false, onPick)

    private fun browse(title: String, accepts: (String) -> Boolean, withRecents: Boolean, onPick: (Pick) -> Unit) =
        open(FileBrowser(this, title, accepts, if (withRecents) recents() else emptyList(), content, onPick, ::closeOverlay))

    private fun openGame() = browse(getString(R.string.open_file), Files::isGame, true) { start(it) }

    /** Runs slow file work off the main thread, then goes on with its result. */
    private fun <T> working(work: () -> T, then: (T) -> Unit) = Thread {
        val result = runCatching(work)
        runOnUiThread {
            if (isDestroyed) return@runOnUiThread
            result.onSuccess(then).onFailure {
                android.util.Log.w("emulator", it)
                toast(getString(R.string.cannot_open))
            }
        }
    }.start()

    private fun start(pick: Pick) = working({ content.prepare(pick) }) { game ->
        val list = (listOf(pick) + recents()).distinct().take(12)
        settings.edit().putString(RECENTS, list.joinToString("\n") { it.save() }).commit()
        relaunch(Intent().putExtra(MACHINE, machine.name).putExtra(START, game.start)
            .putExtra(IMAGES, game.images.map { it.path }.toTypedArray()))
    }

    private fun recents() = settings.getString(RECENTS, null).orEmpty().lines().filter { it.isNotEmpty() }.map { Pick.load(it) }

    /** Ends this machine; MainActivity starts the next one. */
    private fun relaunch(next: Intent) {
        setResult(RESULT_OK, next)
        finish()
    }

    private fun insert(image: File) {
        if (Host.insertImage(image.path)) {
            inserted = image
            toast(getString(R.string.inserted, Files.stem(image.name)))
        } else toast(getString(R.string.cannot_open))
        arrange()
    }

    private fun nextDisk() {
        if (images.isNotEmpty()) insert(images[(images.indexOf(inserted) + 1) % images.size])
    }

    private fun save(quick: Boolean) = toast(getString(if (states.save(quick)) R.string.state_saved else R.string.state_failed))

    private fun loaded(ok: Boolean) {
        if (!ok) return toast(getString(R.string.state_failed))
        // A state remembers which disk was in the drive
        Host.insertedImage()?.let { path -> images.find { it.path == path }?.let { inserted = it } }
    }

    private fun toggleSpeed() {
        Host.setFastForward(!Host.isFastForward())
        arrange()
    }

    private fun savePicture() {
        val picture = States.screenshot() ?: return
        working({
            val name = "${game?.let { Files.stem(it.name) } ?: machine.title} ${System.currentTimeMillis()}.png"
            val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/C64Hobby")
            }) ?: throw java.io.IOException("no media store")
            // Twice the size: phones and tablets smooth small pictures into a blur
            val large = Bitmap.createScaledBitmap(picture, picture.width * 2, picture.height * 2, false)
            contentResolver.openOutputStream(uri)!!.use { large.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }) { toast(getString(R.string.picture_saved)) }
    }

    private fun about() {
        val version = packageManager.getPackageInfo(packageName, 0).versionName
        AlertDialog.Builder(this).setTitle("${getString(R.string.app_name)} $version")
            .setMessage(R.string.about_text).setPositiveButton(R.string.close, null).show()
    }

    // Life cycle and input

    override fun onResume() {
        super.onResume()
        inFront = true
        (overlay as? FileBrowser)?.refresh()
        refreshSettings()  // a controller may have been paired
        updatePause()
    }

    override fun onPause() {
        inFront = false
        keyboard.releaseAll()
        joystick.release()
        updatePause()
        super.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        getSystemService(InputManager::class.java).unregisterInputDeviceListener(controllers)
        if (isFinishing) {
            Host.stop()
            Process.killProcess(Process.myPid())
        }
    }

    override fun surfaceCreated(holder: SurfaceHolder) = Host.setSurface(holder.surface)
    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Host.redraw()
    override fun surfaceDestroyed(holder: SurfaceHolder) = Host.setSurface(null)

    private val controllers = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(id: Int) {
            val device = InputDevice.getDevice(id)
            if (Pad.isController(device)) toast(getString(R.string.controller_connected, device!!.name))
            refreshSettings()
        }
        override fun onInputDeviceRemoved(id: Int) {
            Pad.forget(id)
            refreshSettings()
        }
        override fun onInputDeviceChanged(id: Int) = Unit
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (menuOpen) {
            // A gamepad moves through the menus: its A button chooses and B goes back
            val key = when (event.keyCode) {
                KeyEvent.KEYCODE_BUTTON_A -> KeyEvent.KEYCODE_DPAD_CENTER
                KeyEvent.KEYCODE_BUTTON_B -> KeyEvent.KEYCODE_BACK
                else -> event.keyCode
            }
            return super.dispatchKeyEvent(if (key == event.keyCode) event else KeyEvent(event.action, key))
        }
        if (Pad.onKey(event)) return true
        val code = Keys.fromAndroid(event.keyCode)
        if (code == 0) return super.dispatchKeyEvent(event)
        if (event.repeatCount == 0) Host.key(code, event.action == KeyEvent.ACTION_DOWN)
        return true
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent) =
        (!menuOpen && Pad.onMotion(event)) || super.dispatchGenericMotionEvent(event)

    companion object {
        const val MACHINE = "machine"
        const val IMAGES = "images"
        const val START = "start"
        const val PROBLEM = "problem"
        const val SAFE = "safe"
        const val QUIT = RESULT_FIRST_USER
        private const val JIFFYDOS = "vice_jiffydos"
        private const val CARTRIDGE = "vice_cartridge"
        private const val PICTURE_TOP = "picture_top"
        private const val VIDEO_OUTPUT = "vice_c128_video_output"
        private const val KEYBOARD_STYLE = "keyboard_style"
        private const val RECENTS = "recents"
        private const val JOYSTICK = "show_joystick"
        private const val KEYBOARD = "show_keyboard"
    }
}
