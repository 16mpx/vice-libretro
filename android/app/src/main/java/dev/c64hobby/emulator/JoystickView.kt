package dev.c64hobby.emulator

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.MotionEvent
import android.view.View
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** The touch joystick: an eight-way pad on the left, FIRE and three keys that games often ask for on the right. */
class JoystickView(context: Context) : View(context) {
    private class Extra(val label: String, val code: Int) { var x = 0f; var y = 0f; var down = false }

    private val face = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = EDGE }
    private val legend = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = MARK
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val arrow = Path()
    private val extras = listOf(Extra("SPACE", ' '.code), Extra("F1", Keys.F1), Extra("STOP", Keys.ESCAPE))
    private val directions = intArrayOf(Pad.RIGHT, Pad.RIGHT or Pad.DOWN, Pad.DOWN, Pad.DOWN or Pad.LEFT,
        Pad.LEFT, Pad.LEFT or Pad.UP, Pad.UP, Pad.UP or Pad.RIGHT)

    private var radius = 0f
    private var fireRadius = 0f
    private var extraRadius = 0f
    private var padX = 0f
    private var fireX = 0f
    private var centreY = 0f
    private var mask = 0

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        radius = min(dp(84).toFloat(), min(h * 0.3f, w * 0.17f))
        fireRadius = radius * 0.7f
        extraRadius = radius * 0.3f
        val inset = dp(28)
        padX = radius + inset
        fireX = w - fireRadius - inset
        centreY = min(h * 0.62f, h - radius - dp(16))
        extras.forEachIndexed { i, key ->
            val angle = PI * (0.98 + i * 0.27)  // an arc around the upper left of FIRE
            val reach = fireRadius + extraRadius * 1.5f
            key.x = fireX + (cos(angle) * reach).toFloat()
            key.y = centreY + (sin(angle) * reach).toFloat()
        }
    }

    override fun onDraw(canvas: Canvas) {
        round(canvas, padX, centreY, radius, false)
        val x = (if (mask and Pad.RIGHT != 0) 1 else 0) - (if (mask and Pad.LEFT != 0) 1 else 0)
        val y = (if (mask and Pad.DOWN != 0) 1 else 0) - (if (mask and Pad.UP != 0) 1 else 0)
        way(canvas, 0f, -1f, mask and Pad.UP != 0)
        way(canvas, 0f, 1f, mask and Pad.DOWN != 0)
        way(canvas, -1f, 0f, mask and Pad.LEFT != 0)
        way(canvas, 1f, 0f, mask and Pad.RIGHT != 0)
        face.color = if (x != 0 || y != 0) PRESSED else MARK
        val throwing = radius * if (x != 0 && y != 0) 0.24f else 0.34f
        canvas.drawCircle(padX + x * throwing, centreY + y * throwing, radius * 0.34f, face)
        round(canvas, fireX, centreY, fireRadius, mask and Pad.FIRE != 0)
        write(canvas, "FIRE", fireX, centreY, fireRadius * 0.36f)
        for (key in extras) {
            round(canvas, key.x, key.y, extraRadius, key.down)
            write(canvas, key.label, key.x, key.y, extraRadius * if (key.label.length > 2) 0.48f else 0.7f)
        }
    }

    private fun round(canvas: Canvas, x: Float, y: Float, r: Float, down: Boolean) {
        face.color = if (down) PRESSED else FACE
        edge.strokeWidth = maxOf(2f, r * 0.045f)
        canvas.drawCircle(x, y, r, face)
        canvas.drawCircle(x, y, r, edge)
    }

    private fun way(canvas: Canvas, dx: Float, dy: Float, down: Boolean) {
        val tip = radius * 0.84f
        val base = radius * 0.62f
        val half = radius * 0.15f
        arrow.rewind()
        arrow.moveTo(padX + dx * tip, centreY + dy * tip)
        arrow.lineTo(padX + dx * base - dy * half, centreY + dy * base + dx * half)
        arrow.lineTo(padX + dx * base + dy * half, centreY + dy * base - dx * half)
        arrow.close()
        face.color = if (down) PRESSED else MARK
        canvas.drawPath(arrow, face)
    }

    private fun write(canvas: Canvas, s: String, x: Float, y: Float, size: Float) {
        legend.textSize = size
        canvas.drawText(s, x, y - (legend.ascent() + legend.descent()) / 2, legend)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        var next = 0
        val pressed = HashSet<Extra>()
        val lifted = when (event.actionMasked) {
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> event.actionIndex
            else -> -1
        }
        if (event.actionMasked != MotionEvent.ACTION_CANCEL) for (i in 0 until event.pointerCount) {
            if (i == lifted) continue
            val x = event.getX(i)
            val y = event.getY(i)
            if (x > width / 2f) {
                val key = extras.find { hypot(x - it.x, y - it.y) < extraRadius * 1.25f }
                // Anywhere else on the right half fires, so a thumb needs no aim
                if (key != null) pressed += key else next = next or Pad.FIRE
            } else {
                val dx = x - padX
                val dy = y - centreY
                if (hypot(dx, dy) > radius * 0.25f) {
                    next = next or directions[(atan2(dy, dx) / (PI / 4)).roundToInt().mod(8)]
                }
            }
        }
        for (key in extras) if (key.down != key in pressed) {
            key.down = key in pressed
            Host.key(key.code, key.down)
            invalidate()
        }
        if (next != mask) {
            mask = next
            Pad.setTouch(mask)
            invalidate()
        }
        return true
    }

    fun release() {
        extras.filter { it.down }.forEach { it.down = false; Host.key(it.code, false) }
        mask = 0
        Pad.clear()
        invalidate()
    }

    private companion object {
        const val FACE = 0x59202028
        const val EDGE = 0x88ededf2.toInt()
        const val MARK = 0x99ededf2.toInt()
        const val PRESSED = 0xcc00b0c8.toInt()
    }
}
