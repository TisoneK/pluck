package com.pluck.app.eyes

import com.pluck.core.model.GameState

/**
 * A recognition result paired with how confident the Eyes are in it (ADR-1).
 * Confidence lives here in the app layer so `core`'s [GameState] stays pure and
 * portable; the engine's clarify/confirm gate reads it.
 */
data class Reading(val state: GameState, val confidence: Double)
