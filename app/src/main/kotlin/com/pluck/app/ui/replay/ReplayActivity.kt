package com.pluck.app.ui.replay

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.pluck.app.R
import com.pluck.app.card.CardRegistry
import com.pluck.app.databinding.ActivityReplayBinding
import com.pluck.app.engine.EngineListener
import com.pluck.app.engine.EngineOutcome
import com.pluck.app.engine.PluckEngine
import com.pluck.app.eyes.Reading
import com.pluck.app.eyes.RecognizingEyes
import com.pluck.app.eyes.ReplayScreenReader
import com.pluck.app.hands.NoOpHands
import com.pluck.app.logbook.InMemoryLogbook
import com.pluck.app.settings.PluckPrefs
import com.pluck.app.ui.ThemedActivity
import com.pluck.core.model.Decision
import com.pluck.core.model.GameState
import com.pluck.core.model.Mode
import com.pluck.core.model.ScreenKind
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Replay (spec §6): run the Brain over a saved Watch recording — no screen
 * capture, no taps, no money. It steps through the recording's frames at a
 * watchable pace, showing each frame, what the Eyes read, and what the Brain
 * would do. Reuses the real [PluckEngine] so the decisions match a live run;
 * [Mode.REPLAY] guarantees the Hands never act.
 */
class ReplayActivity : ThemedActivity() {

    private lateinit var binding: ActivityReplayBinding

    @Volatile
    private var paused = false
    private var shown: Bitmap? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReplayBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.backButton.setOnClickListener { finish() }

        val dir = intent.getStringExtra(EXTRA_DIR)?.let(::File)
        val frames = dir
            ?.listFiles { f -> f.isFile && f.name.startsWith("frame_") && f.name.endsWith(".jpg") }
            ?.sortedBy { it.name }
            .orEmpty()
        if (frames.isEmpty()) {
            Toast.makeText(this, R.string.replay_empty, Toast.LENGTH_LONG).show()
            finish()
            return
        }

        binding.replaySubtitle.text = subtitleFor(dir)
        binding.counter.text = getString(R.string.replay_counter, 0, frames.size)
        binding.pauseButton.setOnClickListener {
            paused = !paused
            binding.pauseButton.setText(if (paused) R.string.replay_resume else R.string.replay_pause)
        }

        startReplay(frames)
    }

    private fun startReplay(frames: List<File>) {
        val cardBinding = CardRegistry.all().first()

        val reader = ReplayScreenReader(frames) { index, total, file ->
            // Runs on the engine's background dispatcher — decode off the main thread.
            val bmp = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            runOnUiThread {
                binding.counter.text = getString(R.string.replay_counter, index, total)
                if (bmp != null) {
                    binding.frameImage.setImageBitmap(bmp)
                    shown?.recycle()
                    shown = bmp
                }
            }
        }

        val eyes = RecognizingEyes(
            reader = reader,
            recognizer = cardBinding.recognizer,
            onRead = { reading -> runOnUiThread { showRead(reading) } },
            paused = { paused },
            minIntervalMillis = FRAME_INTERVAL_MS,
        )

        val listener = object : EngineListener {
            override fun onDecision(state: GameState, decision: Decision) {
                runOnUiThread { binding.decisionLabel.text = decisionText(decision) }
            }

            override fun onStopped(outcome: EngineOutcome) {
                runOnUiThread { showStopped(outcome) }
            }
        }

        // confirmReads=1 + minConfidence=0 steps one decision per saved frame
        // (recording frames are deduped changes, so there are no repeats to
        // confirm against); Replay never taps, so no effect-confirmation runs.
        val engine = PluckEngine(
            mode = Mode.REPLAY,
            rules = PluckPrefs.rules(this),
            binding = cardBinding,
            eyes = eyes,
            hands = NoOpHands,
            logbook = InMemoryLogbook(),
            listener = listener,
            pollDelayMillis = STEP_DELAY_MS,
            confirmReads = 1,
            minConfidence = 0.0,
            clarifyBudget = Int.MAX_VALUE,
        )

        lifecycleScope.launch(Dispatchers.Default) { runCatching { engine.run() } }
    }

    private fun showRead(reading: Reading?) {
        binding.stateLabel.text = reading?.state?.screen?.let(::screenLabel)
            ?: getString(R.string.replay_reading)
    }

    private fun showStopped(outcome: EngineOutcome) {
        binding.pauseButton.isEnabled = false
        when (outcome) {
            EngineOutcome.Finished ->
                binding.decisionLabel.text = getString(R.string.replay_finished)
            is EngineOutcome.Stopped ->
                binding.decisionLabel.text = getString(R.string.replay_stopped, pretty(outcome.reason.name))
        }
    }

    private fun decisionText(decision: Decision): String = when (decision) {
        Decision.StartRound -> getString(R.string.replay_would_start)
        is Decision.PickTile ->
            getString(R.string.replay_would_pick, decision.column?.plus(1) ?: 0)
        Decision.CashOut -> getString(R.string.replay_would_cashout)
        Decision.Wait -> getString(R.string.replay_waiting)
        is Decision.Stop -> getString(R.string.replay_would_stop, pretty(decision.reason.name))
    }

    private fun screenLabel(screen: ScreenKind): String = when (screen) {
        ScreenKind.READY -> getString(R.string.replay_state_ready)
        ScreenKind.PICKING -> getString(R.string.replay_state_picking)
        ScreenKind.REVEALED_WIN -> getString(R.string.replay_state_win)
        ScreenKind.REVEALED_LOSS -> getString(R.string.replay_state_loss)
        ScreenKind.INTERRUPTED -> getString(R.string.replay_state_interrupted)
        ScreenKind.UNKNOWN -> getString(R.string.replay_state_unknown)
    }

    private fun pretty(name: String): String =
        name.lowercase(Locale.getDefault()).replace('_', ' ')

    private fun subtitleFor(dir: File?): String {
        val ms = dir?.name?.removePrefix("session_")?.toLongOrNull()
        val whenText = if (ms != null) {
            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(ms))
        } else {
            dir?.name.orEmpty()
        }
        return getString(R.string.replay_recorded, whenText)
    }

    override fun onDestroy() {
        super.onDestroy()
        shown?.recycle()
        shown = null
    }

    companion object {
        const val EXTRA_DIR = "com.pluck.app.extra.REPLAY_DIR"

        /** Minimum spacing between served frames — the watchable playback pace. */
        private const val FRAME_INTERVAL_MS = 550L
        private const val STEP_DELAY_MS = 250L
    }
}
