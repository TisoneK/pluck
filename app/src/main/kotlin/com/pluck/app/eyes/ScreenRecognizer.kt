package com.pluck.app.eyes

import com.pluck.core.model.GameState

/**
 * The Eyes' interpretation half (spec §2): turn a captured [Frame] into the
 * game-agnostic [GameState] the Brain reads. This is where a card's reference
 * images and tap areas are used for template matching.
 *
 * One recognizer per game card. When the screen is not understood, it must
 * return [com.pluck.core.model.ScreenKind.UNKNOWN] rather than guess (spec §8).
 */
interface ScreenRecognizer {

    fun recognize(frame: Frame): GameState
}
