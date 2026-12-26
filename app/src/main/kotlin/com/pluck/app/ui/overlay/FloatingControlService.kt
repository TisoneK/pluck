package com.pluck.app.ui.overlay

import android.annotation.SuppressLint
import android.app.Activity
import android.content.res.ColorStateList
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
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.widget.TextViewCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.google.android.material.color.MaterialColors
import com.google.android.material.R as MaterialR
import com.pluck.app.R
import com.pluck.app.card.CardRegistry
import com.pluck.app.card.appleoffortune.AppleOfFortuneBinding
import com.pluck.app.databinding.ViewFloatingControlBinding
import com.pluck.app.engine.EngineListener
import com.pluck.app.engine.EngineOutcome
import com.pluck.app.engine.PluckEngine
import com.pluck.app.eyes.MediaProjectionScreenReader
import com.pluck.app.eyes.RecognizingEyes
import com.pluck.app.eyes.ScreenReader
import com.pluck.app.hands.NoOpHands
import com.pluck.app.logbook.InMemoryLogbook
import com.pluck.app.record.SessionRecorder
import com.pluck.app.ui.summary.SummaryActivity
import com.pluck.core.model.Decision
import com.pluck.core.model.GameState
import com.pluck.core.model.Mode
import com.pluck.core.model.Rules
import com.pluck.core.model.ScreenKind
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service that hosts a running session and shows the floating
 * control — a draggable card that can collapse to a bubble (spec §9). Pressing
 * stop ends the session from any state (spec §8, §12) by stopping the service,
 * which cancels the engine's coroutine scope ([lifecycleScope]).
 *
 * First Eyes increment: when started with a MediaProjection consent token, it
 * captures the live screen and reports the frame size and rate in the overlay.
 * The overlay keeps the screen awake so a session survives the display dimming.
 * Recognition (turning frames into game state) and the Brain/Hands come next.
 */
class FloatingControlService : LifecycleService() {

    private var overlay: View? = null
    private var statusView: TextView? = null

    private var projection: MediaProjection? = null
    private var reader: MediaProjectionScreenReader? = null

    private var recorder: SessionRecorder? = null
    private var startedAtMs = 0L
    private var captureWidth = 0
    private var captureHeight = 0
    private var modeName = "WATCH_ONLY"

    @Volatile
    private var paused = false

    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var windowManager: WindowManager
    private lateinit var binding: ViewFloatingControlBinding

