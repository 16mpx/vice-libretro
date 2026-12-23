package dev.c64hobby.emulator

import dev.c64hobby.emulator.KeyDef.Kind
import dev.c64hobby.emulator.KeyboardPlan.Place
import dev.c64hobby.emulator.KeyboardPlan.Well

/**
 * Keys of the CBM-II machines. SHIFT gives the symbols only after NORM/GRAPH, and C= is a key like any other.
 * Portrait leaves out the number pad, so that the other keys stay large.
 */
class Cbm2Layout private constructor(padColours: Map<String, String>,
                                     private val padSymbols: Map<String, ULong>) : KeyboardLayout {
    private fun k(label: String, row: Int, col: Int, upper: String? = null, width: Float = 1f) =
        KeyDef(label, row, col, width, upper, SYMBOLS[label]?.toLong(), ctrl = CTRL_SYMBOLS[label]?.toLong(),
            kind = if (label.length > 1) Kind.FUNCTION else Kind.MAIN)

    private val main = listOf(
        listOf(
            k("ESC", 8, 1), k("1", 9, 1, "!"), k("2", 10, 1, "@"), k("3", 11, 1, "#"), k("4", 12, 1, "\$"),
            k("5", 13, 1, "%"), k("6", 13, 2, "^"), k("7", 14, 1, "&"), k("8", 15, 1, "*"), k("9", 0, 1, "("),
            k("0", 1, 1, ")"), k("-", 1, 2), k("=", 2, 1, "+"), k("←", 2, 2, "£"), k("INST|DEL", 3, 3, width = 1.5f)),
        listOf(
            k("TAB", 8, 2, width = 1.5f), k("Q", 9, 2), k("W", 10, 2), k("E", 11, 2), k("R", 12, 2), k("T", 12, 3),
            k("Y", 13, 3), k("U", 14, 2), k("I", 15, 2), k("O", 0, 2), k("P", 1, 3), k("[", 1, 4), k("]", 2, 3)),
        listOf(
            k("SHIFT|LOCK", 8, 4, width = 1.75f), k("A", 9, 3), k("S", 10, 3), k("D", 11, 3), k("F", 11, 4),
            k("G", 12, 4), k("H", 13, 4), k("J", 14, 3), k("K", 15, 3), k("L", 0, 3), k(";", 0, 4, ":"),
            k("'", 1, 5, "\""), k("π", 2, 5)),
        listOf(
            k("SHIFT", 8, 4, width = 2.25f), k("Z", 9, 4), k("X", 10, 4), k("C", 10, 5), k("V", 11, 5), k("B", 12, 5),
            k("N", 13, 5), k("M", 14, 4), k(",", 15, 4, "<"), k(".", 15, 5, ">"), k("/", 0, 5, "?"),
            k("SHIFT", 8, 4, width = 1.75f), k("C=", 3, 4, width = 1.5f)),
    ).flatMapIndexed { r, keys -> KeyboardPlan.row(keys, 0f, r + 1, GAP) } +
        Place(k("RETURN", 2, 4, width = 1.75f), 13.75f, 2f, GAP, tall = 2) +
        Place(k("CTRL", 8, 5, width = 1.5f), 1.25f, 5f, GAP) +
        Place(KeyDef("", 14, 5, 9f, kind = Kind.SPACE), 3f, 5f, GAP)
    private val wells = listOf(Well(0f, 1, 15.5f, 4, GAP), Well(1.25f, 5, 10.75f, 1, GAP))

    /** The function keys; F11 to F20 are the same ones with SHIFT. */
    private fun functions(width: Float) = (1..10).map {
        KeyDef("F$it|F${it + 10}", if (it < 9) it + 7 else it - 9, 0, width, kind = Kind.FUNCTION)
    }
    private fun cursor(width: Float) = listOf("▼" to 2, "▲" to 3).map { (label, row) -> top(label, row, 0, width) } +
        listOf(top("◀", 3, 1, width), top("▶", 3, 2, width))
    private fun switches(width: Float) = listOf("CLR|HOME", "OFF|RVS", "NORM|GRAPH", "RUN|STOP")
        .mapIndexed { i, label -> top(label, 4 + i, 0, width) }
    private fun top(label: String, row: Int, col: Int, width: Float) =
        KeyDef(label, row, col, width, kind = Kind.FUNCTION)

    private val numberPad = listOf("?741", "C852", "*963", "/-+E").flatMapIndexed { col, labels ->
        labels.mapIndexed { i, c ->
            val label = when (c) { 'C' -> "CE"; 'E' -> "ENTER"; else -> c.toString() }
            pad(label, 4 + col, 1 + i, col, tall = if (c == 'E') 2 else 1, front = padColours[label])
        }
    } + listOf("0", ".", "00").mapIndexed { col, label -> pad(label, 4 + col, 5, col, front = padColours[label]) }

    private fun pad(label: String, row: Int, col: Int, x: Int, tall: Int = 1, front: String? = null) =
        Place(KeyDef(label, row, col, kind = Kind.PAD, front = front, ctrl = padSymbols[label]?.toLong()), PAD + x, col.toFloat(), GAP, tall)

    override val landscape = KeyboardPlan(PAD + 4.6f, 6f,
        KeyboardPlan.row(functions(1f), 0f, 0) + KeyboardPlan.row(cursor(1f), 11.5f, 0) +
            KeyboardPlan.row(switches(1f), PAD, 0) + main + numberPad,
        listOf(Well(0f, 0, 10f, 1), Well(11.5f, 0, 4f, 1), Well(PAD, 0, 4f, 1), Well(PAD, 1, 4f, 5, GAP)) + wells)
    override val portrait = KeyboardPlan(16.1f, 6f,
        KeyboardPlan.row(functions(SMALL) + cursor(SMALL) + switches(SMALL), 0f, 0) + main,
        listOf(Well(0f, 0, 15.5f, 1)) + wells)
    override val styles = listOf(KeyboardStyle.CBM2)
    override val hasColours = false
    override val cbmIsModifier = false

    companion object {
        private const val GAP = 0.3f            // between the top row and the others
        private const val PAD = 16.1f           // where the number pad starts
        private const val SMALL = 15.5f / 18    // the top row in portrait

        /** From the CBM 500's character ROM, as its KERNAL gives them in graphics mode. */
        private val SYMBOLS = mapOf(
            "A" to 0x081c3e7f7f1c3e00uL, "B" to 0x1818181818181818uL, "C" to 0x000000ffff000000uL,
            "D" to 0x0000ffff00000000uL, "E" to 0x00ffff0000000000uL, "F" to 0x00000000ffff0000uL,
            "G" to 0x3030303030303030uL, "H" to 0x0c0c0c0c0c0c0c0cuL, "I" to 0x000000e0f0381818uL,
            "J" to 0x18181c0f07000000uL, "K" to 0x181838f0e0000000uL, "L" to 0xc3e77e3c3c7ee7c3uL,
            "M" to 0xc0e070381c0e0703uL, "N" to 0x1818181818181818uL, "O" to 0xffffc0c0c0c0c0c0uL,
            "P" to 0xffff030303030303uL, "Q" to 0x003c7e7e7e7e3c00uL, "R" to 0x0000000000ffff00uL,
            "S" to 0x367f7f7f3e1c0800uL, "T" to 0x6060606060606060uL, "U" to 0x000000070f1c1818uL,
            "V" to 0x000000ffff000000uL, "W" to 0x003c7e66667e3c00uL, "X" to 0x1818666618183c00uL,
            "Y" to 0x0606060606060606uL, "Z" to 0x081c3e7f3e1c0800uL,
        )

        /** What CTRL gives. */
        private val CTRL_SYMBOLS = mapOf(
            "1" to 0xf0f0f0f0f0f0f0f0uL, "2" to 0x00000000ffffffffuL, "3" to 0xff00000000000000uL,
            "4" to 0x00000000000000ffuL, "5" to 0xc0c0c0c0c0c0c0c0uL, "6" to 0x0303030303030303uL,
            "7" to 0xf0f0f0f000000000uL, "8" to 0x00000000f0f0f0f0uL, "9" to 0xf0f0f0f00f0f0f0fuL,
            "0" to 0x000000000f0f0f0fuL, "-" to 0x0f0f0f0f00000000uL, "=" to 0xfffefcf8f0e0c080uL,
            "←" to 0xff7f3f1f0f070301uL, "[" to 0xc0c0c0c0c0c0ffffuL, "]" to 0x030303030303ffffuL,
            ";" to 0xc0c03030c0c03030uL, "'" to 0x00000000cccc3333uL, "π" to 0xcccc3333cccc3333uL,
            "," to 0x03070e1c3870e0c0uL,
        )

        /** The CBM 600 and 700, where CTRL with the number pad gives more symbols. */
        val BUSINESS = Cbm2Layout(emptyMap(), mapOf(
            "?" to 0xffff000000000000uL, "7" to 0xc0c0c0c0c0c0c0c0uL, "4" to 0x181818ffff000000uL,
            "1" to 0x0000001f1f181818uL, "0" to 0x1818181f1f000000uL, "CE" to 0xffffff0000000000uL,
            "8" to 0xe0e0e0e0e0e0e0e0uL, "5" to 0x000000ffff181818uL, "2" to 0x000000f8f8181818uL,
            "." to 0x181818f8f8000000uL, "*" to 0x0000000000ffffffuL, "9" to 0x0707070707070707uL,
            "6" to 0x181818f8f8181818uL, "3" to 0x181818ffff181818uL, "/" to 0x000000000000ffffuL,
            "-" to 0x0303030303030303uL, "+" to 0x1818181f1f181818uL,
        ))

        /** The CBM 500, where CTRL with the number pad gives the colours. */
        val COLOUR = Cbm2Layout(mapOf(
            "?" to "L RED", "7" to "YEL", "4" to "PUR", "1" to "WHT", "0" to "BLK", "CE" to "L GRN", "8" to "ORNG",
            "5" to "GRN", "2" to "RED", "*" to "L BLU", "9" to "BRN", "6" to "BLU", "3" to "CYN", "/" to "GRY 1",
            "-" to "GRY 2", "+" to "GRY 3",
        ), emptyMap())
    }
}
