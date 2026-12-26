package com.pluck.app.hands

import com.pluck.vision.RatioPoint

/**
 * Live Hands: dispatches taps through the [PluckAccessibilityService]. If the
 * service is not connected (owner hasn't enabled it), [tap] returns false and
 * the engine treats it as a tap with no effect (spec §8).
 */
class AccessibilityHands : Hands {

    override suspend fun tap(point: RatioPoint): Boolean {
        val service = PluckAccessibilityService.instance ?: return false
        return service.dispatchTap(point)
    }
}