    // FLAG_KEEP_SCREEN_ON stops the display sleeping while a session runs, which
    // also keeps MediaProjection alive (it would otherwise stop on screen-off).
    private val layoutParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
        PixelFormat.TRANSLUCENT,
    ).apply { gravity = Gravity.TOP or Gravity.START }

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
            modeName = intent.getStringExtra(EXTRA_MODE) ?: modeName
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

        // Capture at a reduced resolution — far less work per frame, and enough
        // detail for watching / recognition. Tune CAPTURE_SCALE as needed.
        val metrics = resources.displayMetrics
        captureWidth = (metrics.widthPixels * CAPTURE_SCALE).toInt()
        captureHeight = (metrics.heightPixels * CAPTURE_SCALE).toInt()
        val reader = MediaProjectionScreenReader(
            projection = projection,
            width = captureWidth,
            height = captureHeight,
            densityDpi = metrics.densityDpi,
        )
        this.reader = reader

        val base = File(getExternalFilesDir("recordings") ?: filesDir, "session_${System.currentTimeMillis()}")
        recorder = SessionRecorder(base)
        startedAtMs = System.currentTimeMillis()

        runReadout(reader)
    }

    /**
     * Drive the engine over the live screen in Watch-only mode and show what it
     * reads and what it *would* do (spec §6, §9). The engine captures, records
     * and recognises through [RecognizingEyes]; its [EngineListener.onDecision]
     * feeds the overlay. It never taps ([NoOpHands]) and nothing is persisted
     * ([InMemoryLogbook]) — this is observation, not play.
     *
     * The engine stops cleanly on an unknown screen (spec §8); for a passive
     * readout that just means the user stepped into a menu, so we observe again
     * after a short pause rather than ending the service. Only the stop button
     * ends it (by cancelling [lifecycleScope]).
     */
    private fun runReadout(reader: ScreenReader) {
        val binding = CardRegistry.byName(CARD_NAME) ?: AppleOfFortuneBinding()
        val eyes = RecognizingEyes(
            reader = reader,
            recognizer = binding.recognizer,
            recorder = recorder,
            paused = { paused },
            minIntervalMillis = READ_INTERVAL_MS,
            saveIntervalMillis = SAVE_INTERVAL_MS,
        )
        val listener = object : EngineListener {
            override fun onDecision(state: GameState, decision: Decision) {
                // A would-be Stop (unknown screen, card mismatch, interruption) is
                // not an end here — it just means there is no game to read right
                // now, so show "Paused" and keep observing (the loop resumes).
                mainHandler.post {
                    if (decision is Decision.Stop) showPaused() else showReadout(state, decision)
                }
            }

            override fun onStopped(outcome: EngineOutcome) {
                mainHandler.post { showPaused() }
            }
        }

        lifecycleScope.launch(Dispatchers.Default) {
            while (isActive) {
                val engine = PluckEngine(
                    mode = Mode.WATCH_ONLY,
                    rules = Rules.APPLE_OF_FORTUNE_DEFAULTS,
                    binding = binding,
                    eyes = eyes,
                    hands = NoOpHands,
                    logbook = InMemoryLogbook(),
                    listener = listener,
                    pollDelayMillis = READ_INTERVAL_MS,
                )
                runCatching { engine.run() }
                if (!isActive) break
                delay(RESTART_DELAY_MS)
            }
        }
    }

    /** Fill the live readout panel (main thread): what the Eyes see and the would-be move. */
    private fun showReadout(state: GameState, decision: Decision) {
        setCaptureLine(getString(R.string.readout_recording), recording = true)
        binding.stateChip.text = screenLabel(state.screen)
        tintChip(state.screen)
        binding.balanceValue.text = state.balance?.let { "%.2f".format(it.cents / 100.0) } ?: "—"
        binding.rowValue.text = state.rowsClimbed.toString()
        binding.ladderValue.text = getString(R.string.readout_ladder, state.readCashOuts?.size ?: 0)
        binding.moveText.text = describe(decision)
    }

    /** Colour the screen chip by outcome: gold for a win, red for a loss, else neutral. */
    private fun tintChip(screen: ScreenKind) {
        val (bgAttr, fgAttr) = when (screen) {
            ScreenKind.REVEALED_WIN ->
                MaterialR.attr.colorTertiaryContainer to MaterialR.attr.colorOnTertiaryContainer
            ScreenKind.REVEALED_LOSS ->
                MaterialR.attr.colorErrorContainer to MaterialR.attr.colorOnErrorContainer
            else ->
                MaterialR.attr.colorPrimaryContainer to MaterialR.attr.colorOnPrimaryContainer
        }
        binding.stateChip.backgroundTintList =
            ColorStateList.valueOf(MaterialColors.getColor(binding.stateChip, bgAttr))
        binding.stateChip.setTextColor(MaterialColors.getColor(binding.stateChip, fgAttr))
    }

    /**
     * No game to read right now (unknown screen, mismatch, interruption, or the
     * user paused): show a calm, neutral "Paused" state rather than scary stop
     * text. The loop keeps observing and resumes on the next good read.
     */
    private fun showPaused() {
        setCaptureLine(getString(R.string.readout_paused_status), recording = false)
        binding.stateChip.text = getString(R.string.screen_paused)
        binding.stateChip.backgroundTintList =
            ColorStateList.valueOf(MaterialColors.getColor(binding.stateChip, MaterialR.attr.colorSurfaceVariant))
        binding.stateChip.setTextColor(MaterialColors.getColor(binding.stateChip, MaterialR.attr.colorOnSurfaceVariant))
        binding.balanceValue.text = DASH
        binding.rowValue.text = DASH
        binding.ladderValue.text = getString(R.string.readout_paused_note)
        binding.moveText.text = getString(R.string.readout_paused_waiting)
    }

    /** The small line under the header: a red dot + "Recording…" while live, plain "Paused" otherwise. */
    private fun setCaptureLine(text: String, recording: Boolean) {
        binding.status.text = text
        binding.status.setCompoundDrawablesRelativeWithIntrinsicBounds(
            if (recording) R.drawable.ic_rec_dot else 0, 0, 0, 0,
        )
        binding.status.compoundDrawablePadding = (6 * resources.displayMetrics.density).toInt()
        if (recording) {
            TextViewCompat.setCompoundDrawableTintList(
                binding.status,
                ColorStateList.valueOf(MaterialColors.getColor(binding.status, MaterialR.attr.colorError)),
            )
        }
    }

    private fun screenLabel(screen: ScreenKind): String = getString(
        when (screen) {
            ScreenKind.READY -> R.string.screen_ready
            ScreenKind.PICKING -> R.string.screen_picking
            ScreenKind.REVEALED_WIN -> R.string.screen_win
            ScreenKind.REVEALED_LOSS -> R.string.screen_loss
            ScreenKind.INTERRUPTED -> R.string.screen_interrupted
            ScreenKind.UNKNOWN -> R.string.screen_unknown
        },
    )

    private fun describe(decision: Decision): String = when (decision) {
        Decision.StartRound -> getString(R.string.readout_would_start)
        is Decision.PickTile ->
            getString(R.string.readout_would_pick, decision.column?.plus(1)?.toString() ?: "?")
        Decision.CashOut -> getString(R.string.readout_would_cashout)
        Decision.Wait -> getString(R.string.readout_would_wait)
        is Decision.Stop ->
            getString(R.string.readout_would_stop, decision.reason.name.lowercase().replace('_', ' '))
    }

    private fun showOverlay() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        // Material components (the Stop button) need a Material theme on the
        // inflating context; a Service doesn't carry the app theme like an
        // Activity, so wrap it explicitly.
        val themed = ContextThemeWrapper(this, R.style.Theme_Pluck)
        binding = ViewFloatingControlBinding.inflate(LayoutInflater.from(themed))
        binding.status.text = getString(R.string.eyes_starting)
        statusView = binding.status

        binding.stopButton.setOnClickListener { finishSession() }
        binding.pauseButton.setOnClickListener { togglePause() }
        binding.hideButton.setOnClickListener { collapse() }
        attachDrag(binding.dragHandle, onTap = null)
        attachDrag(binding.bubble) { expand() }

        val metrics = resources.displayMetrics
        layoutParams.x = (metrics.widthPixels - metrics.density * 210).toInt().coerceAtLeast(0)
        layoutParams.y = (metrics.density * 40).toInt()

        windowManager.addView(binding.root, layoutParams)
        overlay = binding.root
    }

    /** Stop the session and open the end-of-session summary (spec §9). */
    private fun finishSession() {
        val intent = Intent(this, SummaryActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(SummaryActivity.EXTRA_DIR, recorder?.directory?.absolutePath)
            putExtra(SummaryActivity.EXTRA_FRAMES, recorder?.frameCount ?: 0)
            putExtra(SummaryActivity.EXTRA_MODE, modeName)
            putExtra(SummaryActivity.EXTRA_STARTED, startedAtMs)
            putExtra(SummaryActivity.EXTRA_STOPPED, System.currentTimeMillis())
        }
        runCatching { startActivity(intent) }
        stopSelf()
    }

    private fun togglePause() {
        paused = !paused
        binding.pauseButton.setImageResource(
            if (paused) R.drawable.ic_play_24 else R.drawable.ic_pause_24,
        )
        binding.pauseButton.contentDescription =
            getString(if (paused) R.string.overlay_resume else R.string.overlay_pause)
        if (paused) {
            showPaused()
            binding.status.text = getString(R.string.eyes_paused, recorder?.frameCount ?: 0)
        }
    }

    private fun collapse() {
        binding.panel.visibility = View.GONE
        binding.bubble.visibility = View.VISIBLE
        startBlinking()
    }

    private fun expand() {
        binding.bubble.visibility = View.GONE
        binding.panel.visibility = View.VISIBLE
        stopBlinking()
    }

    // The collapsed bubble's eye blinks, with a random 1–10s pause between
    // blinks, so a parked session still feels alive.
    private val blink = object : Runnable {
        override fun run() {
            binding.bubbleEye.animate().alpha(0.1f).setDuration(90L).withEndAction {
                binding.bubbleEye.animate().alpha(1f).setDuration(110L).start()
            }.start()
            mainHandler.postDelayed(this, (BLINK_MIN_MS..BLINK_MAX_MS).random())
        }
    }

    private fun startBlinking() {
        mainHandler.removeCallbacks(blink)
        mainHandler.postDelayed(blink, (BLINK_MIN_MS..BLINK_MAX_MS).random())
    }

    private fun stopBlinking() {
        mainHandler.removeCallbacks(blink)
        binding.bubbleEye.animate().cancel()
        binding.bubbleEye.alpha = 1f
    }

    /** Make [view] drag the whole overlay; a touch that barely moves fires [onTap]. */
    @SuppressLint("ClickableViewAccessibility")
    private fun attachDrag(view: View, onTap: (() -> Unit)?) {
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var dragged = false
        view.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = layoutParams.x
                    startY = layoutParams.y
                    touchX = event.rawX
                    touchY = event.rawY
                    dragged = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > slop || abs(dy) > slop) dragged = true
                    layoutParams.x = startX + dx
                    layoutParams.y = startY + dy
                    overlay?.let { windowManager.updateViewLayout(it, layoutParams) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!dragged) onTap?.invoke()
                    true
                }
                else -> false
            }
        }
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
        mainHandler.removeCallbacks(blink)
        recorder?.finish(modeName, startedAtMs, System.currentTimeMillis(), captureWidth, captureHeight)
        recorder = null
        reader?.close()
        reader = null
        projection?.stop()
        projection = null
        overlay?.let { view -> runCatching { windowManager.removeView(view) } }
        overlay = null
        statusView = null
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 1
        private const val CAPTURE_SCALE = 0.5
        private const val SAVE_INTERVAL_MS = 1000L

        // How often the engine reads the live screen. Spaced out so a still
        // screen does not run OCR flat-out; tune against on-device latency.
        private const val READ_INTERVAL_MS = 350L

        // After the engine stops (e.g. the user stepped into a menu), wait this
        // long and observe again — a passive readout should not end itself.
        private const val RESTART_DELAY_MS = 600L

        private const val CARD_NAME = "Apple of Fortune"
        private const val DASH = "—"

        // The collapsed bubble's eye blinks with a random pause in this range.
        private const val BLINK_MIN_MS = 1_000L
        private const val BLINK_MAX_MS = 10_000L

        const val EXTRA_RESULT_CODE = "com.pluck.app.extra.RESULT_CODE"
        const val EXTRA_DATA = "com.pluck.app.extra.DATA"
        const val EXTRA_MODE = "com.pluck.app.extra.MODE"
    }
}
