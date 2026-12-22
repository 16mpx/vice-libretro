package dev.c64hobby.emulator

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import kotlin.math.abs

/** Combines the touch joystick with a connected gamepad. */
object Pad {
    const val FIRE = 1 shl 0
    const val UP = 1 shl 4
    const val DOWN = 1 shl 5
    const val LEFT = 1 shl 6
    const val RIGHT = 1 shl 7
    const val FIRE2 = 1 shl 8

    private var touch = 0
    private var buttons = 0
    private var hat = 0
    private val sticks = IntArray(4)

    fun setTouch(mask: Int) { touch = mask; send() }

    fun clear() { touch = 0; buttons = 0; hat = 0; sticks.fill(0); send() }

    private fun send() = Host.setPad(touch or buttons or hat, sticks[0], sticks[1], sticks[2], sticks[3])

    fun onKey(event: KeyEvent): Boolean {
        val bit = when (event.keyCode) {
            KeyEvent.KEYCODE_BUTTON_A -> 0
            KeyEvent.KEYCODE_BUTTON_X -> 1
            KeyEvent.KEYCODE_BUTTON_SELECT -> 2
            KeyEvent.KEYCODE_BUTTON_START -> 3
            KeyEvent.KEYCODE_BUTTON_B -> 8
            KeyEvent.KEYCODE_BUTTON_Y -> 9
            KeyEvent.KEYCODE_BUTTON_L1 -> 10
            KeyEvent.KEYCODE_BUTTON_R1 -> 11
            KeyEvent.KEYCODE_BUTTON_L2 -> 12
            KeyEvent.KEYCODE_BUTTON_R2 -> 13
            KeyEvent.KEYCODE_BUTTON_THUMBL -> 14
            KeyEvent.KEYCODE_BUTTON_THUMBR -> 15
            else -> if (!event.isFromSource(InputDevice.SOURCE_GAMEPAD)) -1 else when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_UP -> 4
                KeyEvent.KEYCODE_DPAD_DOWN -> 5
                KeyEvent.KEYCODE_DPAD_LEFT -> 6
                KeyEvent.KEYCODE_DPAD_RIGHT -> 7
                else -> -1
            }
        }
        if (bit < 0) return false
        buttons = if (event.action == KeyEvent.ACTION_DOWN) buttons or (1 shl bit) else buttons and (1 shl bit).inv()
        send()
        return true
    }

    fun onMotion(event: MotionEvent): Boolean {
        if (!event.isFromSource(InputDevice.SOURCE_JOYSTICK) || event.action != MotionEvent.ACTION_MOVE) return false
        val x = event.getAxisValue(MotionEvent.AXIS_HAT_X)
        val y = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
        hat = (if (x < -0.5f) LEFT else if (x > 0.5f) RIGHT else 0) or
            (if (y < -0.5f) UP else if (y > 0.5f) DOWN else 0)
        intArrayOf(MotionEvent.AXIS_X, MotionEvent.AXIS_Y, MotionEvent.AXIS_Z, MotionEvent.AXIS_RZ)
            .forEachIndexed { i, axis ->
                val v = event.getAxisValue(axis)
                sticks[i] = if (abs(v) < 0.15f) 0 else (v.coerceIn(-1f, 1f) * 32767).toInt()
            }
        // The left stick also works as the joystick
        if (sticks[0] < -16000) hat = hat or LEFT
        if (sticks[0] > 16000) hat = hat or RIGHT
        if (sticks[1] < -16000) hat = hat or UP
        if (sticks[1] > 16000) hat = hat or DOWN
        send()
        return true
    }
}
