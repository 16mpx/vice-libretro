package dev.c64hobby.emulator

import dev.c64hobby.emulator.KeyboardPlan.Place
import dev.c64hobby.emulator.KeyboardPlan.Well
import dev.c64hobby.emulator.Plus4Layout.key

/** The C16's keyboard: the keys of the Plus/4, in the shape of a C64. */
object C16Layout : KeyboardLayout {
    private fun keys(labels: String) = labels.map { key(it.toString()) }

    private val cursor = listOf(KeyDef("◀", 6, 0), KeyDef("▶", 6, 3), KeyDef("▲", 5, 3), KeyDef("▼", 5, 0))

    override val landscape = KeyboardPlan(18.6f, 5f,
        KeyboardPlan.row(listOf(key("ESC")) + keys("1234567890") + cursor + key("INST|DEL"), 0.25f, 0) +
            KeyboardPlan.row(listOf(key("CTRL", 1.5f)) + keys("QWERTYUIOP@+-") + key("CLR|HOME", 1.5f), 0.25f, 1) +
            KeyboardPlan.row(listOf(key("RUN|STOP"), key("SHIFT|LOCK")) + keys("ASDFGHJKL:;*") + key("RETURN", 2f), 0f, 2) +
            KeyboardPlan.row(listOf(key("C="), key("SHIFT", 1.5f)) + keys("ZXCVBNM,./") + key("SHIFT", 1.5f) +
                keys("£="), 0f, 3) +
            Place(KeyDef("", 7, 4, 9f, kind = KeyDef.Kind.SPACE), 3f, 4f) +
            listOf("f1|f4", "f2|f5", "f3|f6", "HELP|f7").mapIndexed { r, f -> Place(key(f, 1.45f), 16.55f, r.toFloat()) },
        listOf(Well(0f, 0, 18f, 4), Well(3f, 4, 9f, 1)))
    override val portrait = landscape
    override val styles = listOf(KeyboardStyle.C16)
    override val namesBothColours = true
    override val cbmColours = Plus4Layout.cbmColours
}
