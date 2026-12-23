package dev.c64hobby.emulator

import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View

class KeyDef(val label: String, val row: Int, val col: Int, val width: Float = 1f, val upper: String? = null,
             val shift: Long? = null, val cbm: Long? = null, val kind: Kind = Kind.MAIN,
             /** Words on the front, for what CTRL gives. */
             val front: String? = null,
             /** The symbol CTRL gives, like [shift]. */
             val ctrl: Long? = null) {
    /** An ARROW is a cursor key that has the shape of one. */
    enum class Kind { MAIN, FUNCTION, PAD, SPACE, ARROW }

    val rect = RectF()
}

/**
 * Where the keys are. Across, everything is measured in key widths. Down, it is measured in key heights,
 * plus a gap in key widths for rows that stand apart.
 */
class KeyboardPlan(val width: Float, val rows: Float, val places: List<Place>, val wells: List<Well>) {
    class Place(val key: KeyDef, val x: Float, val row: Float, val gap: Float = 0f, val tall: Int = 1)
    /** The dark recess around a group of keys. */
    class Well(val x: Float, val row: Int, val width: Float, val tall: Int, val gap: Float = 0f)

    /** The gaps between rows, together. */
    val gaps = places.maxOf { it.gap }

    companion object {
        /** Places a row of keys side by side. */
        fun row(keys: List<KeyDef>, x: Float, row: Int, gap: Float = 0f): List<Place> {
            var at = x
            return keys.map { Place(it, at, row.toFloat(), gap).also { _ -> at += it.width } }
        }
    }
}

/** The keys of one machine. */
interface KeyboardLayout {
    val landscape: KeyboardPlan
    val portrait: KeyboardPlan
    /** The looks it can have, the default first. */
    val styles: List<KeyboardStyle>
    /** CTRL gives colours with the number keys. */
    val hasColours get() = true
    /** The number keys name both of their colours. */
    val namesBothColours get() = false
    /** The colour of a key's top, if it's not that of the others. */
    fun tone(key: KeyDef): KeyTone? = null
    /** C= changes what other keys give. */
    val cbmIsModifier get() = true
    /** The colours that C= gives with the keys 1 to 8, if it does. */
    val cbmColours: List<String>? get() = C64_CBM_COLOURS

    companion object {
        private val C64_CBM_COLOURS = listOf("ORNG", "BRN", "L RED", "GRY 1", "GRY 2", "L GRN", "L BLU", "GRY 3")
    }
}

/** Colours that some keys have in place of those of the style, on their top only. */
enum class KeyTone(val top: Pair<String, String>, val ink: String) {
    RED("#c23a38" to "#a92a2b", "#fff6ee"),
    BLUE("#2f97cf" to "#1f7fb8", "#f4fbff"),
    IVORY("#fbf6e6" to "#ece5cf", "#1e1e22"),
    WHITE("#f7fafc" to "#dfe6ec", "#1e1e22"),
}

