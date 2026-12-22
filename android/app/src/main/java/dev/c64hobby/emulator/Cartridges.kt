package dev.c64hobby.emulator

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.IOException

/** The emulator core only takes C64 cartridges as CRT files, so plain ROM dumps get a CRT header. */
object Cartridges {
    fun isRaw(name: String) = Files.extension(name) in setOf("bin", "rom")

    fun toCrt(dump: ByteArray): ByteArray {
        // A dump may start with its two-byte load address
        val rom = if (dump.size % 1024 == 2) dump.copyOfRange(2, dump.size) else dump
        val autostarts = rom.size > 9 && rom.copyOfRange(4, 9).contentEquals(byteArrayOf(0xc3.toByte(), 0xc2.toByte(),
            0xcd.toByte(), 0x38, 0x30))
        // Without the autostart mark it is a MAX Machine cartridge, which replaces the kernal
        return when {
            rom.size == 8192 && autostarts -> crt(0, 1, listOf(0x8000 to rom))
            rom.size == 16384 && autostarts -> crt(0, 0, listOf(0x8000 to rom))
            rom.size == 4096 -> crt(1, 0, listOf(0xe000 to rom + rom))
            rom.size == 8192 -> crt(1, 0, listOf(0xe000 to rom))
            rom.size == 16384 -> crt(1, 0, listOf(0x8000 to rom.copyOf(8192), 0xe000 to rom.copyOfRange(8192, 16384)))
            else -> throw IOException("unknown cartridge size ${rom.size}")
        }
    }

    private fun crt(exrom: Int, game: Int, chips: List<Pair<Int, ByteArray>>): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).run {
            writeBytes("C64 CARTRIDGE   ")
            writeInt(0x40)
            writeShort(0x100)
            writeShort(0)  // a standard cartridge
            writeByte(exrom)
            writeByte(game)
            write(ByteArray(6))
            write("CARTRIDGE".toByteArray().copyOf(32))
            for ((address, rom) in chips) {
                writeBytes("CHIP")
                writeInt(rom.size + 16)
                writeShort(0)
                writeShort(0)
                writeShort(address)
                writeShort(rom.size)
                write(rom)
            }
        }
        return bytes.toByteArray()
    }
}
