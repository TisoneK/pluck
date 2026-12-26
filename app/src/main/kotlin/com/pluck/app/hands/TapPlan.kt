package com.pluck.app.hands

import com.pluck.core.model.Decision
import com.pluck.core.model.GameState
import com.pluck.vision.BoardGeometry
import com.pluck.vision.RatioPoint

/**
 * Turns a Brain [Decision] into a tap target for a specific game (spec §3
 * "Reference images and tap areas"). One plan per card.
 *
 * The target is returned in **ratio** coordinates ([RatioPoint], 0..1 of the
 * frame), located from the per-frame [BoardGeometry] the Eyes produced — not
 * fixed pixels — so it is resolution-independent and follows the scrolling
 * board. The Hands scale the ratio to real display pixels at dispatch time.
 *
 * Returns null when there is nothing to tap: a [Decision.Wait]/[Decision.Stop],
 * or an actionable decision whose target could not be located this frame (no
 * geometry) — the engine must then NOT tap (spec §8).
 */
interface TapPlan {

    fun tapFor(decision: Decision, state: GameState, geometry: BoardGeometry?): RatioPoint?
}
