package com.pluck.app.eyes

import com.pluck.core.model.GameState
import com.pluck.vision.BoardGeometry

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
)
