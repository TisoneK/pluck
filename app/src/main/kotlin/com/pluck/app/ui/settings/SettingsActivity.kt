package com.pluck.app.ui.settings

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.pluck.app.databinding.ActivitySettingsBinding
import com.pluck.app.settings.PluckPrefs

/**
 * Settings screen (spec §9): session-level options that persist across runs.
 *
 * Today it holds one diagnostics option — "Record entire session" — an explicit
 * owner opt-in that makes the watch-only recorder save the whole run (result and
 * transition screens included) instead of only recognised gameplay. The default
 * stays privacy-preserving; this is for capturing an unbroken session to tune
 * recognition. Future options (hold duration, theme hints) land here too.
 */
class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.backButton.setOnClickListener { finish() }

        binding.recordAllSwitch.isChecked = PluckPrefs.recordEntireSession(this)
        binding.recordAllSwitch.setOnCheckedChangeListener { _, checked ->
            PluckPrefs.setRecordEntireSession(this, checked)
        }
    }
}
