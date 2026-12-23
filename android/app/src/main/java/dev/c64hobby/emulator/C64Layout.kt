package dev.c64hobby.emulator

/** Keys of the C64. Symbols are 8x8 bitmaps from its character ROM, one byte per line. */
object C64Layout : KeyboardLayout {
    private fun k(label: String, row: Int, col: Int, width: Float = 1f, upper: String? = null,
        shift: Long? = null, cbm: Long? = null) = KeyDef(label, row, col, width, upper, shift, cbm)

    private val rows = listOf(
        listOf(
            k("←", 7, 1),
            k("1", 7, 0, upper = "!"),
            k("2", 7, 3, upper = "\""),
            k("3", 1, 0, upper = "#"),
            k("4", 1, 3, upper = "\$"),
            k("5", 2, 0, upper = "%"),
            k("6", 2, 3, upper = "&"),
            k("7", 3, 0, upper = "'"),
            k("8", 3, 3, upper = "("),
            k("9", 4, 0, upper = ")"),
            k("0", 4, 3),
            k("+", 5, 0, shift = 0x181818ffff181818uL.toLong(), cbm = 0xcccc3333cccc3333uL.toLong()),
            k("-", 5, 3, shift = 0x1818181818181818uL.toLong(), cbm = 0xc0c03030c0c03030uL.toLong()),
            k("£", 6, 0, shift = 0xfffefcf8f0e0c080uL.toLong(), cbm = 0x00000000cccc3333uL.toLong()),
            k("CLR|HOME", 6, 3),
            k("INST|DEL", 0, 0),
        ),
        listOf(
            k("CTRL", 7, 2, 1.5f),
            k("Q", 7, 6, shift = 0x003c7e7e7e7e3c00uL.toLong(), cbm = 0x1818181f1f181818uL.toLong()),
            k("W", 1, 1, shift = 0x003c7e66667e3c00uL.toLong(), cbm = 0x181818f8f8181818uL.toLong()),
            k("E", 1, 6, shift = 0x00ffff0000000000uL.toLong(), cbm = 0x181818ffff000000uL.toLong()),
            k("R", 2, 1, shift = 0x0000000000ffff00uL.toLong(), cbm = 0x000000ffff181818uL.toLong()),
            k("T", 2, 6, shift = 0x6060606060606060uL.toLong(), cbm = 0xff00000000000000uL.toLong()),
            k("Y", 3, 1, shift = 0x0606060606060606uL.toLong(), cbm = 0xffff000000000000uL.toLong()),
            k("U", 3, 6, shift = 0x000000070f1c1818uL.toLong(), cbm = 0xffffff0000000000uL.toLong()),
            k("I", 4, 1, shift = 0x000000e0f0381818uL.toLong(), cbm = 0x00000000ffffffffuL.toLong()),
            k("O", 4, 6, shift = 0xffffc0c0c0c0c0c0uL.toLong(), cbm = 0x0000000000ffffffuL.toLong()),
            k("P", 5, 1, shift = 0xffff030303030303uL.toLong(), cbm = 0x000000000000ffffuL.toLong()),
            k("@", 5, 6, shift = 0x030303030303ffffuL.toLong(), cbm = 0x00000000000000ffuL.toLong()),
            k("*", 6, 1, shift = 0x000000ffff000000uL.toLong(), cbm = 0xff7f3f1f0f070301uL.toLong()),
            k("↑", 6, 6, shift = 0x0000033e76363600uL.toLong(), cbm = 0x0000033e76363600uL.toLong()),
            k("RESTORE", -3, 0, 1.5f),
        ),
        listOf(
            k("RUN|STOP", 7, 7),
            k("SHIFT|LOCK", 1, 7),
            k("A", 1, 2, shift = 0x081c3e7f7f1c3e00uL.toLong(), cbm = 0x0000001f1f181818uL.toLong()),
            k("S", 1, 5, shift = 0x367f7f7f3e1c0800uL.toLong(), cbm = 0x000000f8f8181818uL.toLong()),
            k("D", 2, 2, shift = 0x0000ffff00000000uL.toLong(), cbm = 0x000000000f0f0f0fuL.toLong()),
            k("F", 2, 5, shift = 0x00000000ffff0000uL.toLong(), cbm = 0x00000000f0f0f0f0uL.toLong()),
            k("G", 3, 2, shift = 0x3030303030303030uL.toLong(), cbm = 0xc0c0c0c0c0c0c0c0uL.toLong()),
            k("H", 3, 5, shift = 0x0c0c0c0c0c0c0c0cuL.toLong(), cbm = 0xc0c0c0c0c0c0c0c0uL.toLong()),
            k("J", 4, 2, shift = 0x18181c0f07000000uL.toLong(), cbm = 0xe0e0e0e0e0e0e0e0uL.toLong()),
            k("K", 4, 5, shift = 0x181838f0e0000000uL.toLong(), cbm = 0xf0f0f0f0f0f0f0f0uL.toLong()),
            k("L", 5, 2, shift = 0xc0c0c0c0c0c0ffffuL.toLong(), cbm = 0x0707070707070707uL.toLong()),
            k(":", 5, 5, upper = "["),
            k(";", 6, 2, upper = "]"),
            k("=", 6, 5),
            k("RETURN", 0, 1, 2f),
        ),
        listOf(
            k("C=", 7, 5),
            k("SHIFT", 1, 7, 1.5f),
            k("Z", 1, 4, shift = 0x081c3e7f3e1c0800uL.toLong(), cbm = 0x1818181f1f000000uL.toLong()),
            k("X", 2, 7, shift = 0x1818666618183c00uL.toLong(), cbm = 0x181818f8f8000000uL.toLong()),
            k("C", 2, 4, shift = 0x000000ffff000000uL.toLong(), cbm = 0x0f0f0f0f00000000uL.toLong()),
            k("V", 3, 7, shift = 0xc3e77e3c3c7ee7c3uL.toLong(), cbm = 0xf0f0f0f000000000uL.toLong()),
            k("B", 3, 4, shift = 0x1818181818181818uL.toLong(), cbm = 0xf0f0f0f00f0f0f0fuL.toLong()),
            k("N", 4, 7, shift = 0x03070e1c3870e0c0uL.toLong(), cbm = 0x0303030303030303uL.toLong()),
            k("M", 4, 4, shift = 0xc0e070381c0e0703uL.toLong(), cbm = 0x0303030303030303uL.toLong()),
            k(",", 5, 7, upper = "<"),
            k(".", 5, 4, upper = ">"),
            k("/", 6, 7, upper = "?"),
            k("SHIFT", 6, 4, 1.5f),
            k("CRSR|⇡⇣", 0, 7),
            k("CRSR|⇠⇢", 0, 2),
        ),
    )
    /** The main block, the same on the C64 and the C128, with its rows moved like on the real machines. */
    fun mainBlock(row: Int, gap: Float) = rows.flatMapIndexed { r, keys ->
        KeyboardPlan.row(keys, if (r < 2) 0.25f else 0f, row + r, gap)
    } + KeyboardPlan.Place(KeyDef("", 7, 4, 9f, kind = KeyDef.Kind.SPACE), 3f, row + 4f, gap)

    private fun function(label: String, col: Int) = KeyDef(label, 0, col, 1.45f, kind = KeyDef.Kind.FUNCTION)

    override val landscape = KeyboardPlan(18.6f, 5f,
        mainBlock(0, 0f) + listOf(function("F1", 4), function("F3", 5), function("F5", 6), function("F7", 3))
            .mapIndexed { r, key -> KeyboardPlan.Place(key, 16.55f, r.toFloat()) },
        listOf(KeyboardPlan.Well(0f, 0, 18f, 4), KeyboardPlan.Well(3f, 4, 9f, 1)))
    override val portrait = landscape
    override val styles = listOf(KeyboardStyle.BROWN, KeyboardStyle.CREAM)
}
