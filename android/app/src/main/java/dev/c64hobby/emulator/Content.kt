package dev.c64hobby.emulator

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.util.zip.CRC32
import java.util.zip.CheckedInputStream

/** Game files are copied into the app, so that games can write to their disks. */
object Content {
    /** Copies [uri] and returns the copy. A file opened before keeps what games saved on it. */
    fun import(context: Context, uri: Uri): File {
        val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: "game"
        val safe = name.replace(Regex("[/\\\\:\\x00-\\x1f]"), "_").trimStart('.').ifEmpty { "game" }
        val root = File(context.filesDir, "content").apply { mkdirs() }
        val temp = File.createTempFile("import", null, context.cacheDir)
        try {
            val crc = CRC32()
            val input = context.contentResolver.openInputStream(uri) ?: throw java.io.IOException("no data")
            CheckedInputStream(input, crc).use { from -> temp.outputStream().use { from.copyTo(it) } }
            val target = File(File(root, "%08x".format(crc.value)).apply { mkdirs() }, safe)
            if (!target.exists()) temp.copyTo(target)
            return target
        } finally {
            temp.delete()
        }
    }
}
