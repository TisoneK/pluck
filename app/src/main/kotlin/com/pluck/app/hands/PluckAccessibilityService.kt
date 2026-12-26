package com.pluck.app.hands

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.util.DisplayMetrics
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.pluck.vision.RatioPoint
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

    /**
     * Dispatch a single tap at [point] (ratios). The ratio is scaled to the real
     * display size here — the one place that knows it — so taps land correctly
     * whatever the (possibly half-res) capture size was. Returns true if the
     * system accepted the gesture.
     */
    suspend fun dispatchTap(point: RatioPoint): Boolean {
        val tap = resolve(point) ?: return false
        return dispatchTap(tap)
    }

    /** Ratio → device pixels, using the real (full) display size. */
    private fun resolve(point: RatioPoint): Tap? {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        (getSystemService(WINDOW_SERVICE) as? WindowManager)
            ?.defaultDisplay?.getRealMetrics(metrics) ?: return null
        val w = metrics.widthPixels
        val h = metrics.heightPixels
        if (w <= 0 || h <= 0) return null
        return Tap((point.x * w).toFloat(), (point.y * h).toFloat())
    }

    /** Dispatch a single tap gesture at resolved pixels. Returns true if accepted. */
    private suspend fun dispatchTap(tap: Tap): Boolean = suspendCoroutine { cont ->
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
