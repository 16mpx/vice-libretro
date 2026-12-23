package dev.c64hobby.emulator

import dev.c64hobby.emulator.KeyboardPlan.Place
import dev.c64hobby.emulator.KeyboardPlan.Well

/**
 * The Plus/4's keyboard: function keys along the top, and cursor keys that are arrows themselves. Both SHIFT
 * keys and SHIFT LOCK are wired as one key, and so are both CTRL keys. The symbols come from its KERNAL ROM.
 */
object Plus4Layout : KeyboardLayout {
    /** The function keys stand apart from the rest by this much. */
    private const val GAP = 0.3f

    private val rows = listOf(
        listOf(
            KeyDef("ESC", 6, 4),
            KeyDef("1", 7, 0, upper = "!"),
            KeyDef("2", 7, 3, upper = "\""),
            KeyDef("3", 1, 0, upper = "#"),
            KeyDef("4", 1, 3, upper = "\$"),
            KeyDef("5", 2, 0, upper = "%"),
            KeyDef("6", 2, 3, upper = "&"),
            KeyDef("7", 3, 0, upper = "'"),
            KeyDef("8", 3, 3, upper = "("),
            KeyDef("9", 4, 0, upper = ")"),
            KeyDef("0", 4, 3, upper = "↑"),
            KeyDef("+", 6, 6, shift = 0x181818ffff181818uL.toLong(), cbm = 0xcccc3333cccc3333uL.toLong()),
            KeyDef("-", 5, 6, shift = 0x1818181818181818uL.toLong(), cbm = 0xc0c03030c0c03030uL.toLong()),
            KeyDef("=", 6, 5, upper = "←", cbm = 0x0000033e76363600uL.toLong()),
            KeyDef("CLR|HOME", 7, 1),
            KeyDef("INST|DEL", 0, 0),
        ),
        listOf(
            KeyDef("CTRL", 7, 2, 1.5f),
            KeyDef("Q", 7, 6, shift = 0x003c7e7e7e7e3c00uL.toLong(), cbm = 0x1818181f1f181818uL.toLong()),
            KeyDef("W", 1, 1, shift = 0x003c7e66667e3c00uL.toLong(), cbm = 0x181818f8f8181818uL.toLong()),
            KeyDef("E", 1, 6, shift = 0x00ffff0000000000uL.toLong(), cbm = 0x181818ffff000000uL.toLong()),
            KeyDef("R", 2, 1, shift = 0x0000000000ffff00uL.toLong(), cbm = 0x000000ffff181818uL.toLong()),
            KeyDef("T", 2, 6, shift = 0x6060606060606060uL.toLong(), cbm = 0xff00000000000000uL.toLong()),
            KeyDef("Y", 3, 1, shift = 0x0606060606060606uL.toLong(), cbm = 0xffff000000000000uL.toLong()),
            KeyDef("U", 3, 6, shift = 0x000000070f1c1818uL.toLong(), cbm = 0xffffff0000000000uL.toLong()),
            KeyDef("I", 4, 1, shift = 0x000000e0f0381818uL.toLong(), cbm = 0x00000000ffffffffuL.toLong()),
            KeyDef("O", 4, 6, shift = 0xffffc0c0c0c0c0c0uL.toLong(), cbm = 0x0000000000ffffffuL.toLong()),
            KeyDef("P", 5, 1, shift = 0xffff030303030303uL.toLong(), cbm = 0x000000000000ffffuL.toLong()),
            KeyDef("@", 0, 7, shift = 0x030303030303ffffuL.toLong(), cbm = 0x00000000000000ffuL.toLong()),
            KeyDef("£", 0, 2, shift = 0xfffefcf8f0e0c080uL.toLong(), cbm = 0x00000000cccc3333uL.toLong()),
            KeyDef("*", 6, 1, shift = 0x000000ffff000000uL.toLong(), cbm = 0xff7f3f1f0f070301uL.toLong()),
            KeyDef("CTRL", 7, 2, 1.5f),
        ),
        listOf(
            KeyDef("RUN|STOP", 7, 7),
            KeyDef("SHIFT|LOCK", 1, 7),
            KeyDef("A", 1, 2, shift = 0x081c3e7f7f1c3e00uL.toLong(), cbm = 0x0000001f1f181818uL.toLong()),
            KeyDef("S", 1, 5, shift = 0x367f7f7f3e1c0800uL.toLong(), cbm = 0x000000f8f8181818uL.toLong()),
            KeyDef("D", 2, 2, shift = 0x0000ffff00000000uL.toLong(), cbm = 0x000000000f0f0f0fuL.toLong()),
            KeyDef("F", 2, 5, shift = 0x00000000ffff0000uL.toLong(), cbm = 0x00000000f0f0f0f0uL.toLong()),
            KeyDef("G", 3, 2, shift = 0x3030303030303030uL.toLong(), cbm = 0xc0c0c0c0c0c0c0c0uL.toLong()),
            KeyDef("H", 3, 5, shift = 0x0c0c0c0c0c0c0c0cuL.toLong(), cbm = 0xc0c0c0c0c0c0c0c0uL.toLong()),
            KeyDef("J", 4, 2, shift = 0x18181c0f07000000uL.toLong(), cbm = 0xe0e0e0e0e0e0e0e0uL.toLong()),
            KeyDef("K", 4, 5, shift = 0x181838f0e0000000uL.toLong(), cbm = 0xf0f0f0f0f0f0f0f0uL.toLong()),
            KeyDef("L", 5, 2, shift = 0xc0c0c0c0c0c0ffffuL.toLong(), cbm = 0x0707070707070707uL.toLong()),
            KeyDef(":", 5, 5, upper = "["),
            KeyDef(";", 6, 2, upper = "]"),
            KeyDef("RETURN", 0, 1, 2.25f),
        ),
        listOf(
            KeyDef("C=", 7, 5),
            KeyDef("SHIFT", 1, 7, 1.5f),
            KeyDef("Z", 1, 4, shift = 0x081c3e7f3e1c0800uL.toLong(), cbm = 0x1818181f1f000000uL.toLong()),
            KeyDef("X", 2, 7, shift = 0x1818666618183c00uL.toLong(), cbm = 0x181818f8f8000000uL.toLong()),
            KeyDef("C", 2, 4, shift = 0x000000ffff000000uL.toLong(), cbm = 0x0f0f0f0f00000000uL.toLong()),
            KeyDef("V", 3, 7, shift = 0xc3e77e3c3c7ee7c3uL.toLong(), cbm = 0xf0f0f0f000000000uL.toLong()),
            KeyDef("B", 3, 4, shift = 0x1818181818181818uL.toLong(), cbm = 0xf0f0f0f00f0f0f0fuL.toLong()),
            KeyDef("N", 4, 7, shift = 0x03070e1c3870e0c0uL.toLong(), cbm = 0x0303030303030303uL.toLong()),
            KeyDef("M", 4, 4, shift = 0xc0e070381c0e0703uL.toLong(), cbm = 0x0303030303030303uL.toLong()),
            KeyDef(",", 5, 7, upper = "<", front = "FLASH ON"),
            KeyDef(".", 5, 4, upper = ">", front = "FLASH OFF"),
            KeyDef("/", 6, 7, upper = "?"),
            KeyDef("SHIFT", 1, 7, 1.5f),
        ),
    )

