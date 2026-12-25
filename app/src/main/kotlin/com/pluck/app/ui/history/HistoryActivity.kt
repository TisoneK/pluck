package com.pluck.app.ui.history

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.pluck.app.databinding.ActivityHistoryBinding

/**
 * Past sessions (spec §9). Scaffold: a real list is backed by
 * [com.pluck.app.logbook.RoomLogbook.recentSessions] once a service locator
 * provides the logbook instance.
 */
class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.content.text = "No sessions yet."
        // TODO: lifecycleScope.launch { render(logbook.recentSessions()) }
    }
}