/** The look of a keyboard. Wide is the lettering and the squarer key shape of the PET and the first VIC-20s. */
enum class KeyboardStyle(
    val title: Int,
    val case: Pair<String, String>, val well: String, val top: Pair<String, String>, val skirt: Pair<String, String>,
    val ink: String, val fnTop: Pair<String, String>, val fnSkirt: Pair<String, String>, val fnInk: String,
    val onTop: Pair<String, String>, val onSkirt: Pair<String, String>,
    val wide: Boolean = false,
    /** The space bar has the colour of the function keys. */
    val fnSpace: Boolean = false,
) {
    BROWN(R.string.style_brown, "#cfc2a5" to "#b9ab8d", "#2a2320", "#5a4b41" to "#46392f", "#3a2e26" to "#271e18", "#f3ead6",
        "#c9a878" to "#b08d5c", "#8f7046" to "#6d532f", "#2b2018", "#d9782d" to "#b85c18", "#8c4310" to "#65300b"),
    CREAM(R.string.style_cream, "#e4dfd0" to "#cbc5b3", "#6d685c", "#f4efe0" to "#e2dcc9", "#cfc8b3" to "#aea78f", "#4b463c",
        "#cfc9ba" to "#b9b2a1", "#a09a88" to "#837d6c", "#38342c", "#8fa9d8" to "#6f8cc2", "#546fa3" to "#3d5583"),
    VIC_LATER(R.string.style_vic_later, "#f1ecdf" to "#ddd6c5", "#231d1a", "#54453b" to "#40332a",
        "#352a23" to "#221a15", "#f6efe0", "#eda45a" to "#dc8436", "#b5672a" to "#874818", "#2f1c0c",
        "#8fa9d8" to "#6f8cc2", "#546fa3" to "#3d5583"),
    VIC_EARLY(R.string.style_vic_early, VIC_LATER.case, VIC_LATER.well, VIC_LATER.top, VIC_LATER.skirt,
        VIC_LATER.ink, VIC_LATER.fnTop, VIC_LATER.fnSkirt, VIC_LATER.fnInk, VIC_LATER.onTop, VIC_LATER.onSkirt,
        wide = true),
    PLUS4(R.string.style_plus4, "#56555a" to "#3d3c41", "#1d1d20", "#f4f2ec" to "#dfdcd4", "#c9c6be" to "#a29f97",
        "#36363a", "#c3c3c6" to "#a5a5a9", "#85858b" to "#606066", "#26262a", "#8fa9d8" to "#6f8cc2",
        "#546fa3" to "#3d5583"),
    C16(R.string.style_c16, "#454448" to "#2f2e32", "#17171a", "#dddcda" to "#c5c4c2", "#adacab" to "#878686",
        "#36363a", "#a9a9ad" to "#8d8d92", "#6f6f75" to "#4f4f55", "#26262a", "#8fa9d8" to "#6f8cc2",
        "#546fa3" to "#3d5583"),
    PET_2001(R.string.style_pet_2001, "#dcdad5" to "#c4c2bc", "#1b1b1c", "#c9c8d6" to "#b7b5c6",
        "#f3edd9" to "#cfc7ae", "#1e1e22", "#c9c8d6" to "#b7b5c6", "#f3edd9" to "#cfc7ae", "#1e1e22",
        "#d9782d" to "#b85c18", "#8c4310" to "#65300b", wide = true),
    PET_GRAPHICS(R.string.style_pet_graphics, "#dcdad5" to "#c4c2bc", "#0c0c0d", "#3a3a3d" to "#29292b",
        "#222224" to "#131314", "#f1eee6", "#3a3a3d" to "#29292b", "#222224" to "#131314", "#f1eee6",
        "#8fa9d8" to "#6f8cc2", "#546fa3" to "#3d5583", wide = true),
    PET_BUSINESS(R.string.style_pet_business, PET_GRAPHICS.case, PET_GRAPHICS.well, PET_GRAPHICS.top,
        PET_GRAPHICS.skirt, PET_GRAPHICS.ink, PET_GRAPHICS.fnTop, PET_GRAPHICS.fnSkirt, PET_GRAPHICS.fnInk,
        PET_GRAPHICS.onTop, PET_GRAPHICS.onSkirt, wide = true),
    CBM2(R.string.style_cbm2, "#ebe5d5" to "#d6cfbb", "#4d4738", "#f0e8d0" to "#e2d8bb", "#d8cdae" to "#b8ab88",
        "#2e2a22", "#b9ac8c" to "#a6997a", "#8c8064" to "#6d634a", "#26221a", "#8fa9d8" to "#6f8cc2",
        "#546fa3" to "#3d5583", fnSpace = true),
}

/**
 * The keyboard of a C64 or a relative. SHIFT, C=, CTRL and ALT work both ways: hold them while pressing another key,
 * or tap them and they stay down for the next key. The keys always show what they will type.
 */
