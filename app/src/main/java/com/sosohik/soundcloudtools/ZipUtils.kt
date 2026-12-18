package com.sosohik.soundcloudtools

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Packs the track list file plus any downloaded audio bytes into a single ZIP archive. */
object ZipUtils {

    fun buildZip(
        outputFile: File,
        listFileName: String,
        listContent: String,
        audioEntries: List<Pair<String, ByteArray>>
    ) {
        ZipOutputStream(outputFile.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry(listFileName))
            zip.write(listContent.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            audioEntries.forEach { (fileName, bytes) ->
                zip.putNextEntry(ZipEntry(fileName))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
    }

    fun sanitizeFileName(name: String): String {
        return name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifBlank { "track" }
    }
}
