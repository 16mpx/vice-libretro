package dev.c64hobby.emulator

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View

/**
 * Plain placeholder keyboard with C64 labels, used for every machine until the real
 * per-machine keyboards exist. SHIFT, C= and CTRL stay down until the next key.
 */
class TestKeyboard(context: Context) : View(context), KeyboardPanel {
    private class Key(val label: String, val code: Int, val width: Float, val sticky: Boolean) {
        val rect = RectF()
    }

    private fun k(label: String, code: Int, width: Float = 1f, sticky: Boolean = false) =
        Key(label, code, width, sticky)
    private fun k(c: Char, label: String = c.uppercase()) = Key(label, c.code, 1f, false)

    private val rows = listOf(
        listOf(k('`', "←")) + "1234567890".map { k(it) } + listOf(k('-', "+"), k('=', "-"),
            k("£", Keys.END), k("HOME", Keys.HOME), k("DEL", Keys.BACKSPACE), k("F1", Keys.F1)),
        listOf(k("CTRL", Keys.TAB, 1.5f, true)) + "qwertyuiop".map { k(it) } + listOf(k('[', "@"),
            k(']', "*"), k('\\', "↑"), k("RESTORE", Keys.PAGE_UP, 1.5f), k("F3", Keys.F1 + 2)),
        listOf(k("STOP", Keys.ESCAPE, 1.7f)) + "asdfghjkl".map { k(it) } + listOf(k(';', ":"),
            k('\'', ";"), k("=", Keys.PAGE_DOWN), k("RETURN", Keys.RETURN, 2.3f), k("F5", Keys.F1 + 4)),
        listOf(k("C=", Keys.LEFT_CTRL, 1f, true), k("SHIFT", Keys.LEFT_SHIFT, 1.5f, true)) +
            "zxcvbnm,./".map { k(it) } + listOf(k("▲", Keys.UP), k("▼", Keys.DOWN),
            k("F7", Keys.F1 + 6, 1.5f)),
        listOf(k("SPACE", Keys.SPACE, 13f), k("◀", Keys.LEFT, 1.5f), k("▶", Keys.RIGHT, 1.5f)),
    )
    private val touches = HashMap<Int, Key>()
    private val held = HashSet<Key>()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) =
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), (240 * resources.displayMetrics.density).toInt())

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val rowHeight = h / rows.size.toFloat()
        rows.forEachIndexed { r, row ->
            val unit = w / row.sumOf { it.width.toDouble() }.toFloat()
            var x = 0f
            for (key in row) {
                key.rect.set(x, r * rowHeight, x + key.width * unit, (r + 1) * rowHeight)
                x += key.width * unit
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        val gap = 2 * resources.displayMetrics.density
        for (key in rows.flatten()) {
            val down = key in held || touches.containsValue(key)
            fill.color = if (down) Color.rgb(120, 110, 220) else Color.rgb(70, 66, 62)
            canvas.drawRoundRect(key.rect.left + gap, key.rect.top + gap, key.rect.right - gap,
                key.rect.bottom - gap, 3 * gap, 3 * gap, fill)
            text.textSize = minOf(key.rect.height() * 0.38f, key.rect.width() * 1.5f / key.label.length)
            canvas.drawText(key.label, key.rect.centerX(), key.rect.centerY() + text.textSize * 0.36f, text)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val i = event.actionIndex
        val id = event.getPointerId(i)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN ->
                rows.flatten().find { it.rect.contains(event.getX(i), event.getY(i)) }?.let { press(id, it) }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> touches.remove(id)?.let { release(it) }
            MotionEvent.ACTION_CANCEL -> releaseAll()
        }
        invalidate()
        return true
    }

    private fun press(id: Int, key: Key) {
        if (key.sticky) {
            if (held.remove(key)) Host.key(key.code, false)
            else { held += key; Host.key(key.code, true) }
        } else if (!touches.containsValue(key)) {
            touches[id] = key
            Host.key(key.code, true)
        }
    }

    private fun release(key: Key) {
        Host.key(key.code, false)
        held.forEach { Host.key(it.code, false) }
        held.clear()
    }

    override fun releaseAll() {
        (touches.values + held).forEach { Host.key(it.code, false) }
        touches.clear()
        held.clear()
        invalidate()
    }
}
