package dev.c64hobby.emulator

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View

class KeyDef(val label: String, val row: Int, val col: Int, val width: Float,
             val upper: String?, val shift: Long?, val cbm: Long?) {
    val rect = RectF()
}

/** What the activity needs from any on-screen keyboard. */
interface KeyboardPanel { fun releaseAll() }

enum class KeyboardStyle(
    val case: Pair<String, String>, val well: String, val top: Pair<String, String>, val skirt: Pair<String, String>,
    val ink: String, val fnTop: Pair<String, String>, val fnSkirt: Pair<String, String>, val fnInk: String,
    val onTop: Pair<String, String>, val onSkirt: Pair<String, String>,
) {
    BROWN("#cfc2a5" to "#b9ab8d", "#2a2320", "#5a4b41" to "#46392f", "#3a2e26" to "#271e18", "#f3ead6",
        "#c9a878" to "#b08d5c", "#8f7046" to "#6d532f", "#2b2018", "#d9782d" to "#b85c18", "#8c4310" to "#65300b"),
    CREAM("#e4dfd0" to "#cbc5b3", "#6d685c", "#f4efe0" to "#e2dcc9", "#cfc8b3" to "#aea78f", "#4b463c",
        "#cfc9ba" to "#b9b2a1", "#a09a88" to "#837d6c", "#38342c", "#8fa9d8" to "#6f8cc2", "#546fa3" to "#3d5583"),
}

/**
 * The C64 keyboard. SHIFT, C= and CTRL work both ways: hold them while pressing another key,
 * or tap them and they stay down for the next key. The keys always show what they will type.
 */
class C64Keyboard(context: Context, private val style: KeyboardStyle) : View(context), KeyboardPanel {
    private enum class Mode { NORMAL, SHIFT, CBM, CTRL }

    private val rows = C64Layout.rows
    private val functions = C64Layout.functions
    private val space = C64Layout.space
    private val keys = rows.flatten() + functions + space
    private val cbmKey = keys.first { it.label == "C=" }
    private val ctrlKey = keys.first { it.label == "CTRL" }
    private val lockKey = keys.first { it.label == "SHIFT|LOCK" }
    private val shiftKeys = keys.filter { it.label == "SHIFT" }
    private val modifiers = shiftKeys + cbmKey + ctrlKey

    private val touches = HashMap<Int, KeyDef>()
    private val latched = HashSet<KeyDef>()   // tapped, waiting for the next key
    private val used = HashSet<KeyDef>()      // held while another key was pressed
    private val toUnlatch = HashSet<KeyDef>() // tapped a second time
    private var locked = false

