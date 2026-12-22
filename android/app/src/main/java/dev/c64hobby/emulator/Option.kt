package dev.c64hobby.emulator

import android.content.Context

/** One setting offered by the running core. */
class Option(record: String) {
    private val f = record.split(SEPARATOR, limit = 7)
    val category = f[0]
    val key = f[1]
    val title = f[2]
    val info = f[3]
    val current = f[4]
    /** Value and label pairs. Key mappings have over a hundred, so they are only unpacked when needed. */
    val values by lazy { f[6].split(SEPARATOR).chunked(2) { it[0] to it[1] } }
    /** Only on and off; the length spares unpacking long lists. */
    val isSwitch get() = f[6].length < 100 && values.map { it.first }.toSet() == setOf("disabled", "enabled")
    val currentLabel: String get() {
        var at = 0
        val all = f[6]
        while (at < all.length) {
            val middle = all.indexOf(SEPARATOR, at)
            val end = all.indexOf(SEPARATOR, middle + 1).let { if (it < 0) all.length else it }
            if (middle - at == current.length && all.startsWith(current, at)) return all.substring(middle + 1, end)
            at = end + 1
        }
        return current
    }

    companion object {
        private const val SEPARATOR = '\u001f'

        /** Handled by the app itself: colour depth, and libretro's own on-screen keyboard. */
        private fun hidden(key: String) = key == "vice_gfx_colors" || "vkbd" in key

        fun all() = Host.options().map { Option(it) }.filterNot { hidden(it.key) }

        private fun prefs(context: Context, machine: Machine) =
            context.getSharedPreferences("options_${machine.core}", Context.MODE_PRIVATE)

        fun restore(context: Context, machine: Machine) =
            prefs(context, machine).all.forEach { (k, v) -> Host.setOption(k, v.toString()) }

        fun set(context: Context, machine: Machine, key: String, value: String) {
            prefs(context, machine).edit().putString(key, value).apply()
            Host.setOption(key, value)
        }

        fun resetAll(context: Context, machine: Machine) {
            Host.options().forEach { r -> r.split(SEPARATOR, limit = 7).let { Host.setOption(it[1], it[5]) } }
            prefs(context, machine).edit().clear().apply()
            Host.setOption("vice_gfx_colors", "24bit")
            Host.setOption("vice_mapper_select", "---")
        }
    }
}
