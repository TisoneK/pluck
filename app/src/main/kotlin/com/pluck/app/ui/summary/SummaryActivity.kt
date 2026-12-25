package com.pluck.app.ui.summary

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.pluck.app.R
import com.pluck.app.databinding.ActivitySummaryBinding

/**
 * End-of-session summary (spec §9): why it stopped and the result, signed off
 * with "peace-out" (spec §3).
 */
class SummaryActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySummaryBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySummaryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val reason = intent.getStringExtra(EXTRA_STOP_REASON)
        val result = intent.getStringExtra(EXTRA_RESULT)
        binding.content.text = buildString {
            appendLine(reason?.let { "Stopped: $it" } ?: "Session ended.")
            result?.let { appendLine(it) }
            appendLine()
            append(getString(R.string.sign_off))
        }
    }

    companion object {
        const val EXTRA_STOP_REASON = "stop_reason"
        const val EXTRA_RESULT = "result"
    }
}
