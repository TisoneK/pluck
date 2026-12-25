package com.pluck.app.hands

import com.pluck.core.model.Decision
import com.pluck.core.model.GameState

/**
 * Turns a Brain [Decision] into a physical [Tap] for a specific game (spec §3
 * "Reference images and tap areas"). One plan per card; the coordinates come
 * from the card's tap areas scaled to the current screen.
 *
 * Returns null when a decision needs no tap (e.g. [Decision.Wait]).
 */
interface TapPlan {

    fun tapFor(decision: Decision, state: GameState): Tap?
}
