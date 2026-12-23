package dev.c64hobby.emulator

/** What each key of a PET's graphics keyboard gives with SHIFT, from its character ROM. */
val PET_SYMBOLS = mapOf(
        "@" to 0x00000000ff000000uL, "!" to 0xf0f0f0f0f0f0f0f0uL, "\"" to 0x00000000ffffffffuL,
        "#" to 0xff00000000000000uL, "\$" to 0x00000000000000ffuL, "%" to 0x8080808080808080uL,
        "'" to 0x0101010101010101uL, "&" to 0xaa55aa55aa55aa55uL, "\\" to 0xa050a050a050a050uL,
        "(" to 0x00000000aa55aa55uL, ")" to 0xfffefcf8f0e0c080uL, "←" to 0xff7f3f1f0f070301uL,
        "[" to 0x08080808ff080808uL, "]" to 0x0808080808080808uL, "Q" to 0x003c7e7e7e7e3c00uL,
        "W" to 0x003c424242423c00uL, "E" to 0x00ff000000000000uL, "R" to 0x000000000000ff00uL,
        "T" to 0x4040404040404040uL, "Y" to 0x0202020202020202uL, "U" to 0x0000000003040808uL,
        "I" to 0x00000000e0100808uL, "O" to 0xff80808080808080uL, "P" to 0xff01010101010101uL,
        "↑" to 0x0000013e54141400uL, "<" to 0x0f0f0f0f00000000uL, ">" to 0xf0f0f0f000000000uL,
        "A" to 0x081c3e7f7f1c3e00uL, "S" to 0x367f7f7f3e1c0800uL, "D" to 0x0000ff0000000000uL,
        "F" to 0x0000000000ff0000uL, "G" to 0x2020202020202020uL, "H" to 0x0404040404040404uL,
        "J" to 0x0808080403000000uL, "K" to 0x08080810e0000000uL, "L" to 0x80808080808080ffuL,
        ":" to 0x01010101010101ffuL, "Z" to 0x081c3e7f3e1c0800uL, "X" to 0x081c2a772a080800uL,
        "C" to 0x000000ff00000000uL, "V" to 0x8142241818244281uL, "B" to 0x1010101010101010uL,
        "N" to 0x0102040810204080uL, "M" to 0x8040201008040201uL, "," to 0x000000000f0f0f0fuL,
        ";" to 0x00000000f0f0f0f0uL, "?" to 0xf0f0f0f00f0f0f0fuL, "7" to 0xffff000000000000uL,
        "8" to 0xffffff0000000000uL, "9" to 0x0000000000ffffffuL, "/" to 0x000000000000ffffuL,
        "4" to 0xc0c0c0c0c0c0c0c0uL, "5" to 0xe0e0e0e0e0e0e0e0uL, "6" to 0x0707070707070707uL,
        "*" to 0x0303030303030303uL, "1" to 0x08080808ff000000uL, "2" to 0x00000000ff080808uL,
        "3" to 0x08080808f8080808uL, "+" to 0x080808080f080808uL, "0" to 0x000000000f080808uL,
        "." to 0x00000000f8080808uL, "-" to 0x080808080f000000uL, "=" to 0x08080808f8000000uL,
)
