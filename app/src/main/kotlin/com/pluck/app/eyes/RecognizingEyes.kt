package com.pluck.app.eyes

import com.pluck.app.record.SessionRecorder
import com.pluck.core.model.ScreenKind
import kotlinx.coroutines.delay

/**
 * Watch-only / Live [Eyes] (ADR-1): capture the screen, optionally record the
 * frame, and recognise it — all behind the one seam the engine drives.
 *
 * Two behaviours matter on a real device:
 *  - **Throttle.** Capture is spaced by [minIntervalMillis] so a stable screen
 *    does not spin OCR as fast as the loop will go (the engine's loop has no
 *    delay between a decision and the next read).
 *  - **Off the main thread.** ML Kit's reader blocks; the engine must run on a
 *    background dispatcher, which this seam assumes (it never touches the UI).
 *
 * It holds while [paused] is true so the overlay's pause button works, retries a
 * momentary capture miss before giving up, and recycles each frame's bitmap
 * after use. The underlying reader is owned by the caller (so the engine can be
 * restarted over the same projection); [close] frees it only if asked.
 */
class RecognizingEyes(
    private val reader: ScreenReader,
    private val recognizer: ScreenRecognizer,
    private val recorder: SessionRecorder? = null,
    /** Called every tick with the raw read (null on a capture miss), for a live readout. */
    private val onRead: ((Reading?) -> Unit)? = null,
    /**
     * When true, save every captured frame (diagnostics: a whole run until Stop),
     * not only recognised gameplay. Default false keeps the privacy gating that
     * skips non-game screens (e.g. when the user switches apps). Owner opt-in.
     */
    private val recordAll: Boolean = false,
    private val paused: () -> Boolean = { false },
    private val minIntervalMillis: Long = 350,
    private val saveIntervalMillis: Long = 1000,
    private val now: () -> Long = System::currentTimeMillis,
    private val closeReader: Boolean = false,
) : Eyes {

    private var lastLookMs = 0L

    override suspend fun look(): Reading? {
        while (paused()) delay(minIntervalMillis)

        val sinceLast = now() - lastLookMs
        if (sinceLast < minIntervalMillis) delay(minIntervalMillis - sinceLast)
        lastLookMs = now()

        val frame = capture()
        if (frame == null) {
            onRead?.invoke(null)
            return null
        }
        return try {
            val reading = recognizer.recognize(frame)
            onRead?.invoke(reading)
            // By default record only recognised gameplay frames: when the user
            // switches to another app (or any non-game screen) the capture is an
            // UNKNOWN screen and must NOT be saved — that would write screenshots
            // of their other apps into the recording. With [recordAll] on (an
            // explicit owner opt-in for diagnostics), save every frame so a whole
            // run — result and transition screens included — can be captured.
            if (recordAll || reading.state.screen != ScreenKind.UNKNOWN) {
                recorder?.maybeSave(frame, now(), saveIntervalMillis)
            }
            reading
        } finally {
            frame.bitmap.recycle()
        }
    }

    /** A momentary null from the projection is common; retry a few times first. */
    private suspend fun capture(): Frame? {
        repeat(CAPTURE_RETRIES) {
            val frame = try {
                reader.capture()
            } catch (e: Exception) {
                null
            }
            if (frame != null) return frame
            delay(minIntervalMillis)
        }
        return null
    }

    override fun close() {
        if (closeReader) reader.close()
    }

    private companion object {
        const val CAPTURE_RETRIES = 3
    }
}
