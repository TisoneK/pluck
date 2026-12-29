package com.pluck.app.record

import android.graphics.Bitmap
import com.pluck.app.eyes.Frame
import com.pluck.core.model.RevealedBoard
import java.io.File
import java.util.Locale

/**
 * Records a session's captured frames as JPEG screenshots in a per-session
 * folder, plus a small `session.json` describing the run.
 *
 * Screenshots (not video) because recognition and Replay work per-frame: the
 * saved frames feed [com.pluck.app.eyes.ReplayScreenReader] and give real
 * sample images for building and testing recognition and for later analysis.
 *
 * Saving is throttled by time (see [maybeSave]) and deduplicated: a frame that
 * is near-identical to the last saved one (perceptual dHash within
 * [DEDUP_THRESHOLD]) is skipped, so a still screen collapses to one frame while
 * every real change is kept. Thresholds were tuned on real session frames.
 */
class SessionRecorder(val directory: File) {

    private var saved = 0
    private var lastSaveMs = 0L
    private var lastHash: Long? = null
    private var boardsWritten = 0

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

        // Dedup: skip a frame that looks the same as the last one we saved.
        val hash = dHash(frame.bitmap)
        val prev = lastHash
        if (prev != null && hammingDistance(hash, prev) < DEDUP_THRESHOLD) {
            lastSaveMs = nowMs // checked this slot; re-check at the next interval
            return false
        }

        val file = File(directory, "frame_%06d.jpg".format(saved + 1))
        return try {
            file.outputStream().use { out ->
                frame.bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            saved++
            lastSaveMs = nowMs
            lastHash = hash
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * 64-bit difference hash: scale to 9×8 grayscale and, per row, compare each
     * pixel with its right neighbour. Robust to JPEG noise and tiny shimmer,
     * sensitive to real structural change (a revealed tile, a new screen).
     */
    private fun dHash(bitmap: Bitmap): Long {
        val w = 9
        val h = 8
        val small = Bitmap.createScaledBitmap(bitmap, w, h, true)
        var hash = 0L
        var idx = 0
        for (y in 0 until h) {
            for (x in 0 until w - 1) {
                if (luma(small.getPixel(x, y)) > luma(small.getPixel(x + 1, y))) {
                    hash = hash or (1L shl idx)
                }
                idx++
            }
        }
        small.recycle()
        return hash
    }

    private fun luma(color: Int): Int {
        val r = (color shr 16) and 0xFF
        val g = (color shr 8) and 0xFF
        val b = color and 0xFF
        return (r * 299 + g * 587 + b * 114) / 1000
    }

    private fun hammingDistance(a: Long, b: Long): Int = java.lang.Long.bitCount(a xor b)

    /**
     * Append one round's revealed board to `boards.jsonl` in the session folder
     * (ADR-3, B-2026-12-29-1): one JSON line per round, in round order, so the
     * pattern track gets a dense time-ordered position table inside the Watch
     * recording (the file ships in the export zip with the frames). A null/empty
     * board writes nothing — couldn't-read ⇒ record nothing (spec §8). Returns
     * whether a line was written.
     */
    fun recordBoard(timestampMillis: Long, board: RevealedBoard?): Boolean {
        if (board == null || board.isEmpty) return false
        val round = boardsWritten + 1
        val rows = board.rows.joinToString(",") { r ->
            val mult = String.format(Locale.ROOT, "%.2f", r.multiplier)
            val cols = r.bombColumns.joinToString(",")
            """{"row":${r.row},"multiplier":$mult,"bombColumns":[$cols]}"""
        }
        val line = """{"round":$round,"ts":$timestampMillis,"rows":[$rows]}""" + "\n"
        return try {
            File(directory, BOARDS_FILE).appendText(line)
            boardsWritten = round
            true
        } catch (e: Exception) {
            false
        }
    }

    /** How many per-round boards have been recorded to `boards.jsonl`. */
    val boardCount: Int get() = boardsWritten

    /** Write the session metadata file. Safe to call once at the end. */
    fun finish(mode: String, startedAtMs: Long, stoppedAtMs: Long, width: Int, height: Int) {
        val json = buildString {
            append("{\n")
            append("  \"mode\": \"").append(mode).append("\",\n")
            append("  \"startedAt\": ").append(startedAtMs).append(",\n")
            append("  \"stoppedAt\": ").append(stoppedAtMs).append(",\n")
            append("  \"frames\": ").append(saved).append(",\n")
            append("  \"boards\": ").append(boardsWritten).append(",\n")
            append("  \"captureWidth\": ").append(width).append(",\n")
            append("  \"captureHeight\": ").append(height).append("\n")
            append("}\n")
        }
        runCatching { File(directory, "session.json").writeText(json) }
    }

    companion object {
        /** Time-ordered per-round revealed boards, one JSON object per line (ADR-3). */
        const val BOARDS_FILE = "boards.jsonl"

        private const val JPEG_QUALITY = 80

        // A saved frame within this dHash Hamming distance of the previous one
        // is treated as a duplicate and skipped. 3 drops exact/near-exact stills
        // while keeping real changes (tuned on real session frames).
        private const val DEDUP_THRESHOLD = 3
    }
}
