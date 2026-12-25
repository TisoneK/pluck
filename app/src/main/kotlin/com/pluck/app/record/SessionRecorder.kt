package com.pluck.app.record

import android.graphics.Bitmap
import com.pluck.app.eyes.Frame
import java.io.File

/**
 * Records a session's captured frames as JPEG screenshots in a per-session
 * folder, plus a small `session.json` describing the run.
 *
 * Screenshots (not video) because recognition and Replay work per-frame: the
 * saved frames feed [com.pluck.app.eyes.ReplayScreenReader] and give real
 * sample images for building and testing recognition and for later analysis.
 * Saving is throttled (see [maybeSave]) so a folder stays a manageable size.
 */
class SessionRecorder(val directory: File) {

    private var saved = 0
    private var lastSaveMs = 0L

    val frameCount: Int get() = saved

    init {
        directory.mkdirs()
    }

    /**
     * Save [frame] as JPEG if at least [minIntervalMs] has passed since the
     * last save. Returns true if it was written. Does not recycle the bitmap.
     */
    fun maybeSave(frame: Frame, nowMs: Long, minIntervalMs: Long): Boolean {
        if (saved > 0 && nowMs - lastSaveMs < minIntervalMs) return false
        val file = File(directory, "frame_%06d.jpg".format(saved + 1))
        return try {
            file.outputStream().use { out ->
                frame.bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            saved++
            lastSaveMs = nowMs
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Write the session metadata file. Safe to call once at the end. */
    fun finish(mode: String, startedAtMs: Long, stoppedAtMs: Long, width: Int, height: Int) {
        val json = buildString {
            append("{\n")
            append("  \"mode\": \"").append(mode).append("\",\n")
            append("  \"startedAt\": ").append(startedAtMs).append(",\n")
            append("  \"stoppedAt\": ").append(stoppedAtMs).append(",\n")
            append("  \"frames\": ").append(saved).append(",\n")
            append("  \"captureWidth\": ").append(width).append(",\n")
            append("  \"captureHeight\": ").append(height).append("\n")
            append("}\n")
        }
        runCatching { File(directory, "session.json").writeText(json) }
    }

    companion object {
        private const val JPEG_QUALITY = 80
    }
}
