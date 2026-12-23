package dev.c64hobby.emulator

import dev.c64hobby.emulator.KeyDef.Kind
import dev.c64hobby.emulator.KeyboardPlan.Place
import dev.c64hobby.emulator.KeyboardPlan.Well

/** The two keyboards with symbols on the keys are wired alike, and only have number keys in the number pad. */
private object PetGraphicsKeys {
    fun key(label: String, row: Int, col: Int, width: Float = 1f) =
        KeyDef(label, row, col, width, shift = PET_SYMBOLS[label]?.toLong())

    /** Keys that follow each other in the matrix, two rows taking turns. */
    fun keys(labels: String, row: Int) =
        labels.mapIndexed { i, label -> key(label.toString(), row + i % 2, i / 2) }

    val back = key("←", 0, 5)
    val reverse = key("OFF|RVS", 9, 0)
    val wideReverse = key("OFF|RVS", 9, 0, 1.5f)
    val at = key("@", 8, 1)
    val open = key("[", 9, 1)
    val close = key("]", 8, 2)
    val less = key("<", 9, 3)
    val greater = key(">", 8, 4)
    val stop = key("RUN|STOP", 9, 4)
    val digits = keys("!\"#$%'&\\()", 0)
    val letters = keys("QWERTYUIOP↑", 2)
    val home = keys("ASDFGHJKL:", 4)
    val bottom = keys("ZXCVBNM,;?", 6)

    fun pad(x: Float) = listOf(
        listOf(key("CLR|HOME", 0, 6), key("CRSR|⇡⇣", 1, 6), key("CRSR|⇠⇢", 0, 7), key("INST|DEL", 1, 7)),
        pad("7" to 2, "8" to 3, "9" to 2, "/" to 3),
        pad("4" to 4, "5" to 5, "6" to 4, "*" to 5),
        pad("1" to 6, "2" to 7, "3" to 6, "+" to 7),
        pad("0" to 8, "." to 9, "-" to 8, "=" to 9),
    ).flatMapIndexed { r, keys -> KeyboardPlan.row(keys, x, r) }

    private fun pad(vararg keys: Pair<String, Int>) =
        keys.mapIndexed { i, (label, row) -> key(label, row, 6 + i / 2) }
}

/** The small calculator keys of the first PET 2001, all in line. */
object Pet2001Layout : KeyboardLayout {
    override val landscape = PetGraphicsKeys.run {
        KeyboardPlan(16f, 5f,
            KeyboardPlan.row(digits + back, 0f, 0) + KeyboardPlan.row(letters, 0f, 1) +
                KeyboardPlan.row(home, 0f, 2) + Place(key("RETURN", 6, 5), 10f, 2f, tall = 2) +
                KeyboardPlan.row(bottom, 0f, 3) +
                KeyboardPlan.row(listOf(key("SHIFT", 8, 0), reverse, at, open, close,
                    key("SPACE", 9, 2, 2f), less, greater, stop, key("SHIFT", 8, 5)), 0f, 4) +
                pad(11.4f),
            listOf(Well(0f, 0, 11f, 5), Well(11.4f, 0, 4f, 5)))
    }
    override val portrait = landscape
    override val styles = listOf(KeyboardStyle.PET_2001)
    override val hasColours = false

    override fun tone(key: KeyDef) = when (key.label) {
        "SHIFT", "RETURN", "SPACE", "CLR|HOME", "INST|DEL" -> KeyTone.RED
        "OFF|RVS", "RUN|STOP", "CRSR|⇡⇣", "CRSR|⇠⇢" -> KeyTone.BLUE
        "/", "*", "+", "-", "=" -> KeyTone.WHITE
        "." -> KeyTone.IVORY
        else -> if (key.label[0].isDigit()) KeyTone.IVORY else null
    }
}

/** The full-size keyboard of the 3000 and 4000 series, with a symbol on every key. */
object PetGraphicsLayout : KeyboardLayout {
    override val landscape = PetGraphicsKeys.run {
        KeyboardPlan(19.6f, 5f,
            KeyboardPlan.row(listOf(at) + digits + back + open + close, 0f, 0) +
                KeyboardPlan.row(listOf(wideReverse) + letters + less + greater, 0f, 1) +
                KeyboardPlan.row(listOf(key("SHIFT|LOCK", 8, 0, 1.5f)) + home + stop + key("RETURN", 6, 5, 1.5f), 0.25f, 2) +
                KeyboardPlan.row(listOf(key("SHIFT", 8, 0, 2f)) + bottom + key("SHIFT", 8, 5, 2f), 0.25f, 3) +
                Place(KeyDef("", 9, 2, 9f, kind = Kind.SPACE), 2.75f, 4f) + pad(15f),
            listOf(Well(0f, 0, 14.5f, 4), Well(2.75f, 4, 9f, 1), Well(15f, 0, 4f, 5)))
    }
    override val portrait = landscape
    override val styles = listOf(KeyboardStyle.PET_GRAPHICS)
    override val hasColours = false
}

