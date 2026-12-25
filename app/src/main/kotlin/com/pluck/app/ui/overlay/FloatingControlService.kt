package com.pluck.app.ui.overlay

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.pluck.app.R
import com.pluck.app.databinding.ViewFloatingControlBinding
import com.pluck.app.eyes.MediaProjectionScreenReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Foreground service that hosts a running session and shows the floating
 * control — stop, mode, rounds, profit/loss (spec §9). Pressing stop ends the
 * session from any state (spec §8, §12) by stopping the service, which cancels
 * the engine's coroutine scope ([lifecycleScope]).
 *
 * First Eyes increment: when started with a MediaProjection consent token, it
 * captures the live screen and reports the frame size and rate in the overlay.
 * Recognition (turning frames into game state) and the Brain/Hands come next.
 */
class FloatingControlService : LifecycleService() {

    private var overlay: View? = null
    private var statusView: TextView? = null

    private var projection: MediaProjection? = null
    private var reader: MediaProjectionScreenReader? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundCompat()
        showOverlay()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
            ?: Activity.RESULT_CANCELED
        @Suppress("DEPRECATION")
        val data = intent?.getParcelableExtra<Intent>(EXTRA_DATA)
        if (reader == null && resultCode == Activity.RESULT_OK && data != null) {
            startCapture(resultCode, data)
        }
        return START_NOT_STICKY
    }

    private fun startCapture(resultCode: Int, data: Intent) {
        val manager = getSystemService(MediaProjectionManager::class.java)
        val projection = manager.getMediaProjection(resultCode, data) ?: run {
            statusView?.text = getString(R.string.eyes_unavailable)
            return
        }
        projection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() = stopSelf()
        }, Handler(Looper.getMainLooper()))
        this.projection = projection

        val metrics = resources.displayMetrics
        val reader = MediaProjectionScreenReader(
            projection = projection,
            width = metrics.widthPixels,
            height = metrics.heightPixels,
            densityDpi = metrics.densityDpi,
        )
        this.reader = reader

        lifecycleScope.launch(Dispatchers.Default) {
            var frames = 0
            val startMs = SystemClock.elapsedRealtime()
            while (isActive) {
                val frame = reader.capture()
                if (frame != null) {
                    frames++
                    val w = frame.bitmap.width
                    val h = frame.bitmap.height
                    frame.bitmap.recycle()
                    val seconds = (SystemClock.elapsedRealtime() - startMs) / 1000.0
                    val fps = if (seconds > 0) frames / seconds else 0.0
                    val text = getString(R.string.eyes_watching, w, h, frames, fps)
                    withContext(Dispatchers.Main) { statusView?.text = text }
                }
                delay(CAPTURE_INTERVAL_MS)
            }
        }
    }

    private fun showOverlay() {
        // Material components (the Stop button) need a Material theme on the
        // inflating context; a Service doesn't carry the app theme like an
        // Activity, so wrap it explicitly.
        val themed = ContextThemeWrapper(this, R.style.Theme_Pluck)
        val binding = ViewFloatingControlBinding.inflate(LayoutInflater.from(themed))
        binding.status.text = getString(R.string.eyes_starting)
        binding.stopButton.setOnClickListener { stopSelf() }
        statusView = binding.status

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.END }

        (getSystemService(WINDOW_SERVICE) as WindowManager).addView(binding.root, params)
        overlay = binding.root
    }

    private fun startForegroundCompat() {
        val channelId = "pluck_session"
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(channelId, "Pluck session", NotificationManager.IMPORTANCE_LOW),
            )
        }
        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.tagline))
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .build()

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
    }

    override fun onDestroy() {
        reader?.close()
        reader = null
        projection?.stop()
        projection = null
        overlay?.let { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) }
        overlay = null
        statusView = null
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 1
        private const val CAPTURE_INTERVAL_MS = 500L

        const val EXTRA_RESULT_CODE = "com.pluck.app.extra.RESULT_CODE"
        const val EXTRA_DATA = "com.pluck.app.extra.DATA"
        const val EXTRA_MODE = "com.pluck.app.extra.MODE"
    }
}
