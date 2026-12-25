package com.pluck.app.eyes

/**
 * The Eyes' capture half (spec §2): obtain the current screen image. The
 * source differs by mode — MediaProjection for live play, saved files for
 * Replay — but the engine only ever sees [Frame]s.
 */
interface ScreenReader {

    /** Capture the current frame, or null if none is available right now. */
    suspend fun capture(): Frame?

    /** Release any capture resources (projection, open files). */
    fun close() {}
}