    private val functions = listOf("f1|f4" to 4, "f2|f5" to 5, "f3|f6" to 6, "HELP|f7" to 3).map { (label, col) ->
        KeyDef(label, 0, col, 2f, kind = KeyDef.Kind.FUNCTION)
    }

    private fun arrow(label: String, row: Int, col: Int, x: Float, y: Float) =
        Place(KeyDef(label, row, col, kind = KeyDef.Kind.ARROW), x, y, GAP)

    override val landscape = KeyboardPlan(16.85f, 7.2f,
        KeyboardPlan.row(functions, 0.25f, 0) +
            rows.flatMapIndexed { r, keys -> KeyboardPlan.row(keys, if (r < 2) 0.25f else 0f, r + 1, GAP) } +
            Place(KeyDef("", 7, 4, 8.5f, kind = KeyDef.Kind.SPACE), 3f, 5f, GAP) +
            arrow("▲", 5, 3, 14.3f, 4.24f) + arrow("◀", 6, 0, 13.38f, 5.18f) +
            arrow("▶", 6, 3, 15.22f, 5.18f) + arrow("▼", 5, 0, 14.3f, 6.12f),
        listOf(Well(0.25f, 0, 8f, 1), Well(0f, 1, 16.25f, 2, GAP), Well(0f, 3, 15.25f, 1, GAP),
            Well(0f, 4, 14f, 1, GAP), Well(3f, 5, 8.5f, 1, GAP)))
    override val portrait = landscape
    override val styles = listOf(KeyboardStyle.PLUS4)

    /** One of the keys, for the C16, which is wired the same. */
    fun key(label: String, width: Float = 1f) = (rows.flatten() + functions).first { it.label == label }.run {
        KeyDef(label, row, col, width, upper, shift, cbm, kind, front)
    }
    override val namesBothColours = true
    override val cbmColours = listOf("ORNG", "BRN", "YL GRN", "PINK", "BL GRN", "L BLU", "D BLU", "L GRN")
}
