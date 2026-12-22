package dev.c64hobby.emulator

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Process
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import java.io.File

/** Shows one running machine. Lives in its own process, which ends when the machine is closed. */
class EmulatorActivity : Activity(), SurfaceHolder.Callback {
    private lateinit var screen: AspectLayout
    private lateinit var keyboardFrame: FrameLayout
    private lateinit var keyboard: KeyboardPanel
    private lateinit var joystick: JoystickView
    private lateinit var machine: Machine
    private var content: File? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        machine = Machine.valueOf(intent.getStringExtra(MACHINE) ?: Machine.C64.name)
        content = intent.getStringExtra(CONTENT)?.let { File(it) }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val surface = SurfaceView(this)
        surface.holder.addCallback(this)
        screen = AspectLayout(this).apply { addView(surface) }
        keyboardFrame = FrameLayout(this)
        createKeyboard()
        joystick = JoystickView(this).apply { visibility = View.GONE }
        val bar = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(TextView(context).apply {
                text = listOfNotNull(machine.title, content?.name).joinToString(": ")
                maxLines = 1
                textSize = 16f
                setTextColor(Color.LTGRAY)
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addButton(R.string.keyboard) {
                joystick.visibility = View.GONE
                keyboardFrame.visibility = if (keyboardFrame.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            }
            addButton(R.string.joystick) {
                keyboard.releaseAll()
                keyboardFrame.visibility = View.GONE
                joystick.visibility = if (joystick.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            }
            addButton(R.string.menu) { showMenu(it) }
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            addView(bar)
            addView(FrameLayout(context).apply {
                addView(screen)
                addView(joystick)
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
            addView(keyboardFrame, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            setOnApplyWindowInsetsListener { v, insets ->
                val i = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                v.setPadding(i.left, i.top, i.right, i.bottom)
                insets
            }
        })

        // Only available once the content view is set
        window.insetsController?.apply {
            systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsets.Type.systemBars())
        }

        val system = File(filesDir, "system").apply { mkdirs() }
        val saves = File(filesDir, "saves").apply { mkdirs() }
        if (!Host.isRunning()) {
            Option.restore(this, machine)
            if (!Host.start(machine.library, system.path, saves.path, content?.path)) finish()
        }
        screen.post(object : Runnable {
            override fun run() {
                if (isDestroyed) return
                if (!Host.isRunning() && !isFinishing) {
                    toast(getString(if (content == null) R.string.stopped else R.string.cannot_open))
                    finish()
                    return
                }
                Host.takeMessage()?.let { toast(it) }
                screen.aspect = Host.aspect()
                screen.postDelayed(this, 250)
            }
        })
    }

    private fun LinearLayout.addButton(label: Int, action: (View) -> Unit) = addView(Button(context).apply {
        setText(label)
        isAllCaps = false
        isFocusable = false
        setOnClickListener { action(it) }
    })

    private val settings get() = getSharedPreferences("app", MODE_PRIVATE)

    private fun createKeyboard() {
        val style = KeyboardStyle.valueOf(settings.getString(KEYBOARD_STYLE, null) ?: KeyboardStyle.BROWN.name)
        val view = if (machine.hasC64Keyboard) C64Keyboard(this, style) else TestKeyboard(this)
        keyboard = view
        keyboardFrame.removeAllViews()
        keyboardFrame.addView(view)
    }

    private fun chooseKeyboardStyle() {
        val current = settings.getString(KEYBOARD_STYLE, null) ?: KeyboardStyle.BROWN.name
        AlertDialog.Builder(this).setTitle(R.string.keyboard_colour)
            .setSingleChoiceItems(R.array.keyboard_colours, KeyboardStyle.valueOf(current).ordinal) { dialog, i ->
                settings.edit().putString(KEYBOARD_STYLE, KeyboardStyle.entries[i].name).apply()
                keyboard.releaseAll()
                createKeyboard()
                dialog.dismiss()
            }.show()
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

    private fun showMenu(anchor: View) {
        val port = Option.all().find { it.key == "vice_joyport" }
        PopupMenu(this, anchor).apply {
            fun item(title: String, action: () -> Unit) =
                menu.add(title).setOnMenuItemClickListener { action(); true }
            item(getString(R.string.open_file)) {
                startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), PICK_FILE)
            }
            if (Host.diskCount() > 1) item(getString(R.string.change_disk)) { chooseDisk() }
            item(getString(R.string.save_state)) {
                toast(getString(if (Host.saveState(stateFile().path)) R.string.state_saved else R.string.state_failed))
            }
            if (stateFile().exists()) item(getString(R.string.load_state)) {
                if (!Host.loadState(stateFile().path)) toast(getString(R.string.state_failed))
            }
            if (port != null) item(getString(R.string.joystick_port, port.current)) {
                Option.set(this@EmulatorActivity, machine, port.key, if (port.current == "1") "2" else "1")
            }
            item(getString(if (Host.isFastForward()) R.string.normal_speed else R.string.fast_forward)) {
                Host.setFastForward(!Host.isFastForward())
            }
            item(getString(R.string.options)) { chooseCategory() }
            item(getString(R.string.reset)) { Host.reset() }
            item(getString(R.string.machines)) { finish() }
        }.show()
    }

    private fun stateFile() = File(File(filesDir, "states/${machine.core}").apply { mkdirs() },
        (content?.let { "${it.parentFile?.name}_${it.name}" } ?: "basic") + ".state")

    private fun chooseDisk() {
        val names = Array(Host.diskCount()) { i -> Host.diskLabel(i).ifEmpty { "${i + 1}" } }
        AlertDialog.Builder(this).setTitle(R.string.change_disk)
            .setSingleChoiceItems(names, Host.diskIndex()) { dialog, i ->
                Host.insertDisk(i)
                dialog.dismiss()
            }.show()
    }

    private fun chooseCategory() {
        val categories = Option.all().map { it.category }.distinct()
        val extra = if (machine.hasC64Keyboard) listOf(getString(R.string.keyboard_colour)) else emptyList()
        AlertDialog.Builder(this).setTitle(R.string.options)
            .setItems((categories + extra).toTypedArray()) { _, i ->
                if (i < categories.size) chooseOption(categories[i]) else chooseKeyboardStyle()
            }
            .setNeutralButton(R.string.restore_defaults) { _, _ -> Option.resetAll(this, machine) }
            .setNegativeButton(R.string.close, null).show()
    }

    private fun chooseOption(category: String) {
        val options = Option.all().filter { it.category == category }
        AlertDialog.Builder(this).setTitle(category)
            .setItems(options.map { "${it.title}: ${it.currentLabel}" }.toTypedArray()) { _, i -> chooseValue(options[i]) }
            .setNegativeButton(R.string.back) { _, _ -> chooseCategory() }.show()
    }

    private fun chooseValue(option: Option) {
        val title = TextView(this).apply {
            text = listOf(option.title, option.info).filter { it.isNotEmpty() }.joinToString("\n\n")
            val pad = (20 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad / 2)
            textSize = 16f
        }
        AlertDialog.Builder(this).setCustomTitle(title)
            .setSingleChoiceItems(option.values.map { it.second }.toTypedArray(),
                option.values.indexOfFirst { it.first == option.current }) { dialog, i ->
                Option.set(this, machine, option.key, option.values[i].first)
                dialog.dismiss()
                // The change is applied at the next frame; other options may appear with it
                screen.postDelayed({ if (!isFinishing) chooseOption(option.category) }, 100)
            }
            .setNegativeButton(R.string.back) { _, _ -> chooseOption(option.category) }.show()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val uri = data?.data
        if (requestCode != PICK_FILE || resultCode != RESULT_OK || uri == null) return
        Thread {
            val file = runCatching { Content.import(this, uri) }.getOrNull()
            runOnUiThread {
                if (file == null) toast(getString(R.string.cannot_open))
                else {
                    // MainActivity starts the machine again with this file
                    setResult(RESULT_OK, Intent().putExtra(MACHINE, machine.name).putExtra(CONTENT, file.path))
                    finish()
                }
            }
        }.start()
    }

    override fun onResume() { super.onResume(); Host.setPaused(false) }

    override fun onPause() {
        keyboard.releaseAll()
        Pad.clear()
        Host.setPaused(true)
        super.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            Host.stop()
            Process.killProcess(Process.myPid())
        }
    }

    override fun surfaceCreated(holder: SurfaceHolder) = Host.setSurface(holder.surface)
    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit
    override fun surfaceDestroyed(holder: SurfaceHolder) = Host.setSurface(null)

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (Pad.onKey(event)) return true
        val code = Keys.fromAndroid(event.keyCode)
        if (code == 0) return super.dispatchKeyEvent(event)
        if (event.repeatCount == 0) Host.key(code, event.action == KeyEvent.ACTION_DOWN)
        return true
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent) =
        Pad.onMotion(event) || super.dispatchGenericMotionEvent(event)

    companion object {
        const val MACHINE = "machine"
        const val CONTENT = "content"
        private const val PICK_FILE = 1
        private const val KEYBOARD_STYLE = "keyboard_style"
    }
}
