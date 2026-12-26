package com.pluck.app.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import com.google.android.material.snackbar.Snackbar
import com.pluck.app.R
import com.pluck.app.databinding.ActivitySettingsBinding
import com.pluck.app.record.RecordingExport
import com.pluck.app.settings.PluckPrefs
import java.util.Locale

/**
 * Settings tab (spec §9): app-level options that persist across runs.
 *
 * Recordings: Watch sessions are autosaved (on by default) so Replay can reuse
 * them; the owner chooses where the copy goes (app storage, or also a .zip in
 * Downloads), how many to keep, and can clear them. Diagnostics keeps the
 * existing "Record entire session" and "Show tap targets" aids. Per-game
 * settings live with their game.
 *
 * Reuses the Settings layout; under the bottom nav the back button is hidden.
 */
class SettingsFragment : Fragment() {

    private var _binding: ActivitySettingsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = ActivitySettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.backButton.visibility = View.GONE
        val ctx = requireContext()

        // Appearance: brand palette (recolors the whole app). Changing it recreates
        // the activity so the new theme takes effect immediately.
        binding.themeGroup.check(
            when (PluckPrefs.themeChoice(ctx)) {
                PluckPrefs.THEME_BERRY -> binding.themeBerry.id
                PluckPrefs.THEME_INDIGO -> binding.themeIndigo.id
                PluckPrefs.THEME_TEAL -> binding.themeTeal.id
                else -> binding.themeGreen.id
            },
        )
        binding.themeGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val choice = when (checkedId) {
                binding.themeGreen.id -> PluckPrefs.THEME_GREEN
                binding.themeBerry.id -> PluckPrefs.THEME_BERRY
                binding.themeIndigo.id -> PluckPrefs.THEME_INDIGO
                else -> PluckPrefs.THEME_TEAL
            }
            if (choice != PluckPrefs.themeChoice(requireContext())) {
                PluckPrefs.setThemeChoice(requireContext(), choice)
                activity?.recreate()
            }
        }

        // Light / dark / follow-system, applied process-wide and live.
        binding.nightGroup.check(
            when (PluckPrefs.nightChoice(ctx)) {
                PluckPrefs.NIGHT_LIGHT -> binding.nightLight.id
                PluckPrefs.NIGHT_DARK -> binding.nightDark.id
                else -> binding.nightSystem.id
            },
        )
        binding.nightGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val choice = when (checkedId) {
                binding.nightLight.id -> PluckPrefs.NIGHT_LIGHT
                binding.nightDark.id -> PluckPrefs.NIGHT_DARK
                else -> PluckPrefs.NIGHT_SYSTEM
            }
            if (choice != PluckPrefs.nightChoice(requireContext())) {
                PluckPrefs.setNightChoice(requireContext(), choice)
                AppCompatDelegate.setDefaultNightMode(PluckPrefs.nightMode(requireContext()))
            }
        }

        // Autosave recordings (default on).
        binding.autosaveSwitch.isChecked = PluckPrefs.autosaveRecordings(ctx)
        binding.autosaveSwitch.setOnCheckedChangeListener { _, checked ->
            PluckPrefs.setAutosaveRecordings(requireContext(), checked)
            updateRecordingControls()
        }

        // Save location.
        binding.locationGroup.check(
            if (PluckPrefs.recordingLocation(ctx) == PluckPrefs.LOCATION_DOWNLOADS) {
                binding.locationDownloads.id
            } else {
                binding.locationApp.id
            },
        )
        binding.locationGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val value = if (checkedId == binding.locationDownloads.id) {
                PluckPrefs.LOCATION_DOWNLOADS
            } else {
                PluckPrefs.LOCATION_APP
            }
            PluckPrefs.setRecordingLocation(requireContext(), value)
        }

        // Retention cap.
        binding.retentionGroup.check(
            when (PluckPrefs.recordingRetention(ctx)) {
                PluckPrefs.RETENTION_ALL -> binding.retentionAll.id
                10 -> binding.retention10.id
                else -> binding.retention25.id
            },
        )
        binding.retentionGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val value = when (checkedId) {
                binding.retention10.id -> 10
                binding.retentionAll.id -> PluckPrefs.RETENTION_ALL
                else -> 25
            }
            PluckPrefs.setRecordingRetention(requireContext(), value)
        }

        binding.clearButton.setOnClickListener { confirmClear() }

        // What to record: gameplay only (default) vs the entire session.
        binding.whatRecordGroup.check(
            if (PluckPrefs.recordEntireSession(ctx)) binding.whatEverything.id else binding.whatGameplay.id,
        )
        binding.whatRecordGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            PluckPrefs.setRecordEntireSession(requireContext(), checkedId == binding.whatEverything.id)
        }

        binding.tapTargetsSwitch.isChecked = PluckPrefs.showTapTargets(ctx)
        binding.tapTargetsSwitch.setOnCheckedChangeListener { _, checked ->
            PluckPrefs.setShowTapTargets(requireContext(), checked)
        }

        updateRecordingControls()
    }

    override fun onResume() {
        super.onResume()
        // A session may have recorded (or pruned) while we were away.
        updateRecordingControls()
    }

    /** Refresh the saved-count line and enable/disable controls by autosave state. */
    private fun updateRecordingControls() {
        val ctx = context ?: return
        val (count, bytes) = RecordingExport.storedSummary(ctx)
        binding.recordingsCount.text = if (count == 0) {
            getString(R.string.settings_recordings_count_empty)
        } else {
            getString(R.string.settings_recordings_count, count, formatBytes(bytes))
        }
        binding.clearButton.isEnabled = count > 0

        val autosave = binding.autosaveSwitch.isChecked
        binding.whatRecordGroup.isEnabled = autosave
        binding.whatGameplay.isEnabled = autosave
        binding.whatEverything.isEnabled = autosave
        binding.locationGroup.isEnabled = autosave
        binding.locationApp.isEnabled = autosave
        binding.locationDownloads.isEnabled = autosave
        binding.retentionGroup.isEnabled = autosave
        binding.retention10.isEnabled = autosave
        binding.retention25.isEnabled = autosave
        binding.retentionAll.isEnabled = autosave
    }

    private fun confirmClear() {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.settings_clear_confirm_title)
            .setMessage(R.string.settings_clear_confirm_body)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.settings_clear_confirm_yes) { _, _ ->
                RecordingExport.clearAll(requireContext())
                updateRecordingControls()
                Snackbar.make(binding.root, R.string.settings_cleared, Snackbar.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun formatBytes(bytes: Long): String = when {
        bytes >= 1_000_000_000L -> "%.1f GB".format(Locale.US, bytes / 1_000_000_000.0)
        bytes >= 1_000_000L -> "%.1f MB".format(Locale.US, bytes / 1_000_000.0)
        bytes >= 1_000L -> "%.0f KB".format(Locale.US, bytes / 1_000.0)
        else -> "$bytes B"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
