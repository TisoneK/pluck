package com.pluck.app.eyes

/**
 * The Eyes as the engine sees them: a single call that captures the current
 * screen and interprets it into a [Reading] (ADR-1). Combining capture and
 * recognition behind one seam keeps [com.pluck.app.engine.PluckEngine] off the
 * Android `Frame`/`Bitmap`, so the loop is testable with canned readings.
 */
interface Eyes {

    /** Capture and interpret the current screen, or null if there is nothing to read. */
    suspend fun look(): Reading?

    /** Release capture resources. */
    fun close() {}
}

/** Production [Eyes]: a [ScreenReader] feeding a [ScreenRecognizer]. */
class CapturingEyes(
    private val reader: ScreenReader,
    private val recognizer: ScreenRecognizer,
) : Eyes {
    override suspend fun look(): Reading? = reader.capture()?.let { recognizer.recognize(it) }
    override fun close() = reader.close()
}
