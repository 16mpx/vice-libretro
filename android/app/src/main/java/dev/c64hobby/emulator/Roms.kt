package dev.c64hobby.emulator

import android.content.res.AssetManager
import java.io.File
import java.io.IOException

private const val DTV_ROM = "dtvrom.bin"

/** The folder the emulator core reads its extra files from: JiffyDOS ROMs and the cartridges to choose from. */
class Roms(system: File, private val machine: Machine) {
    private val root = File(system, "vice")

    class Rom(val file: String, val title: Int, val size: Int, val needed: Boolean)

    /** The JiffyDOS files this machine can use, under the names the core looks for. */
    val jiffy: List<Rom> = if (!machine.hasJiffyDos) emptyList() else listOfNotNull(
        if (machine == Machine.C128) Rom("JiffyDOS_C128.bin", R.string.jiffy_c128, 16384, true) else null,
        if (machine != Machine.SCPU64) Rom("JiffyDOS_C64.bin", R.string.jiffy_c64, 8192, true) else null,
        if (machine == Machine.SCPU64) Rom("SCPU64/scpu-dos-2.04.bin", R.string.jiffy_scpu, 0, true) else null,
        Rom("JiffyDOS_1541-II.bin", R.string.jiffy_1541, 16384, false),
        Rom("JiffyDOS_1571_repl310654.bin", R.string.jiffy_1571, 32768, false),
        Rom("JiffyDOS_1581.bin", R.string.jiffy_1581, 32768, false),
        if (machine == Machine.C64 || machine == Machine.C64FAST)
            Rom("JiffyDOS_SX-64.bin", R.string.jiffy_sx64, 8192, false) else null)

    /** The C64DTV can't start without its ROM, which comes with the app. */
    fun unpack(assets: AssetManager) {
        if (machine != Machine.C64DTV) return
        val file = File(root, "C64DTV/$DTV_ROM")
        if (file.length() > 0) return
        file.parentFile?.mkdirs()
        assets.open(DTV_ROM).use { rom -> file.outputStream().use { rom.copyTo(it) } }
    }

    fun has(rom: Rom) = File(root, rom.file).isFile
    val jiffyReady get() = jiffy.filter { it.needed }.all { has(it) }

    /** Why a file can't be this ROM, or null once it is in place. */
    fun install(rom: Rom, data: ByteArray): Int? {
        var rest = data
        // Dumps may carry a two-byte load address, or the BASIC ROM in front of the C64 kernal
        if (rom.size > 0 && rest.size == rom.size + 2) rest = rest.copyOfRange(2, rest.size)
        if (rom.size == 8192 && rest.size == 16384) rest = rest.copyOfRange(8192, 16384)
        if (rom.size > 0 && rest.size != rom.size) return R.string.wrong_size
        File(root, rom.file).apply { parentFile?.mkdirs() }.writeBytes(rest)
        return null
    }

    fun remove(rom: Rom) { File(root, rom.file).delete() }

    private val cartridgeFolder = File(root, machine.folder)

    fun cartridges(): List<String> = cartridgeFolder.list().orEmpty()
        .filter { Files.isMemory(it) && !it.startsWith("scpu-dos") }.sortedWith(Files.naturally)

    fun addCartridge(name: String, data: ByteArray): String {
        cartridgeFolder.mkdirs()
        if (data.isEmpty()) throw IOException("empty file")
        val convert = machine.hasC64Cartridges && Cartridges.isRaw(name)
        val target = if (convert) Files.stem(name) + ".crt" else name
        File(cartridgeFolder, target).writeBytes(if (convert) Cartridges.toCrt(data) else data)
        return target
    }

    fun removeCartridge(name: String) { File(cartridgeFolder, name).delete() }
}
