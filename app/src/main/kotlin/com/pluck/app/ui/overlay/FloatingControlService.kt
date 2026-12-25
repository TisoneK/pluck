package com.pluck.app.ui.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import com.pluck.app.R
import com.pluck.app.databinding.ViewFloatingControlBinding

/**
 * Foreground service that hosts a running session and shows the floating
 * control — stop, mode, rounds, profit/loss (spec §9). Pressing stop ends the
 * session from any state (spec §8, §12) by stopping the service, which cancels
 * the engine's coroutine scope ([lifecycleScope]).
 *
 * Scaffold: the overlay and foreground notification are wired; constructing and
 * running [com.pluck.app.engine.PluckEngine] from the chosen config is the next
 * step.
 */
class FloatingControlService : LifecycleService() {

    private var overlay: View? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundCompat()
        showOverlay()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        // TODO: read the chosen Mode/Rules/card name from the intent, build the
        //  Eyes/Hands for that mode, then:
        //    lifecycleScope.launch { engine.run(); stopSelf() }
        return START_NOT_STICKY
    }

    private fun showOverlay() {
        val binding = ViewFloatingControlBinding.inflate(LayoutInflater.from(this))
        binding.status.text = getString(R.string.app_name)
        binding.stopButton.setOnClickListener { stopSelf() }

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
        overlay?.let { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) }
        overlay = null
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 1
    }
}