class MachineKeyboard(context: Context, private val layout: KeyboardLayout, private val style: KeyboardStyle) :
    View(context) {
    private enum class Mode { NORMAL, SHIFT, CBM, CTRL }

    /** The C128's 40/80 DISPLAY key: whether it is down, and what to do when it is pressed. */
    var eightyColumns = false
        set(value) { if (value != field) { field = value; invalidate() } }
    var onEightyColumns: (Boolean) -> Unit = {}

    private var plan = layout.portrait
    private val keys get() = plan.places.map { it.key }
    private val allKeys = (layout.landscape.places + layout.portrait.places).map { it.key }.distinct()
    private val cbmKey = allKeys.find { it.label == "C=" && layout.cbmIsModifier }
    private val ctrlKeys = allKeys.filter { it.label == "CTRL" }
    private val lockKey = allKeys.find { it.label == "SHIFT|LOCK" }
    private val capsKey = allKeys.find { it.label == "CAPS|LOCK" }
    private val columnsKey = allKeys.find { it.label == "40/80|DISPLAY" }
    private val shiftKeys = allKeys.filter { it.label == "SHIFT" }
    private val modifiers = shiftKeys + listOfNotNull(cbmKey) + ctrlKeys + allKeys.filter { it.label == "ALT" }

    private val touches = HashMap<Int, KeyDef>()
    private val latched = HashSet<KeyDef>()   // tapped, waiting for the next key
    private val used = HashSet<KeyDef>()      // held while another key was pressed
    private val toUnlatch = HashSet<KeyDef>() // tapped a second time
    private var locked = false
    private var caps = false
    private var graphics = true                // SHIFT gives symbols

    /** On the CBM-II these keys switch SHIFT to symbols, and with SHIFT back to capitals. */
    private val graphicsKeys = allKeys.filter { it.label == "NORM|GRAPH" }

    init { if (graphicsKeys.isNotEmpty()) graphics = false }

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
    private val text = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private val bold = Typeface.create("sans-serif", Typeface.BOLD)
    private val wideFace = if (style.wide) resources.getFont(R.font.michroma) else null
    private val box = RectF()
    private val path = Path()
    private val turn = Matrix()
    private val rounded = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL_AND_STROKE
        strokeJoin = Paint.Join.ROUND
    }

    private fun down(key: KeyDef) = touches.containsValue(key) || key in latched

    private val mode get() = when {
        cbmKey != null && down(cbmKey) -> Mode.CBM
        ctrlKeys.any { down(it) } -> Mode.CTRL
        locked || shiftKeys.any { down(it) } -> Mode.SHIFT
        else -> Mode.NORMAL
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        plan = if (resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT) layout.portrait
            else layout.landscape
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val natural = (w / plan.width * (plan.rows * 0.92f + 0.62f + plan.gaps)).toInt()
        setMeasuredDimension(w, minOf(natural, resources.displayMetrics.heightPixels * 52 / 100))
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        unit = width / plan.width
        keyHeight = minOf(unit * 0.92f, (height - unit * (0.62f + plan.gaps)) / plan.rows)
        originX = unit * 0.3f
        originY = unit * 0.3f
        for (p in plan.places) {
            val x = originX + p.x * unit
            val y = originY + p.row * keyHeight + p.gap * unit
            p.key.rect.set(x, y, x + p.key.width * unit, y + p.tall * keyHeight)
        }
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
        for (w in plan.wells) {
            val x = originX + w.x * unit
            val y = originY + w.row * keyHeight + w.gap * unit
            canvas.drawRoundRect(x - m, y - m, x + w.width * unit + m, y + w.tall * keyHeight + m,
                unit * 0.1f, unit * 0.1f, fill)
        }
        val current = mode
        for (key in keys) drawKey(canvas, key, current)
    }

    private fun drawKey(canvas: Canvas, key: KeyDef, mode: Mode) {
        if (key.kind == KeyDef.Kind.ARROW) return drawArrow(canvas, key)
        val gap = unit * 0.035f
        val x = key.rect.left + gap
        val y = key.rect.top + gap
        val right = key.rect.right - gap
        val bottom = key.rect.bottom - gap
        val lit = when (key) {
            in modifiers -> down(key)
            lockKey -> locked
            capsKey -> caps
            columnsKey -> eightyColumns
            else -> false
        }
        val space = key.kind == KeyDef.Kind.SPACE
        val function = key.kind == KeyDef.Kind.FUNCTION || space && style.fnSpace
        val tone = layout.tone(key)
        val ink = Color.parseColor(if (lit) "#ffffff" else if (function) style.fnInk else tone?.ink ?: style.ink)
        fillRect(canvas, x, y, right, bottom, unit * (if (style.wide) 0.035f else 0.09f),
            if (lit) style.onSkirt else if (function) style.fnSkirt else style.skirt)
        // A pressed key sinks: its top moves down over the front
        val front = (keyHeight - 2 * gap) * (if (space) 0.2f else 0.26f)
        val sink = if (touches.containsValue(key)) front * 0.35f else 0f
        val inset = unit * 0.085f
        val corner = unit * (if (style.wide) 0.045f else 0.12f)
        val faceTop = y + unit * 0.03f + sink
        val faceBottom = bottom - front + sink
        fillRect(canvas, x + inset, faceTop, right - inset, faceBottom, corner,
            if (lit) style.onTop else if (function) style.fnTop else tone?.top ?: style.top)
        canvas.drawRoundRect(x + inset, faceTop, right - inset, faceBottom, corner, corner, edge)
        if (space) return

        val cx = (x + right) / 2
        val cy = (faceTop + faceBottom) / 2
        val v = minOf(1f, keyHeight / (unit * 0.92f))  // smaller legends on squeezed keyboards
        val frontY = (faceBottom + bottom) / 2
        fun write(s: String, tx: Float, ty: Float, size: Float, face: Typeface = medium, alpha: Float = 1f) {
            val wide = wideFace.takeIf { s[0] <= 'ÿ' }  // it has no arrows
            text.typeface = wide ?: face
            text.textSize = size * unit * v * (if (wide == null) 1f else if (s.length > 1) 0.74f else 0.84f)
            // Its thin strokes need help on small legends
            text.style = if (wide != null && size < 0.3f) Paint.Style.FILL_AND_STROKE else Paint.Style.FILL
            text.strokeWidth = unit * v * 0.006f
            text.letterSpacing = if (wide != null && size < 0.3f) 0.04f else 0f
            text.color = ink
            text.alpha = (255 * alpha).toInt()
            val room = right - x - unit * 0.24f
            val length = text.measureText(s)
            if (length > room) text.textSize *= room / length
            canvas.drawText(s, tx, ty + text.textSize * 0.36f, text)
        }
        val u = unit * v
        fun onFront(s: String, size: Float = 0.17f) { if (sink == 0f) write(s, cx, frontY, size) }
        val shifted = mode == Mode.SHIFT
        val parts = key.label.split('|')
        when {
            key.label == "C=" -> drawLogo(canvas, cx, cy, u * 0.17f, ink)
            key.label.matches(FUNCTION_KEY) -> {
                val n = key.label[1].digitToInt()
                write("f${if (shifted) n + 1 else n}", cx, cy, 0.32f)
                onFront("f${if (shifted) n else n + 1}", 0.16f)
            }
            key.label.matches(FUNCTION_PAIR) -> {
                val name = parts[if (shifted) 1 else 0]
                if (name.length > 3) write(name, cx, cy, 0.26f, bold) else write(name, cx, cy, 0.32f)
                onFront(parts[if (shifted) 0 else 1], 0.16f)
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
                val size = minOf(0.19f, 1.02f / parts.maxOf { it.length })
                write(parts[0], cx, cy - u * 0.13f, size, bold)
                write(parts[1], cx, cy + u * 0.13f, size, bold)
            }
            // Down the key, like RETURN on the first PET
            style.wide && key.label.length > 1 && key.rect.height() > key.rect.width() * 1.5f ->
                key.label.forEachIndexed { i, c ->
                    write(c.toString(), cx, cy + (i - (key.label.length - 1) / 2f) * u * 0.22f, 0.2f, bold)
                }
            key.label[0] in CURSOR -> write(key.label, cx, cy, 0.32f)
            key.label.length > 1 -> write(key.label, cx, cy, when {
                key.kind == KeyDef.Kind.PAD -> 0.19f
                key.label.length > 5 -> 0.215f
                else -> 0.235f
            }, bold)
            function -> write(key.label, cx, cy, 0.32f)
            key.kind == KeyDef.Kind.PAD -> {
                if (mode == Mode.CTRL && key.ctrl != null) drawSymbol(canvas, key.ctrl, cx, cy, u * 0.4f, ink)
                else write(key.label, cx, cy, 0.42f)
                if (key.front != null) onFront(key.front, 0.135f)
                else if (key.ctrl != null && sink == 0f) drawSymbol(canvas, key.ctrl, cx, frontY, u * 0.17f, ink)
            }
            mode == Mode.CTRL && key.ctrl != null -> {
                drawSymbol(canvas, key.ctrl, cx, cy, u * 0.4f, ink)
                onFront(key.label)
            }
            mode == Mode.NORMAL || mode == Mode.CTRL && !(key.label[0].isDigit() && layout.hasColours) -> {
                if (key.upper != null) {
                    write(key.label, cx, cy + u * 0.13f, 0.33f)
                    // Squeezed keys have less room above
                    if (v < 1f) write(key.upper, cx, cy - u * 0.17f, 0.24f) else write(key.upper, cx, cy - u * 0.19f, 0.26f)
                } else write(key.label, cx, cy, 0.42f)
                if (key.label[0].isDigit() && layout.hasColours) {
                    val n = (key.label[0].digitToInt() + 9) % 10
                    val second = layout.cbmColours?.getOrNull(n)
                    if (layout.namesBothColours && second != null)
                        onFront("${CTRL_COLORS[n]} ${second.replace(" ", "")}", 0.122f)
                    else onFront(CTRL_COLORS[n], 0.135f)
                }
                else if (key.front != null) onFront(key.front, 0.122f)
                else if (sink == 0f) {
                    val s = u * 0.17f
                    if (key.shift != null && key.cbm != null && key.shift != key.cbm) {
                        drawSymbol(canvas, key.cbm, cx - u * 0.175f, frontY, s, ink)
                        drawSymbol(canvas, key.shift, cx + u * 0.175f, frontY, s, ink)
                    } else if (key.shift != null) drawSymbol(canvas, key.shift, cx, frontY, s, ink)
                    else (key.cbm ?: key.ctrl)?.let { drawSymbol(canvas, it, cx, frontY, s, ink) }
                }
            }
            else -> {
                val digit = key.label[0].digitToIntOrNull()
                val symbol = if (mode == Mode.CBM) key.cbm else key.shift.takeIf { graphics }
                val second = if (mode == Mode.CBM && digit != null) layout.cbmColours?.getOrNull(digit - 1) else null
                when {
                    mode == Mode.CTRL && digit != null -> write(CTRL_COLORS[(digit + 9) % 10], cx, cy, 0.2f, bold)
                    second != null -> write(second, cx, cy, if (second.length > 5) 0.185f else 0.22f, bold)
                    symbol != null -> drawSymbol(canvas, symbol, cx, cy, u * 0.4f, ink)
                    else -> write(key.upper ?: key.label, cx, cy, 0.42f)
                }
                onFront(key.label)
            }
        }
    }

    /** A cursor key: an arrow standing on another one, like the other keys' tops on their skirts. */
    private fun drawArrow(canvas: Canvas, key: KeyDef) {
        val size = minOf(unit, keyHeight / 0.92f)
        fun arrow(scale: Float, dy: Float, colors: Pair<String, String>) {
            val half = 0.45f * size * scale
            path.rewind()
            ARROW.forEachIndexed { i, (x, y) ->
                if (i == 0) path.moveTo(x * size * scale, y * size * scale) else path.lineTo(x * size * scale, y * size * scale)
            }
            path.close()
            turn.setRotate(CURSOR.indexOf(key.label) * 90f)
            turn.postTranslate(key.rect.centerX(), key.rect.centerY() + dy * size)
            path.transform(turn)
            rounded.shader = gradient(colors, key.rect.centerY() - half, key.rect.centerY() + half)
            rounded.strokeWidth = size * 0.1f
            canvas.drawPath(path, rounded)
        }
        arrow(0.96f, 0.035f, style.fnSkirt)
        arrow(0.72f, if (touches.containsValue(key)) 0.03f else -0.02f, style.fnTop)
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

    private fun send(key: KeyDef, down: Boolean) = 
        Host.matrixKey(key.row, key.col, down, key in modifiers || key == lockKey)

    private fun press(id: Int, key: KeyDef) {
        if (touches.containsValue(key)) return
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        touches[id] = key
        when (key) {
            lockKey -> {
                locked = !locked
                send(lockKey, locked)
            }
            capsKey -> {
                caps = !caps
                send(key, caps)
            }
            columnsKey -> {
                eightyColumns = !eightyColumns
                onEightyColumns(eightyColumns)
            }
            in modifiers -> if (latched.remove(key)) toUnlatch += key else send(key, true)
            else -> {
                if (key in graphicsKeys) graphics = mode != Mode.SHIFT
                used += touches.values.filter { it in modifiers }
                send(key, true)
            }
        }
    }

    private fun release(key: KeyDef) {
        when (key) {
            lockKey, capsKey, columnsKey -> Unit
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

    /**
     * Lets a modifier go, unless another key with the same wiring still holds it: SHIFT LOCK is the left SHIFT on
     * a C64, and the Plus/4 has two of SHIFT and CTRL that it can't tell apart.
     */
    private fun lift(key: KeyDef) {
        val held = allKeys.any {
            it !== key && it.row == key.row && it.col == key.col && (down(it) || it === lockKey && locked)
        }
        if (!held) send(key, false)
    }

    fun releaseAll() {
        locked = false
        // CAPS LOCK and 40/80 are switches that stay where they are
        (touches.values + latched + listOfNotNull(lockKey)).filter { it != capsKey && it != columnsKey }.forEach { send(it, false) }
        touches.clear()
        latched.clear()
        used.clear()
        toUnlatch.clear()
        invalidate()
    }

    private companion object {
        const val CURSOR = "▲▶▼◀"  // each a quarter turn from the one before
        val FUNCTION_KEY = Regex("F[1-8]")
        /** Function keys that name what they give without and with SHIFT. */
        val FUNCTION_PAIR = Regex("([fF]\\d+|HELP)\\|[fF]\\d+")
        val ARROW = listOf(-0.40f to 0.40f, -0.40f to -0.06f, 0f to -0.44f, 0.40f to -0.06f, 0.40f to 0.40f)
        val CTRL_COLORS = listOf("BLK", "WHT", "RED", "CYN", "PUR", "GRN", "BLU", "YEL", "RVS ON", "RVS OFF")
    }
}
