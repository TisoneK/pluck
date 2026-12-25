package com.pluck.app.hands

/**
 * Live Hands: dispatches taps through the [PluckAccessibilityService]. If the
 * service is not connected (owner hasn't enabled it), [tap] returns false and
 * the engine treats it as a tap with no effect (spec §8).
 */
class AccessibilityHands : Hands {

    override suspend fun tap(tap: Tap): Boolean {
        val service = PluckAccessibilityService.instance ?: return false
        return service.dispatchTap(tap)
    }
}
