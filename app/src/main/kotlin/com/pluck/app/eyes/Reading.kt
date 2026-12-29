package com.pluck.app.eyes

import com.pluck.core.model.GameState
import com.pluck.vision.BoardGeometry
import com.pluck.vision.RevealedRow

/**
 * A recognition result paired with how confident the Eyes are in it (ADR-1).
 * Confidence lives here in the app layer so `core`'s [GameState] stays pure and
 * portable; the engine's clarify/confirm gate reads it.
 *
 * [geometry] carries where to tap this frame (ratio coordinates), when the screen
 * is a board and the targets could be located — null otherwise. It drives the
 * tap-target preview and (later) the tap plan; it is intentionally outside the
 * pure [GameState] because it is pixel geometry.
 */
data class Reading(
    val state: GameState,
    val confidence: Double,
    val geometry: BoardGeometry? = null,
    /**
     * The revealed ladder rows read from this frame (ADR-3): for each readable
     * row, which column(s) held the stale-apple bomb. Empty off a reveal (the
     * read is gated on vivid reveal cells). The engine stitches these across the
     * end-of-round reveal/scroll frames into one per-round board. Like [geometry]
     * it is pixel-derived, so it lives here, outside the pure [GameState].
     */
    val revealedRows: List<RevealedRow> = emptyList(),
)
