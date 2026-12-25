package com.pluck.core.model

/**
 * How Pluck runs a session (spec §6).
 *
 * The mode changes what the Hands are allowed to do; the Brain decides the
 * same way in every mode. Only [LIVE] may actually tap the real app.
 */
enum class Mode {
    /** Runs on saved screenshots and recordings. No live app, no taps. */
    REPLAY,

    /** Reads the live screen and shows what it *would* tap. No taps performed. */
    WATCH_ONLY,

    /** Taps the live app, within the rules. */
    LIVE;

    /** Whether this mode is permitted to perform real taps on the live app. */
    val tapsAllowed: Boolean get() = this == LIVE
}
