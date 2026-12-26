package com.pluck.app.ui.setup

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import com.google.android.material.snackbar.Snackbar
import com.pluck.app.PluckApplication
import com.pluck.app.R
import com.pluck.app.card.CardRegistry
import com.pluck.app.databinding.ActivitySetupBinding
import com.pluck.app.hands.PluckAccessibilityService
import com.pluck.app.record.RecordingExport
import com.pluck.app.record.exportRecording
import com.pluck.app.settings.PluckPrefs
import com.pluck.app.ui.overlay.FloatingControlService
import com.pluck.app.ui.replay.ReplayActivity
import com.pluck.core.model.Mode
import com.pluck.core.model.Rules

/**
 * Setup screen (spec §9): pick a card, a mode and the rules, then start. The
 * rules are locked for the session once started (spec §5).
 *
 * Start now requests the one-time screen-capture consent and launches
 * [FloatingControlService], which runs the first Eyes increment (live capture).
 * Choosing the card/rules and wiring the Brain/Hands is the next step.
 */
class SetupActivity : com.pluck.app.ui.ThemedActivity() {

    private lateinit var binding: ActivitySetupBinding
    private var pendingMode: Mode = Mode.WATCH_ONLY

    private val projectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            startSession(result.resultCode, data)
        } else {
            Snackbar.make(binding.root, R.string.eyes_unavailable, Snackbar.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val cardBinding = CardRegistry.all().first()
        val card = cardBinding.card

        binding.cardLogo.setImageResource(cardBinding.iconRes)
        binding.cardName.text = card.name
        binding.cardStatus.text = card.status.name.lowercase()
            .replaceFirstChar { it.uppercase() }

        renderRules(PluckPrefs.rules(this))

        // Watch-only is the safe default (no taps); Live is opt-in per start.
        binding.modeGroup.check(binding.modeWatch.id)
        updateModeHint()
        binding.modeGroup.addOnButtonCheckedListener { _, _, isChecked ->
            if (isChecked) updateModeHint()
        }

        binding.gameSettingsButton.setOnClickListener {
            settingsLauncher.launch(Intent(this, GameSettingsActivity::class.java))
        }
        binding.startButton.setOnClickListener { onStartClicked() }
        binding.exportButton.setOnClickListener { onExportClicked() }

        showLastCrashIfAny()
    }

    // Reflect edits made in the game-settings editor when it closes.
    private val settingsLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { renderRules(PluckPrefs.rules(this)) }

    /** Show the current rules in the read-only summary card. */
    private fun renderRules(r: Rules) {
        val card = CardRegistry.all().first().card
        binding.valueStake.text = r.stake.toString()
        val cashOutMultiplier = card.multiplierForRow(r.cashOutRow)
        binding.valueCashOut.text = if (cashOutMultiplier != null) {
            "×%.2f".format(cashOutMultiplier)
        } else {
            "Row ${r.cashOutRow}"
        }
    }

    /** Plain-language description of what the selected mode does. */
    private fun updateModeHint() {
        binding.modeHint.setText(
            when (selectedMode()) {
                Mode.LIVE -> R.string.mode_live_hint
                Mode.REPLAY -> R.string.mode_replay_hint
                else -> R.string.mode_watch_hint
            },
        )
    }

    /**
     * Zip the most recent session recording and hand it to the Android share
     * sheet, so the frames can leave app-private storage (Drive, email, chat).
     */
    private fun onExportClicked() {
        val latest = RecordingExport.latestSession(this)
        if (latest == null) {
            Snackbar.make(binding.root, R.string.export_none, Snackbar.LENGTH_SHORT).show()
            return
        }
        exportRecording(latest)
    }

    /** Debug aid: if the last run crashed, show the trace so it can be reported. */
    private fun showLastCrashIfAny() {
        val file = PluckApplication.crashFile(application)
        if (!file.exists()) return
        val text = runCatching { file.readText() }.getOrNull().orEmpty()
        file.delete()
        if (text.isBlank()) return
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Last crash")
            .setMessage(text.take(1500))
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun selectedMode(): Mode = when (binding.modeGroup.checkedButtonId) {
        binding.modeReplay.id -> Mode.REPLAY
        binding.modeLive.id -> Mode.LIVE
        else -> Mode.WATCH_ONLY
    }

    /** Whether Pluck's accessibility service is enabled in system settings. */
    private fun isAccessibilityEnabled(): Boolean {
        val expected = ComponentName(this, PluckAccessibilityService::class.java).flattenToString()
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ).orEmpty()
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    /**
     * Replay runs the Brain over a saved Watch recording — no screen capture,
     * no taps. Uses the most recent recording, or lets the owner pick when more
     * than one is stored; nudges them to Watch first if there are none.
     */
    private fun launchReplay() {
        val sessions = RecordingExport.sessions(this)
        when {
            sessions.isEmpty() ->
                Snackbar.make(binding.root, R.string.replay_none, Snackbar.LENGTH_LONG).show()
            sessions.size == 1 -> openReplay(sessions.first())
            else -> {
                // RecordingExport.sessions() is oldest-first; show newest first.
                val ordered = sessions.reversed()
                val labels = ordered.map(::recordingLabel).toTypedArray()
                AlertDialog.Builder(this)
                    .setTitle(R.string.replay_pick_title)
                    .setItems(labels) { _, which -> openReplay(ordered[which]) }
                    .show()
            }
        }
    }

    private fun openReplay(dir: java.io.File) {
        startActivity(
            Intent(this, ReplayActivity::class.java)
                .putExtra(ReplayActivity.EXTRA_DIR, dir.absolutePath),
        )
    }

    private fun recordingLabel(dir: java.io.File): String {
        val ms = dir.name.removePrefix("session_").toLongOrNull() ?: return dir.name
        return java.text.DateFormat
            .getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT)
            .format(java.util.Date(ms))
    }

    private fun onStartClicked() {
        val mode = selectedMode()
        if (mode == Mode.REPLAY) {
            launchReplay()
            return
        }
        // The floating control draws over other apps and needs this grant first.
        if (!Settings.canDrawOverlays(this)) {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName"),
                ),
            )
            Snackbar.make(binding.root, R.string.setup_overlay_needed, Snackbar.LENGTH_LONG).show()
            return
        }
        // Live taps go through the accessibility service — it must be enabled first,
        // or the engine would stop on the first tap (spec §8).
        if (mode == Mode.LIVE && !isAccessibilityEnabled()) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            Snackbar.make(binding.root, R.string.setup_accessibility_needed, Snackbar.LENGTH_LONG).show()
            return
        }
        pendingMode = mode
        val manager = getSystemService(MediaProjectionManager::class.java)
        projectionLauncher.launch(manager.createScreenCaptureIntent())
    }

    private fun startSession(resultCode: Int, data: Intent) {
        val intent = Intent(this, FloatingControlService::class.java).apply {
            putExtra(FloatingControlService.EXTRA_RESULT_CODE, resultCode)
            putExtra(FloatingControlService.EXTRA_DATA, data)
            putExtra(FloatingControlService.EXTRA_MODE, pendingMode.name)
        }
        ContextCompat.startForegroundService(this, intent)
        Snackbar.make(binding.root, R.string.setup_watching, Snackbar.LENGTH_LONG).show()
    }
}
