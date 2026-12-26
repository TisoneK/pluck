package com.pluck.app.ui.summary

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.pluck.app.R
import com.pluck.app.databinding.ActivitySummaryBinding
import com.pluck.app.record.exportRecording
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * End-of-session summary (spec §9): shown when a session stops. Reports what was
 * recorded and offers Export (share / save) or Quit, so stopping lands here
 * instead of just closing. Signed off with "peace-out" (spec §3).
 */
class SummaryActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySummaryBinding
    private var recordingDir: File? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySummaryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val frames = intent.getIntExtra(EXTRA_FRAMES, 0)
        val started = intent.getLongExtra(EXTRA_STARTED, 0L)
        val stopped = intent.getLongExtra(EXTRA_STOPPED, 0L)
        intent.getStringExtra(EXTRA_DIR)?.let { recordingDir = File(it) }

        val mode = modeLabel(intent.getStringExtra(EXTRA_MODE))
        binding.summarySubtitle.text = getString(R.string.summary_subtitle, mode)
        binding.statFrames.text = frames.toString()
        binding.statDuration.text = duration(started, stopped)
        binding.statMode.text = mode
        binding.signOff.text = getString(R.string.sign_off)

        if (recordingDir == null || frames <= 0) {
            binding.exportButton.isEnabled = false
        }
        binding.exportButton.setOnClickListener {
            val d = recordingDir
            if (d != null) {
                exportRecording(d)
            } else {
                Snackbar.make(binding.root, R.string.export_none, Snackbar.LENGTH_SHORT).show()
            }
        }
        binding.quitButton.setOnClickListener { finishAffinity() }
    }

    private fun modeLabel(raw: String?): String = when (raw) {
        "LIVE" -> getString(R.string.mode_live)
        "REPLAY" -> getString(R.string.mode_replay)
        else -> getString(R.string.mode_watch)
    }

    private fun duration(startMs: Long, stopMs: Long): String {
        val ms = (stopMs - startMs).coerceAtLeast(0)
        val m = TimeUnit.MILLISECONDS.toMinutes(ms)
        val s = TimeUnit.MILLISECONDS.toSeconds(ms) % 60
        return "%d:%02d".format(m, s)
    }

    companion object {
        const val EXTRA_DIR = "dir"
        const val EXTRA_FRAMES = "frames"
        const val EXTRA_MODE = "mode"
        const val EXTRA_STARTED = "started"
        const val EXTRA_STOPPED = "stopped"
    }
}
