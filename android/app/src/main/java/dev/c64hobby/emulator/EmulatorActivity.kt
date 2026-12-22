package dev.c64hobby.emulator

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Process
import android.view.Gravity
import android.view.KeyEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.io.File

/** Shows one running machine. Lives in its own process, which ends when the machine is closed. */
class EmulatorActivity : Activity(), SurfaceHolder.Callback {
    private lateinit var screen: AspectLayout
    private lateinit var keyboard: TestKeyboard

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val machine = Machine.valueOf(intent.getStringExtra(MACHINE) ?: Machine.C64.name)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val surface = SurfaceView(this)
        surface.holder.addCallback(this)
        screen = AspectLayout(this).apply { addView(surface) }
        keyboard = TestKeyboard(this)
        val density = resources.displayMetrics.density
        val bar = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(TextView(context).apply {
                text = machine.title
                textSize = 16f
                setTextColor(Color.LTGRAY)
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addButton(R.string.keyboard) {
                keyboard.visibility = if (keyboard.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            }
            addButton(R.string.reset) { Host.reset() }
            addButton(R.string.machines) { finish() }
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            addView(bar)
            addView(screen, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
            addView(keyboard, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (240 * density).toInt()))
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
        if (!Host.isRunning() && !Host.start(machine.library, system.path, saves.path)) finish()
        screen.post(object : Runnable {
            override fun run() {
                if (isDestroyed) return
                screen.aspect = Host.aspect()
                screen.postDelayed(this, 250)
            }
        })
    }

    private fun LinearLayout.addButton(label: Int, action: () -> Unit) = addView(Button(context).apply {
        setText(label)
        isAllCaps = false
        isFocusable = false
        setOnClickListener { action() }
    })

    override fun onResume() { super.onResume(); Host.setPaused(false) }

    override fun onPause() {
        keyboard.releaseAll()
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
        val code = Keys.fromAndroid(event.keyCode)
        if (code == 0) return super.dispatchKeyEvent(event)
        if (event.repeatCount == 0) Host.key(code, event.action == KeyEvent.ACTION_DOWN)
        return true
    }

    companion object { const val MACHINE = "machine" }
}
