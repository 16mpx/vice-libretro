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

    /** The keyboard of a model, as the core's options name it. Without a model, the core's default one. */
    fun keyboard(model: String?): KeyboardLayout = when (this) {
        C64, C64FAST, SCPU64, C64DTV -> C64Layout
        C128 -> C128Layout
        VIC20 -> Vic20Layout
        PLUS4 -> if (model?.startsWith("C16") == true) C16Layout else Plus4Layout
        PET -> when (model) {
            "2001" -> Pet2001Layout
            "3008", "3016", "3032", "4016", "4032" -> PetGraphicsLayout
            else -> PetBusinessLayout
        }
        CBM2 -> Cbm2Layout.BUSINESS
        CBM5X0 -> Cbm2Layout.COLOUR
    }

    /** The core option that picks the model, on machines where the keyboard depends on it. */
    val modelOption get() = when (this) {
        PLUS4 -> "vice_plus4_model"
        PET -> "vice_pet_model"
        else -> null
    }

    val hasJiffyDos get() = this == C64 || this == C64FAST || this == C128 || this == SCPU64
    val hasCartridges get() = this != PET && this != C64DTV

    /** Uses C64 cartridges, which have to be CRT files. */
    val hasC64Cartridges get() = this == C64 || this == C64FAST || this == C128 || this == SCPU64

    /** The core's name for the machine, which is also the folder of its cartridges. */
    val folder get() = when (this) {
        C64, C64FAST -> "C64"
        CBM2, CBM5X0 -> "CBM-II"
        else -> name
    }

    val library get() = "libvice_$core.so"
}
