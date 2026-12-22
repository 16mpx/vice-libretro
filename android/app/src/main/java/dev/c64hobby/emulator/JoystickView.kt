package dev.c64hobby.emulator

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Placeholder touch joystick: an eight-way stick on the left, fire on the right. */
class JoystickView(context: Context) : View(context) {
    private val dp = resources.displayMetrics.density
    private val radius = 80 * dp
    private val fireRadius = 52 * dp
    private val stickX get() = radius + 16 * dp
    private val stickY get() = height - radius - 32 * dp
    private val fireX get() = width - fireRadius - 28 * dp
    private val fireY get() = height - fireRadius - 52 * dp
    private var mask = 0
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val directions = intArrayOf(Pad.RIGHT, Pad.RIGHT or Pad.DOWN, Pad.DOWN, Pad.DOWN or Pad.LEFT,
        Pad.LEFT, Pad.LEFT or Pad.UP, Pad.UP, Pad.UP or Pad.RIGHT)

    override fun onDraw(canvas: Canvas) {
        paint.color = Color.argb(90, 160, 160, 170)
        canvas.drawCircle(stickX, stickY, radius, paint)
        val x = (if (mask and Pad.RIGHT != 0) 1 else 0) - (if (mask and Pad.LEFT != 0) 1 else 0)
        val y = (if (mask and Pad.DOWN != 0) 1 else 0) - (if (mask and Pad.UP != 0) 1 else 0)
        paint.color = Color.argb(170, 220, 220, 230)
        canvas.drawCircle(stickX + x * radius / 2, stickY + y * radius / 2, radius * 0.4f, paint)
        paint.color = if (mask and Pad.FIRE != 0) Color.argb(230, 230, 60, 50) else Color.argb(130, 200, 50, 45)
        canvas.drawCircle(fireX, fireY, fireRadius, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        var next = 0
        val lifted = when (event.actionMasked) {
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> event.actionIndex
            else -> -1
        }
        if (event.actionMasked != MotionEvent.ACTION_CANCEL) for (i in 0 until event.pointerCount) {
            if (i == lifted) continue
            val x = event.getX(i)
            if (x > width / 2f) next = next or Pad.FIRE
            else {
                val dx = x - stickX
                val dy = event.getY(i) - stickY
                if (hypot(dx, dy) > radius * 0.25f) {
                    val sector = (atan2(dy, dx) / (PI / 4)).roundToInt().mod(8)
                    next = next or directions[sector]
                }
            }
        }
        if (next != mask) {
            mask = next
            Pad.setTouch(mask)
            invalidate()
        }
        return true
    }
}
