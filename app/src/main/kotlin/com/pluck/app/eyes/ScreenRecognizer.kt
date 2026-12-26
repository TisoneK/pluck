package com.pluck.app.eyes

/**
 * The Eyes' interpretation half (spec §2): turn a captured [Frame] into a
 * [Reading] — the game-agnostic [com.pluck.core.model.GameState] the Brain
 * reads, plus how confident the recognition is (ADR-1). The confidence drives
 * the engine's clarify/confirm gate so it never acts on a shaky read.
 *
 * One recognizer per game card. When the screen is not understood, it must
 * report [com.pluck.core.model.ScreenKind.UNKNOWN] rather than guess (spec §8).
 */
interface ScreenRecognizer {

    fun recognize(frame: Frame): Reading
}
