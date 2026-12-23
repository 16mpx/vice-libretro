package dev.c64hobby.emulator

import dev.c64hobby.emulator.KeyDef.Kind
import dev.c64hobby.emulator.KeyboardPlan.Place
import dev.c64hobby.emulator.KeyboardPlan.Well

/**
 * Keys of the C128: those of the C64, a row above them, and a number pad. Portrait leaves out
 * the number pad, so that the other keys stay large.
 */
object C128Layout : KeyboardLayout {
    private fun top(label: String, row: Int, col: Int) = KeyDef(label, row, col, kind = Kind.FUNCTION)
    private fun pad(label: String, row: Int, col: Int, width: Float = 1f) =
        KeyDef(label, row, col, width, kind = Kind.PAD)

    // Rows below zero are not in the key matrix: these two are switches
    private val topRow = listOf(
        listOf(top("ESC", 9, 0), top("TAB", 8, 3), top("ALT", 10, 0), top("CAPS|LOCK", -4, 1)),
        listOf(top("HELP", 8, 0), top("LINE|FEED", 9, 3), top("40/80|DISPLAY", -4, 0), top("NO|SCROLL", 10, 7)),
        listOf(top("▲", 10, 3), top("▼", 10, 4), top("◀", 10, 5), top("▶", 10, 6)),
        listOf(top("F1", 0, 4), top("F3", 0, 5), top("F5", 0, 6), top("F7", 0, 3)),
    )

    private const val GAP = 0.3f   // between the top row and the others
    private const val PAD = 16.6f  // where the number pad starts
    private val main = C64Layout.mainBlock(1, GAP)
    private val mainWells = listOf(Well(0f, 1, 16.25f, 4, GAP), Well(3f, 5, 9f, 1, GAP))

    private val numberPad = listOf(
        listOf(pad("7", 8, 6), pad("8", 8, 1), pad("9", 9, 6), pad("+", 9, 1)),
        listOf(pad("4", 8, 5), pad("5", 8, 2), pad("6", 9, 5), pad("-", 9, 2)),
        listOf(pad("1", 8, 7), pad("2", 8, 4), pad("3", 9, 7)),
        listOf(pad("0", 10, 1, 2f), pad(".", 10, 2)),
    ).flatMapIndexed { r, keys -> KeyboardPlan.row(keys, PAD, r + 1, GAP) } +
        Place(pad("ENTER", 9, 4), PAD + 3, 3f, GAP, tall = 2)

    private val groups = listOf(0.25f, 6.25f, 12.25f, PAD)

    override val landscape = KeyboardPlan(21.2f, 6f,
        topRow.flatMapIndexed { i, keys -> KeyboardPlan.row(keys, groups[i], 0) } + main + numberPad,
        groups.map { Well(it, 0, 4f, 1) } + mainWells + Well(PAD, 1, 4f, 4, GAP))
    override val portrait = KeyboardPlan(16.85f, 6f, KeyboardPlan.row(topRow.flatten(), 0.25f, 0) + main,
        listOf(Well(0f, 0, 16.25f, 1)) + mainWells)
    override val styles = listOf(KeyboardStyle.CREAM)
    override val namesBothColours = true
}
