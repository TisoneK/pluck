package com.pluck.app.hands

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/**
 * The accessibility service that actually dispatches taps as gestures. It is
 * the only component in Pluck that can touch another app, and only in Live
 * mode (spec §6). It must be enabled by the owner in system settings.
 *
 * The companion holds the running instance so [AccessibilityHands] can reach it.
 */
class PluckAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Pluck reads the screen through MediaProjection, not accessibility
        // events, so nothing to do here.
    }

    override fun onInterrupt() {
        // System asked us to stop; the engine observes this as an interruption.
    }

    /** Dispatch a single tap gesture. Returns true if the system accepted it. */
    suspend fun dispatchTap(tap: Tap): Boolean = suspendCoroutine { cont ->
        val path = Path().apply { moveTo(tap.x, tap.y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, TAP_DURATION_MS)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        val dispatched = dispatchGesture(
            gesture,
            object : GestureResultCallback() {
                override fun onCompleted(description: GestureDescription?) = cont.resume(true)
                override fun onCancelled(description: GestureDescription?) = cont.resume(false)
            },
            null,
        )
        if (!dispatched) cont.resume(false)
    }

    companion object {
        private const val TAP_DURATION_MS = 60L

        @Volatile
        var instance: PluckAccessibilityService? = null
            private set
    }
}
