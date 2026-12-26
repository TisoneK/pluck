package com.pluck.app.eyes

import android.graphics.BitmapFactory
import java.io.File

/**
 * Replay Eyes: reads saved screenshots in order instead of a live screen
 * (spec §6 Replay). This is what lets the "Done means" replay and watch-only
 * checks run with no app and no money (spec §12).
 *
 * Frames are served one per [capture]; when the list is exhausted it returns
 * null so the engine ends cleanly. [onFrame] reports each served frame (1-based
 * index, total, file) so a UI can show it as it is processed.
 */
class ReplayScreenReader(
    private val frameFiles: List<File>,
    private val onFrame: ((index: Int, total: Int, file: File) -> Unit)? = null,
) : ScreenReader {

    private var index = 0

    /** Total frames in this recording. */
    val total: Int get() = frameFiles.size

    override suspend fun capture(): Frame? {
        if (index >= frameFiles.size) return null
        val file = frameFiles[index]
        index++
        val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return null
        onFrame?.invoke(index, frameFiles.size, file)
        return Frame(bitmap = bitmap, timestampMillis = file.lastModified())
    }
}
