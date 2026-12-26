package com.pluck.app.hands

import com.pluck.vision.RatioPoint

/**
 * The Hands (spec §2): perform a tap and report whether it was dispatched. The
 * engine is responsible for *confirming* the tap had a visible effect before
 * the next one — never tap twice blindly (spec §8).
 *
 * The target is in **ratio** coordinates (0..1 of the frame); the implementation
 * scales it to the device's real display pixels, so the plan stays resolution-
 * independent and survives the half-res screen capture.
 */
interface Hands {

    /** Dispatch a tap at [point] (ratios). Returns true if it was sent to the system. */
    suspend fun tap(point: RatioPoint): Boolean
}