/**
 * The typewriter keyboard of the 8000 series, in the British version that VICE gives these models. It has no
 * symbols. Portrait leaves out the number pad, so that the other keys stay large.
 */
object PetBusinessLayout : KeyboardLayout {
    private fun k(label: String, row: Int, col: Int, upper: String? = null) = KeyDef(label, row, col, upper = upper)
    private fun wide(label: String, row: Int, col: Int, width: Float) = KeyDef(label, row, col, width)
    private fun pad(label: String, row: Int, col: Int, width: Float = 1f) =
        KeyDef(label, row, col, width, kind = Kind.PAD)

    private val main = listOf(
        listOf(k("←", 9, 0), k("1", 1, 0, "!"), k("2", 0, 0, "\""), k("3", 9, 1, "#"), k("4", 1, 1, "$"),
            k("5", 0, 1, "%"), k("6", 9, 2, "&"), k("7", 1, 2, "'"), k("8", 0, 2, "("), k("9", 9, 3, ")"),
            k("0", 1, 3), k(":", 9, 5, "*"), k("-", 0, 3, "="), k("↑", 1, 5), k("CRSR|⇠⇢", 0, 5),
            k("RUN|STOP", 9, 4)),
        listOf(wide("TAB", 4, 0, 1.5f), k("Q", 5, 0), k("W", 4, 1), k("E", 5, 1), k("R", 4, 2), k("T", 5, 2),
            k("Y", 4, 3), k("U", 5, 3), k("I", 4, 5), k("O", 5, 5), k("P", 4, 6), k("[", 5, 6), k("\\", 4, 4),
            k("CRSR|⇡⇣", 5, 4), k("INST|DEL", 4, 7)),
        listOf(k("ESC", 2, 0), k("SHIFT|LOCK", 6, 0), k("A", 3, 0), k("S", 2, 1), k("D", 3, 1), k("F", 2, 2),
            k("G", 3, 2), k("H", 2, 3), k("J", 3, 3), k("K", 2, 5), k("L", 3, 5), k(";", 2, 6, "+"), k("@", 3, 6),
            k("]", 2, 4), wide("RETURN", 3, 4, 2f)),
        listOf(k("OFF|RVS", 8, 0), wide("SHIFT", 6, 0, 1.5f), k("Z", 7, 0), k("X", 8, 1), k("C", 6, 1),
            k("V", 7, 1), k("B", 6, 2), k("N", 7, 2), k("M", 8, 3), k(",", 7, 3, "<"), k(".", 6, 3, ">"),
            k("/", 8, 6, "?"), wide("SHIFT", 6, 6, 1.5f), k("REPEAT", 7, 6), k("CLR|HOME", 8, 4)),
    ).flatMapIndexed { r, keys -> KeyboardPlan.row(keys, if (r < 2) 0.25f else 0f, r) } +
        Place(KeyDef("", 8, 2, 9f, kind = Kind.SPACE), 3f, 4f)
    private val wells = listOf(Well(0f, 0, 16.25f, 4), Well(3f, 4, 9f, 1))

    private val numberPad = listOf(
        listOf(pad("7", 1, 4), pad("8", 0, 4), pad("9", 1, 7)),
        listOf(pad("4", 5, 7), pad("5", 2, 7), pad("6", 3, 7)),
        listOf(pad("1", 8, 7), pad("2", 7, 7), pad("3", 6, 7)),
        listOf(pad("0", 7, 4, 2f), pad(".", 6, 4)),
    ).flatMapIndexed { r, keys -> KeyboardPlan.row(keys, 16.75f, r) }

    override val landscape = KeyboardPlan(20.35f, 5f, main + numberPad, wells + Well(16.75f, 0, 3f, 4))
    override val portrait = KeyboardPlan(16.85f, 5f, main, wells)
    override val styles = listOf(KeyboardStyle.PET_BUSINESS)
    override val hasColours = false
}
