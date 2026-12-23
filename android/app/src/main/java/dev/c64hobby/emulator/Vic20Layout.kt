package dev.c64hobby.emulator

/**
 * Keys of the VIC-20. They are where the C64 has them, but wired differently: two rows and two
 * columns of the key matrix change places. The symbols come from the VIC-20's own character ROM.
 */
object Vic20Layout : KeyboardLayout {
    /** What SHIFT and C= give, as in [KeyDef.shift] and [KeyDef.cbm]. */
    private val symbols = mapOf(
        "+" to Pair(0x08080808ff080808uL, 0xaa55aa55aa55aa55uL),
        "-" to Pair(0x0808080808080808uL, 0xa050a050a050a050uL),
        "£" to Pair(0xfffefcf8f0e0c080uL, 0x00000000aa55aa55uL),
        "Q" to Pair(0x003c7e7e7e7e3c00uL, 0x080808080f080808uL),
        "W" to Pair(0x003c424242423c00uL, 0x08080808f8080808uL),
        "E" to Pair(0x00ff000000000000uL, 0x08080808ff000000uL),
        "R" to Pair(0x000000000000ff00uL, 0x00000000ff080808uL),
        "T" to Pair(0x4040404040404040uL, 0xff00000000000000uL),
        "Y" to Pair(0x0202020202020202uL, 0xffff000000000000uL),
        "U" to Pair(0x0000000003040808uL, 0xffffff0000000000uL),
        "I" to Pair(0x00000000e0100808uL, 0x00000000ffffffffuL),
        "O" to Pair(0xff80808080808080uL, 0x0000000000ffffffuL),
        "P" to Pair(0xff01010101010101uL, 0x000000000000ffffuL),
        "@" to Pair(0x01010101010101ffuL, 0x00000000000000ffuL),
        "*" to Pair(0x00000000ff000000uL, 0xff7f3f1f0f070301uL),
        "↑" to Pair(0x0000013e54141400uL, 0x0000013e54141400uL),
        "A" to Pair(0x081c3e7f7f1c3e00uL, 0x000000000f080808uL),
        "S" to Pair(0x367f7f7f3e1c0800uL, 0x00000000f8080808uL),
        "D" to Pair(0x0000ff0000000000uL, 0x000000000f0f0f0fuL),
        "F" to Pair(0x0000000000ff0000uL, 0x00000000f0f0f0f0uL),
        "G" to Pair(0x2020202020202020uL, 0x8080808080808080uL),
        "H" to Pair(0x0404040404040404uL, 0xc0c0c0c0c0c0c0c0uL),
        "J" to Pair(0x0808080403000000uL, 0xe0e0e0e0e0e0e0e0uL),
        "K" to Pair(0x08080810e0000000uL, 0xf0f0f0f0f0f0f0f0uL),
        "L" to Pair(0x80808080808080ffuL, 0x0707070707070707uL),
        "Z" to Pair(0x081c3e7f3e1c0800uL, 0x080808080f000000uL),
        "X" to Pair(0x081c2a772a080800uL, 0x08080808f8000000uL),
        "C" to Pair(0x000000ff00000000uL, 0x0f0f0f0f00000000uL),
        "V" to Pair(0x8142241818244281uL, 0xf0f0f0f000000000uL),
        "B" to Pair(0x1010101010101010uL, 0xf0f0f0f00f0f0f0fuL),
        "N" to Pair(0x0102040810204080uL, 0x0303030303030303uL),
        "M" to Pair(0x8040201008040201uL, 0x0101010101010101uL),
    )

    private fun convert(key: KeyDef): KeyDef {
        val row = when (key.row) { 0 -> 7; 7 -> 0; else -> key.row }
        val col = when (key.col) { 3 -> 7; 7 -> 3; else -> key.col }
        val symbol = symbols[key.label]
        return KeyDef(key.label, row, col, key.width, key.upper, symbol?.first?.toLong(), symbol?.second?.toLong(),
            key.kind)
    }

    override val landscape = C64Layout.landscape.run {
        KeyboardPlan(width, rows, places.map { KeyboardPlan.Place(convert(it.key), it.x, it.row) }, wells)
    }
    override val portrait = landscape
    override val styles = listOf(KeyboardStyle.VIC_LATER, KeyboardStyle.VIC_EARLY)
    override val cbmColours = null
}
