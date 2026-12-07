package com.oni3xe.cybrkeyboard.ime

import java.io.File

/** Private file of clips. The service points this at [android.content.Context.getNoBackupFilesDir]. */
class ClipStore(private val file: File) {
    fun read(): List<ClipEntry> =
        if (!file.isFile) emptyList()
        else decode(file.readText())

    fun write(entries: List<ClipEntry>) {
        file.parentFile?.mkdirs()
        if (entries.isEmpty()) {
            file.delete()
        } else {
            file.writeText(encode(entries))
        }
    }

    companion object {
        private const val SEP = "\u001f"
        private const val NL = "\u001e"

        fun encode(entries: List<ClipEntry>): String =
            entries.joinToString("\n") { entry ->
                listOf(
                    entry.id,
                    if (entry.pinned) "1" else "0",
                    entry.savedAtMs.toString(),
                    entry.text.replace("\n", NL).replace(SEP, " "),
                ).joinToString(SEP)
            }

        fun decode(raw: String): List<ClipEntry> =
            raw.lineSequence().mapNotNull { line ->
                if (line.isEmpty()) return@mapNotNull null
                val parts = line.split(SEP, limit = 4)
                if (parts.size < 4) return@mapNotNull null
                val saved = parts[2].toLongOrNull() ?: return@mapNotNull null
                ClipEntry(
                    id = parts[0],
                    pinned = parts[1] == "1",
                    savedAtMs = saved,
                    text = parts[3].replace(NL, "\n"),
                )
            }.toList()
    }
}
