package com.pluck.app.record

import java.io.BufferedOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Zip [src] (a session folder) into [dest]. Entries are prefixed with the
 * source folder's name, so the archive unpacks to a single top-level folder.
 */
fun zipDirectory(src: File, dest: File) {
    ZipOutputStream(BufferedOutputStream(dest.outputStream())).use { zos ->
        src.walkTopDown().filter { it.isFile }.forEach { file ->
            val relative = file.relativeTo(src).path
            zos.putNextEntry(ZipEntry("${src.name}/$relative"))
            file.inputStream().use { it.copyTo(zos) }
            zos.closeEntry()
        }
    }
}
