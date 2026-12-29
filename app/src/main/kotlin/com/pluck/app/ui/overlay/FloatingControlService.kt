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
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import androidx.core.content.ContextCompat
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
import com.pluck.app.hands.AccessibilityHands
import com.pluck.app.hands.NoOpHands
import com.pluck.app.logbook.InMemoryLogbook
import com.pluck.app.record.RecordingExport
import com.pluck.app.record.SessionRecorder
import com.pluck.app.settings.PluckPrefs
import com.pluck.app.ui.summary.SummaryActivity
import com.pluck.core.model.Decision
import com.pluck.core.model.GameState
import com.pluck.core.model.Mode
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

    private var projection: MediaProjection? = null
    private var reader: MediaProjectionScreenReader? = null

    private var recorder: SessionRecorder? = null
    private var recordingKept = false
    private var startedAtMs = 0L
    private var captureWidth = 0
    private var captureHeight = 0
    private var modeName = "WATCH_ONLY"

    @Volatile
    private var paused = false

    // When the last trusted (non-UNKNOWN) read arrived, in ms. The readout holds
    // that read through misreads/UNKNOWN frames and only settles to "no game"
    // once no good read has come for HOLD_MS — so it sticks to the last good state.
    private var lastGoodReadMs = 0L

    // The stake read most recently this session. The loss amount is the stake, but
    // the loss screen often doesn't show it, so we remember it from the picking
    // phase to label a loss "-<stake>".
    private var lastStake: com.pluck.core.model.Money? = null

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

    // Full-screen, click-through overlay for the tap-target preview (debug aid).
    private var tapOverlay: TapTargetOverlayView? = null
    private val tapOverlayParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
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
            renderState(getString(R.string.eyes_unavailable), ContextCompat.getColor(this, R.color.pluck_loss))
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
        val cardBinding = CardRegistry.byName(CARD_NAME) ?: AppleOfFortuneBinding()
        val eyes = RecognizingEyes(
            reader = reader,
            recognizer = cardBinding.recognizer,
            recorder = recorder,
            // The readout follows the raw per-tick read so it updates live, even
            // before (or without) a gate-confirmed decision.
            onRead = { reading -> mainHandler.post { if (!paused) showLiveRead(reading) } },
            // Diagnostics opt-in (Settings): capture the whole run, not just
            // recognised gameplay, so an unbroken session can be handed over.
            recordAll = PluckPrefs.recordEntireSession(this),
            paused = { paused },
            minIntervalMillis = READ_INTERVAL_MS,
            saveIntervalMillis = SAVE_INTERVAL_MS,
        )
        val listener = object : EngineListener {
            override fun onDecision(state: GameState, decision: Decision) {
                // The confirmed decision only drives the "would-do" strip; the
                // state line is driven live by onRead above.
                mainHandler.post { if (!paused) showMove(decision) }
            }

            override fun onRoundRecorded(record: com.pluck.core.logbook.RoundRecord) {
                // Persist the round's full revealed board (ADR-3) into the Watch
                // recording as a time-ordered boards.jsonl line, so the pattern
                // track gets dense per-round bomb positions (not just the 1-2
                // row-1 reveals the end-of-round scroll leaves on screen). The
                // Watch readout's logbook is in-memory and discarded, so the
                // recording file is the durable export path here.
                recorder?.recordBoard(record.timestampMillis, record.revealedBoard)
            }

            override fun onStopped(outcome: EngineOutcome) {
                mainHandler.post { binding.moveStrip.visibility = View.GONE }
            }
        }

        val mode = runCatching { Mode.valueOf(modeName) }.getOrDefault(Mode.WATCH_ONLY)
        // Live taps go through the accessibility service; every other mode never taps.
        val hands = if (mode == Mode.LIVE) AccessibilityHands() else NoOpHands
        // The owner's saved game settings, read once and locked for this session (spec §5).
        val rules = PluckPrefs.rules(this)

        lifecycleScope.launch(Dispatchers.Default) {
            while (isActive) {
                val engine = PluckEngine(
                    mode = mode,
                    rules = rules,
                    binding = cardBinding,
                    eyes = eyes,
                    hands = hands,
                    logbook = InMemoryLogbook(),
                    listener = listener,
                    pollDelayMillis = READ_INTERVAL_MS,
                )
                runCatching { engine.run() }
                if (!isActive) break
                // Watch/Replay re-observe after a stop (the user just stepped into a
                // menu). LIVE must NOT silently restart — re-running could re-tap a
                // round (spec §8); end the loop and wait for the owner.
                if (mode == Mode.LIVE) break
                delay(RESTART_DELAY_MS)
            }
        }
    }

    /**
     * The live readout mirrors what the Eyes see (not only confirmed decisions):
     * the state line + balance/row update on each good read. Misreads do NOT reset
     * it — the last good state is held until no good read has arrived for
     * [HOLD_MS], which bridges the classifier's gaps so the display stays steady.
     */
    private fun showLiveRead(reading: com.pluck.app.eyes.Reading?) {
        val state = reading?.state
        if (state == null || state.screen == ScreenKind.UNKNOWN) {
            // Off a game screen we may still have read the LineBet account balance
            // (the top-left pill on the lobby/menu/games tab) — keep it fresh so it
            // isn't a dash there. Only the per-round stats go stale.
            state?.balance?.let { binding.balanceValue.text = "%.2f".format(it.cents / 100.0) }
            updateTapTargets(null) // no board → no targets
            // A misread/blank frame must not wipe the readout. Keep the last good
            // state until no good read has come for HOLD_MS, then settle to the
            // idle "Watching…" state (not "Paused" — the user hasn't paused; the
            // eyes just have no game to read yet). This holds instead of resetting
            // each tick.
            if (lastGoodReadMs == 0L || System.currentTimeMillis() - lastGoodReadMs > HOLD_MS) {
                showIdle()
            }
            return
        }
        lastGoodReadMs = System.currentTimeMillis()
        renderState(screenLabel(state.screen), stateColor(state.screen))
        tintBubble(state.screen)
        // Keep the last good balance if this frame missed it, so it doesn't blink.
        state.balance?.let { binding.balanceValue.text = "%.2f".format(it.cents / 100.0) }
        // Remember the stake while it's readable (picking phase) to label a loss.
        state.stake?.let { lastStake = it }
        // Humanised: show the row the player is on (1-based), not rows climbed.
        binding.rowValue.text = (state.rowsClimbed + 1).toString()
        renderWinnings(state)
        updateTapTargets(reading)
    }

    /**
     * The round's money delta, shown the way the app does: "+2.46" green while
     * winnings are riding or on a win, "-<stake>" red on a loss, "—" on a fresh
     * board. A missed read on a live round holds the last value (no blink).
     *
     * A loss is ALWAYS red and negative — never a green "+". The amount lost is the
     * stake, which is read during the picking phase, so prefer this frame's stake
     * and fall back to the last stake seen this round (the loss screen itself often
     * doesn't show it). Only when neither is known do we omit the amount.
     */
    private fun renderWinnings(state: GameState) {
        val win = ContextCompat.getColor(this, R.color.pluck_win)
        val loss = ContextCompat.getColor(this, R.color.pluck_loss)
        val neutral = MaterialColors.getColor(binding.winningsValue, MaterialR.attr.colorOnSurface)
        when {
            state.screen == ScreenKind.REVEALED_LOSS -> {
                val lost = state.stake ?: lastStake
                binding.winningsValue.text =
                    if (lost != null) "-%.2f".format(lost.cents / 100.0)
                    else getString(R.string.readout_winnings_none)
                binding.winningsValue.setTextColor(loss)
            }
            state.winnings != null -> {
                binding.winningsValue.text = "+%.2f".format(state.winnings!!.cents / 100.0)
                binding.winningsValue.setTextColor(win)
            }
            state.screen == ScreenKind.READY -> {
                binding.winningsValue.text = getString(R.string.readout_winnings_none)
                binding.winningsValue.setTextColor(neutral)
            }
            // else: a live round with no fresh read — hold the last value.
        }
    }

    /** A confirmed decision drives only the would-be-move strip; the state line is live. */
    private fun showMove(decision: Decision) {
        val move = moveText(decision)
        if (move == null) {
            binding.moveStrip.visibility = View.GONE
        } else {
            binding.moveText.text = move
            binding.moveStrip.visibility = View.VISIBLE
        }
    }

    /**
     * The user tapped Pause: a deliberate hold, shown in gold. Everything is kept
     * exactly as it was (balance, row, winnings) so resuming is seamless.
     */
    private fun showPaused() {
        renderState(getString(R.string.screen_paused), stateColor(null))
        tintBubble(null)
        binding.moveStrip.visibility = View.GONE
        tapOverlay?.clear()
    }

    /**
     * Auto-idle: the eyes are on but there's no game to read (a non-game screen,
     * a mismatch, an interruption, or a round hasn't started). A calm, neutral
     * "Watching…" — distinct from the user's deliberate "Paused". The account
     * balance (held above) stays, but a stale winnings is cleared to "—" because
     * the previous round is over.
     */
    private fun showIdle() {
        val neutral = MaterialColors.getColor(binding.stateText, MaterialR.attr.colorOnSurface)
        renderState(getString(R.string.screen_watching), neutral)
        tintBubble(null)
        binding.moveStrip.visibility = View.GONE
        binding.winningsValue.text = getString(R.string.readout_winnings_none)
        binding.winningsValue.setTextColor(neutral)
        tapOverlay?.clear()
    }

    /**
     * Tint the collapsed bubble by state so its colour alone signals what's
     * happening while the panel is hidden: soft emerald reading, gold win, red
     * loss, neutral grey when paused / no game.
     */
    private fun tintBubble(screen: ScreenKind?) {
        val (bgAttr, fgAttr) = when (screen) {
            ScreenKind.REVEALED_WIN ->
                MaterialR.attr.colorTertiaryContainer to MaterialR.attr.colorOnTertiaryContainer
            ScreenKind.REVEALED_LOSS ->
                MaterialR.attr.colorErrorContainer to MaterialR.attr.colorOnErrorContainer
            null, ScreenKind.UNKNOWN ->
                MaterialR.attr.colorSurfaceVariant to MaterialR.attr.colorOnSurfaceVariant
            else ->
                MaterialR.attr.colorPrimaryContainer to MaterialR.attr.colorOnPrimaryContainer
        }
        binding.bubble.backgroundTintList =
            ColorStateList.valueOf(MaterialColors.getColor(binding.bubble, bgAttr))
        binding.bubbleEye.imageTintList =
            ColorStateList.valueOf(MaterialColors.getColor(binding.bubbleEye, fgAttr))
    }

    /** Set the single status line: the state word, coloured to signal the state. */
    private fun renderState(text: String, color: Int) {
        binding.stateText.text = text
        binding.stateText.setTextColor(color)
    }

    /**
     * The status word's colour conveys the state (the dot is gone): green win,
     * red loss, gold paused / no-game, neutral while actively reading.
     */
    private fun stateColor(screen: ScreenKind?): Int = when (screen) {
        ScreenKind.REVEALED_WIN -> ContextCompat.getColor(this, R.color.pluck_win)
        ScreenKind.REVEALED_LOSS -> ContextCompat.getColor(this, R.color.pluck_loss)
        null, ScreenKind.UNKNOWN, ScreenKind.INTERRUPTED ->
            ContextCompat.getColor(this, R.color.pluck_gold)
        else -> MaterialColors.getColor(binding.stateText, MaterialR.attr.colorOnSurface)
    }

    /** The would-be move as text, or null when there is nothing to tap (wait / stop). */
    private fun moveText(decision: Decision): String? = when (decision) {
        Decision.StartRound -> getString(R.string.readout_would_start)
        is Decision.PickTile ->
            getString(R.string.readout_would_pick, decision.column?.plus(1)?.toString() ?: "?")
        Decision.CashOut -> getString(R.string.readout_would_cashout)
        Decision.Wait, is Decision.Stop -> null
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

    private fun showOverlay() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        // Material components (the Stop button) need a Material theme on the
        // inflating context; a Service doesn't carry the app theme like an
        // Activity, so wrap it explicitly.
        val themed = ContextThemeWrapper(this, R.style.Theme_Pluck)
        binding = ViewFloatingControlBinding.inflate(LayoutInflater.from(themed))
        renderState(
            getString(R.string.eyes_starting),
            MaterialColors.getColor(binding.stateText, MaterialR.attr.colorOnSurface),
        )
        // Placeholder until the first good read; thereafter the stats hold their
        // last-known values even through pauses and non-game screens.
        binding.balanceValue.text = DASH
        binding.rowValue.text = DASH
        binding.winningsValue.text = DASH

        binding.stopButton.setOnClickListener { finishSession() }
        binding.pauseButton.setOnClickListener { togglePause() }
        binding.hideButton.setOnClickListener { collapse() }
        // The whole card is the drag surface; the buttons (clickable children)
        // consume their own touches, so dragging anywhere else moves the card.
        attachDrag(binding.panel, onTap = null)
        attachDrag(binding.bubble) { expand() }

        val metrics = resources.displayMetrics
        layoutParams.x = (metrics.widthPixels - metrics.density * 210).toInt().coerceAtLeast(0)
        layoutParams.y = (metrics.density * 40).toInt()

        windowManager.addView(binding.root, layoutParams)
        overlay = binding.root

        // Click-through full-screen layer for the tap-target preview; draws only
        // when the debug toggle is on and a board is in view. Added behind nothing
        // and never consumes touches, so it can't interfere with the live app.
        tapOverlay = TapTargetOverlayView(this).also {
            runCatching { windowManager.addView(it, tapOverlayParams) }
        }
    }

    /**
     * Draw (or clear) the tap-target preview for a board read: a marker on each
     * active-row tile and the cash-out / start button, so the aim can be checked
     * on-device before any real tap. Gated on the debug toggle; dispatches nothing.
     */
    private fun updateTapTargets(reading: com.pluck.app.eyes.Reading?) {
        val geo = reading?.geometry
        if (geo == null || paused || !PluckPrefs.showTapTargets(this)) {
            tapOverlay?.clear()
            return
        }
        tapOverlay?.setTargets(geo.activeRowTiles, geo.cashOut ?: geo.start)
    }

    /** Stop the session and open the end-of-session summary (spec §9). */
    private fun finishSession() {
        val dir = recorder?.directory
        val frames = recorder?.frameCount ?: 0
        val kept = finalizeRecording()
        val intent = Intent(this, SummaryActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(SummaryActivity.EXTRA_DIR, if (kept) dir?.absolutePath else null)
            putExtra(SummaryActivity.EXTRA_FRAMES, frames)
            putExtra(SummaryActivity.EXTRA_MODE, modeName)
            putExtra(SummaryActivity.EXTRA_STARTED, startedAtMs)
            putExtra(SummaryActivity.EXTRA_STOPPED, System.currentTimeMillis())
        }
        runCatching { startActivity(intent) }
        stopSelf()
    }

    /**
     * Finalise this session's recording once, applying the owner's autosave
     * settings. With autosave on (the default) the frames already written during
     * the run are kept in app-private storage — the source Replay reads — and the
     * `session.json` is written; if the save location is Downloads, a shareable
     * .zip is also copied there on a background thread. With autosave off the
     * session folder is discarded so nothing persists. Returns whether the
     * recording was kept. Idempotent: the second call (onDestroy) is a no-op.
     */
    private fun finalizeRecording(): Boolean {
        val rec = recorder ?: return recordingKept
        recorder = null
        rec.finish(modeName, startedAtMs, System.currentTimeMillis(), captureWidth, captureHeight)
        val dir = rec.directory
        val hasFrames = rec.frameCount > 0

        if (!PluckPrefs.autosaveRecordings(this)) {
            runCatching { dir.deleteRecursively() }
            recordingKept = false
            return false
        }
        recordingKept = true
        // Off the main thread; the app process stays up (Summary is opening).
        val appContext = applicationContext
        val toDownloads = hasFrames &&
            PluckPrefs.recordingLocation(this) == PluckPrefs.LOCATION_DOWNLOADS
        val retention = PluckPrefs.recordingRetention(this)
        Thread {
            runCatching {
                if (toDownloads) {
                    val zip = RecordingExport.zipTo(appContext, dir)
                    RecordingExport.saveToDownloads(appContext, zip)
                }
                // Prune old sessions once this one is kept (never below the cap).
                RecordingExport.pruneTo(appContext, retention)
            }
        }.start()
        return true
    }

    private fun togglePause() {
        paused = !paused
        binding.pauseButton.setImageResource(
            if (paused) R.drawable.ic_play_24 else R.drawable.ic_pause_24,
        )
        binding.pauseButton.contentDescription =
            getString(if (paused) R.string.overlay_resume else R.string.overlay_pause)
        if (paused) showPaused()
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
        finalizeRecording()
        reader?.close()
        reader = null
        projection?.stop()
        projection = null
        tapOverlay?.let { view -> runCatching { windowManager.removeView(view) } }
        tapOverlay = null
        overlay?.let { view -> runCatching { windowManager.removeView(view) } }
        overlay = null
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

        // Keep showing the last good read until no good read has arrived for this
        // long; bridges the classifier's UNKNOWN gaps during play so it holds.
        private const val HOLD_MS = 8_000L

        // The collapsed bubble's eye blinks with a random pause in this range.
        private const val BLINK_MIN_MS = 1_000L
        private const val BLINK_MAX_MS = 10_000L

        const val EXTRA_RESULT_CODE = "com.pluck.app.extra.RESULT_CODE"
        const val EXTRA_DATA = "com.pluck.app.extra.DATA"
        const val EXTRA_MODE = "com.pluck.app.extra.MODE"
    }
}