    private var unit = 1f
    private var keyHeight = 1f
    private var originX = 0f
    private var originY = 0f
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
        color = Color.argb(26, 255, 255, 255)
    }
    private val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.2f }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private val bold = Typeface.create("sans-serif", Typeface.BOLD)
    private val box = RectF()

    private fun down(key: KeyDef) = touches.containsValue(key) || key in latched

    private val mode get() = when {
        down(cbmKey) -> Mode.CBM
        down(ctrlKey) -> Mode.CTRL
        locked || shiftKeys.any { down(it) } -> Mode.SHIFT
        else -> Mode.NORMAL
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val natural = (w / UNITS_WIDE * (5 * 0.92f + 0.62f)).toInt()
        setMeasuredDimension(w, minOf(natural, resources.displayMetrics.heightPixels * 52 / 100))
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        unit = w / UNITS_WIDE
        keyHeight = minOf(unit * 0.92f, (h - unit * 0.62f) / 5)
        originX = unit * 0.3f
        originY = unit * 0.3f
        fun place(key: KeyDef, x: Float, row: Int) = key.rect.set(originX + x * unit, originY + row * keyHeight,
            originX + (x + key.width) * unit, originY + (row + 1) * keyHeight)
        rows.forEachIndexed { r, row ->
            var x = C64Layout.offsets[r]
            for (key in row) { place(key, x, r); x += key.width }
        }
        functions.forEachIndexed { r, key -> place(key, 16.55f, r) }
        place(space, 3f, 4)
    }

    private fun gradient(colors: Pair<String, String>, top: Float, bottom: Float) =
        LinearGradient(0f, top, 0f, bottom, Color.parseColor(colors.first), Color.parseColor(colors.second),
            Shader.TileMode.CLAMP)

    private fun fillRect(canvas: Canvas, l: Float, t: Float, r: Float, b: Float, radius: Float,
                         colors: Pair<String, String>) {
        fill.shader = gradient(colors, t, b)
        canvas.drawRoundRect(l, t, r, b, radius, radius, fill)
        fill.shader = null
    }

    override fun onDraw(canvas: Canvas) {
        fillRect(canvas, 0f, 0f, width.toFloat(), height.toFloat(), 0f, style.case)
        val m = unit * 0.16f
        fill.color = Color.parseColor(style.well)
        canvas.drawRoundRect(originX - m, originY - m, originX + 18 * unit + m, originY + 4 * keyHeight + m,
            unit * 0.1f, unit * 0.1f, fill)
        canvas.drawRoundRect(space.rect.left - m, space.rect.top - m, space.rect.right + m, space.rect.bottom + m,
            unit * 0.1f, unit * 0.1f, fill)
        val current = mode
        for (key in keys) drawKey(canvas, key, current)
    }

    private fun drawKey(canvas: Canvas, key: KeyDef, mode: Mode) {
        val gap = unit * 0.035f
        val x = key.rect.left + gap
        val y = key.rect.top + gap
        val right = key.rect.right - gap
        val bottom = key.rect.bottom - gap
        val h = bottom - y
        val lit = when (key) {
            in shiftKeys, cbmKey, ctrlKey -> down(key)
            lockKey -> locked
            else -> false
        }
        val function = key in functions
        val ink = Color.parseColor(if (lit) "#ffffff" else if (function) style.fnInk else style.ink)
        fillRect(canvas, x, y, right, bottom, unit * 0.09f,
            if (lit) style.onSkirt else if (function) style.fnSkirt else style.skirt)
        // A pressed key sinks: its top moves down over the front
        val sink = if (touches.containsValue(key)) h * 0.09f else 0f
        val inset = unit * 0.085f
        val faceTop = y + unit * 0.03f + sink
        val faceBottom = y + h * (if (key == space) 0.8f else 0.74f) + sink
        fillRect(canvas, x + inset, faceTop, right - inset, faceBottom, unit * 0.12f,
            if (lit) style.onTop else if (function) style.fnTop else style.top)
        canvas.drawRoundRect(x + inset, faceTop, right - inset, faceBottom, unit * 0.12f, unit * 0.12f, edge)
        if (key == space) return

        val cx = (x + right) / 2
        val cy = (faceTop + faceBottom) / 2
        val v = minOf(1f, keyHeight / (unit * 0.92f))  // smaller legends on squeezed keyboards
        val frontY = (faceBottom + bottom) / 2
        fun write(s: String, tx: Float, ty: Float, size: Float, face: Typeface = medium, alpha: Float = 1f) {
            text.typeface = face
            text.textSize = size * unit * v
            text.color = ink
            text.alpha = (255 * alpha).toInt()
            canvas.drawText(s, tx, ty + text.textSize * 0.36f, text)
        }
        val u = unit * v
        fun front(s: String, size: Float = 0.17f) { if (sink == 0f) write(s, cx, frontY, size) }
        val shifted = mode == Mode.SHIFT
        val parts = key.label.split('|')
        when {
            key == cbmKey -> drawLogo(canvas, cx, cy, u * 0.17f, ink)
            function -> {
                val n = key.label[1].digitToInt()
                write("f${if (shifted) n + 1 else n}", cx, cy, 0.32f)
                front("f${if (shifted) n else n + 1}", 0.16f)
            }
            parts[0] == "CRSR" -> {
                write("CRSR", cx, cy - u * 0.15f, 0.17f, bold)
                val arrows = if (parts[1] == "⇡⇣") "▲▼" else "◀▶"
                arrows.forEachIndexed { i, c ->
                    write(c.toString(), cx + (i - 0.5f) * u * 0.3f, cy + u * 0.13f, 0.22f,
                        alpha = if ((i == 0) == shifted) 1f else 0.35f)
                }
            }
            parts[0] == "CLR" || parts[0] == "INST" -> {
                write(parts[0], cx, cy - u * 0.13f, if (shifted) 0.215f else 0.16f, bold, if (shifted) 1f else 0.45f)
                write(parts[1], cx, cy + u * 0.13f, if (shifted) 0.16f else 0.215f, bold, if (shifted) 0.45f else 1f)
            }
            parts.size == 2 -> {
                write(parts[0], cx, cy - u * 0.13f, 0.19f, bold)
                write(parts[1], cx, cy + u * 0.13f, 0.19f, bold)
            }
            key.label.length > 1 -> write(key.label, cx, cy, if (key.label.length > 5) 0.215f else 0.235f, bold)
            mode == Mode.NORMAL || mode == Mode.CTRL && !key.label[0].isDigit() -> {
                if (key.upper != null) {
                    write(key.label, cx, cy + u * 0.13f, 0.33f)
                    write(key.upper, cx, cy - u * 0.19f, 0.26f)
                } else write(key.label, cx, cy, 0.42f)
                if (key.label[0].isDigit()) front(CTRL_COLORS[(key.label[0].digitToInt() + 9) % 10], 0.135f)
                else if (sink == 0f) {
                    val s = u * 0.17f
                    if (key.shift != null && key.cbm != null && key.shift != key.cbm) {
                        drawSymbol(canvas, key.cbm, cx - u * 0.175f, frontY, s, ink)
                        drawSymbol(canvas, key.shift, cx + u * 0.175f, frontY, s, ink)
                    } else if (key.shift != null) drawSymbol(canvas, key.shift, cx, frontY, s, ink)
                }
            }
            else -> {
                val digit = key.label[0].digitToIntOrNull()
                val symbol = if (mode == Mode.CBM) key.cbm else key.shift
                when {
                    mode == Mode.CTRL && digit != null -> write(CTRL_COLORS[(digit + 9) % 10], cx, cy, 0.2f, bold)
                    mode == Mode.CBM && digit in 1..8 -> write(CBM_COLORS[digit!! - 1], cx, cy, 0.22f, bold)
                    symbol != null -> drawSymbol(canvas, symbol, cx, cy, u * 0.4f, ink)
                    else -> write(key.upper ?: key.label, cx, cy, 0.42f)
                }
                front(key.label)
            }
        }
    }

    private fun drawSymbol(canvas: Canvas, bits: Long, cx: Float, cy: Float, size: Float, ink: Int) {
        val left = cx - size / 2
        val top = cy - size / 2
        frame.color = ink
        frame.alpha = 190
        canvas.drawRect(left - 1.5f, top - 1.5f, left + size + 1.5f, top + size + 1.5f, frame)
        fill.color = ink
        val dot = size / 8
        for (line in 0 until 8) {
            var b = 0
            while (b < 8) {
                val start = b
                while (b < 8 && bits ushr (63 - line * 8 - b) and 1L == 1L) b++
                if (b > start) canvas.drawRect(left + start * dot, top + line * dot, left + b * dot,
                    top + (line + 1) * dot, fill)
                else b++
            }
        }
    }

    private fun drawLogo(canvas: Canvas, cx: Float, cy: Float, r: Float, ink: Int) {
        val x = cx + r * 0.25f
        val path = Path().apply {
            box.set(x - r, cy - r, x + r, cy + r)
            arcTo(box, 270f, -180f, true)
            box.set(x - r * 0.45f, cy - r * 0.45f, x + r * 0.45f, cy + r * 0.45f)
            arcTo(box, 90f, 180f)
            close()
            for (side in intArrayOf(-1, 1)) {
                moveTo(cx + r * 0.4f, cy + side * r * 0.08f)
                rLineTo(0f, side * r * 0.42f)
                rLineTo(r * 0.95f, 0f)
                rLineTo(-r * 0.4f, -side * r * 0.42f)
                close()
            }
        }
        fill.color = ink
        canvas.drawPath(path, fill)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val i = event.actionIndex
        val id = event.getPointerId(i)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN ->
                keyAt(event.getX(i), event.getY(i))?.let { press(id, it) }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> touches.remove(id)?.let { release(it) }
            MotionEvent.ACTION_CANCEL -> releaseAll()
        }
        invalidate()
        return true
    }

    /** The key under the finger, or the nearest one if the finger landed just beside it. */
    private fun keyAt(x: Float, y: Float): KeyDef? {
        fun distance(k: KeyDef): Float {
            val dx = maxOf(k.rect.left - x, 0f, x - k.rect.right)
            val dy = maxOf(k.rect.top - y, 0f, y - k.rect.bottom)
            return dx * dx + dy * dy
        }
        return keys.minBy { distance(it) }.takeIf { distance(it) < unit * unit / 4 }
    }

    private fun send(key: KeyDef, down: Boolean) = Host.matrixKey(key.row, key.col, down)

    private fun press(id: Int, key: KeyDef) {
        if (touches.containsValue(key)) return
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        touches[id] = key
        when (key) {
            lockKey -> {
                locked = !locked
                send(lockKey, locked)
            }
            in modifiers -> if (latched.remove(key)) toUnlatch += key else send(key, true)
            else -> {
                used += touches.values.filter { it in modifiers }
                send(key, true)
            }
        }
    }

    private fun release(key: KeyDef) {
        when (key) {
            lockKey -> Unit
            in modifiers -> {
                val stays = !used.remove(key) && !toUnlatch.remove(key)
                toUnlatch -= key
                if (stays) latched += key else lift(key)
            }
            else -> {
                send(key, false)
                if (touches.values.none { it !in modifiers && it != lockKey }) {
                    latched.toList().forEach { latched -= it; lift(it) }
                }
            }
        }
    }

    /** SHIFT LOCK holds the left SHIFT down on a C64, so that one stays while locked. */
    private fun lift(key: KeyDef) {
        if (!(locked && key.row == lockKey.row && key.col == lockKey.col)) send(key, false)
    }

    override fun releaseAll() {
        locked = false
        (touches.values + latched + lockKey).forEach { send(it, false) }
        touches.clear()
        latched.clear()
        used.clear()
        toUnlatch.clear()
        invalidate()
    }

    private companion object {
        const val UNITS_WIDE = 18.6f
        val CTRL_COLORS = listOf("BLK", "WHT", "RED", "CYN", "PUR", "GRN", "BLU", "YEL", "RVS ON", "RVS OFF")
        val CBM_COLORS = listOf("ORNG", "BRN", "L RED", "GRY 1", "GRY 2", "L GRN", "L BLU", "GRY 3")
    }
}
