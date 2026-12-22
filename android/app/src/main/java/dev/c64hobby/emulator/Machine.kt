package dev.c64hobby.emulator

enum class Machine(val core: String, val title: String, val detail: String) {
    C64("x64sc", "Commodore 64", "Accurate"),
    C64FAST("x64", "Commodore 64", "Fast, for lighter battery use"),
    C128("x128", "Commodore 128", "BASIC 7.0, with C64 mode"),
    VIC20("xvic", "VIC-20", "1980 home computer"),
    PLUS4("xplus4", "Plus/4 and C16", "The TED machines"),
    PET("xpet", "PET", "Green-screen business machine"),
    CBM2("xcbm2", "CBM-II 600/700", "80-column business machine"),
    CBM5X0("xcbm5x0", "CBM-II 500", "The colour CBM-II (P500)"),
    SCPU64("xscpu64", "C64 with SuperCPU", "C64 with a 20 MHz accelerator"),
    C64DTV("x64dtv", "C64DTV", "The C64 in a joystick");

    /** These share the C64 keyboard. */
    val hasC64Keyboard get() = this == C64 || this == C64FAST || this == SCPU64 || this == C64DTV

    val library get() = "libvice_$core.so"
}
