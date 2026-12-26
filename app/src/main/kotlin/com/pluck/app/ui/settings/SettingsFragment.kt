package com.pluck.app.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.pluck.app.databinding.ActivitySettingsBinding
import com.pluck.app.settings.PluckPrefs

/**
 * Settings tab (spec §9): app-level options that persist across runs. Today it
 * holds one diagnostics option — "Record entire session" — an explicit owner
 * opt-in that makes the watch-only recorder save the whole run (result and
 * transition screens included) instead of only recognised gameplay. The default
 * stays privacy-preserving. Per-game settings, if any, live with their game.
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

        binding.recordAllSwitch.isChecked = PluckPrefs.recordEntireSession(requireContext())
        binding.recordAllSwitch.setOnCheckedChangeListener { _, checked ->
            PluckPrefs.setRecordEntireSession(requireContext(), checked)
        }

        binding.tapTargetsSwitch.isChecked = PluckPrefs.showTapTargets(requireContext())
        binding.tapTargetsSwitch.setOnCheckedChangeListener { _, checked ->
            PluckPrefs.setShowTapTargets(requireContext(), checked)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
