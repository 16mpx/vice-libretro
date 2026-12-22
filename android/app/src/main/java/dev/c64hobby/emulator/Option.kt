package dev.c64hobby.emulator

import android.content.Context

/** One setting offered by the running core. */
class Option(record: String) {
    private val f = record.split('\u001f')
    val category = f[0]
    val key = f[1]
    val title = f[2]
    val info = f[3]
    val current = f[4]
    val values = (6 until f.size - 1 step 2).map { f[it] to f[it + 1] }
    val currentLabel get() = values.find { it.first == current }?.second ?: current

    companion object {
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
            Host.options().forEach { r -> r.split('\u001f').let { Host.setOption(it[1], it[5]) } }
            prefs(context, machine).edit().clear().apply()
            Host.setOption("vice_gfx_colors", "24bit")
            Host.setOption("vice_mapper_select", "---")
        }
    }
}
