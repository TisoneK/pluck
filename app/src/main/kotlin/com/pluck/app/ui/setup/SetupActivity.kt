package com.pluck.app.ui.setup

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import com.pluck.app.PluckApplication
import com.pluck.app.R
import com.pluck.app.card.CardRegistry
import com.pluck.app.databinding.ActivitySetupBinding
import com.pluck.app.record.zipDirectory
import com.pluck.app.ui.overlay.FloatingControlService
import com.pluck.core.model.Mode
import com.pluck.core.model.Rules
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Setup screen (spec §9): pick a card, a mode and the rules, then start. The
 * rules are locked for the session once started (spec §5).
 *
 * Start now requests the one-time screen-capture consent and launches
 * [FloatingControlService], which runs the first Eyes increment (live capture).
 * Choosing the card/rules and wiring the Brain/Hands is the next step.
 */
class SetupActivity : AppCompatActivity() {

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

        val card = CardRegistry.all().first().card
        val r = Rules.APPLE_OF_FORTUNE_DEFAULTS

        binding.cardName.text = card.name
        binding.cardStatus.text = card.status.name.lowercase()
            .replaceFirstChar { it.uppercase() }
        binding.cardSpecs.text =
            "${card.tilesPerRow} tiles × ${card.rows} rows · min ${card.minStake}"
        binding.cashOutValue.text = card.cashOuts.joinToString(
            prefix = "Cash-outs  ",
            separator = " · ",
        ) { "×%.2f".format(it.multiplier) }

        binding.valueStake.text = r.stake.toString()
        val cashOutMultiplier = card.multiplierForRow(r.cashOutRow)
        binding.valueCashOut.text = if (cashOutMultiplier != null) {
            "Row ${r.cashOutRow} (×%.2f)".format(cashOutMultiplier)
        } else {
            "Row ${r.cashOutRow}"
        }
        binding.valueSessionLoss.text = r.sessionLossLimit.toString()
        binding.valueProfit.text = r.sessionProfitTarget.toString()
        binding.valueMaxRounds.text = r.maxRoundsPerSession.toString()
        binding.valueDailyLoss.text = r.dailyLossLimit.toString()

        // Watch-only is the safe default (no taps) until Live is wired up.
        binding.modeGroup.check(binding.modeWatch.id)

        binding.startButton.setOnClickListener { onStartClicked() }
        binding.exportButton.setOnClickListener { onExportClicked() }

        showLastCrashIfAny()
    }

    /**
     * Zip the most recent session recording and hand it to the Android share
     * sheet, so the frames can leave app-private storage (Drive, email, chat).
     */
    private fun onExportClicked() {
        val latest = getExternalFilesDir("recordings")
            ?.listFiles { f -> f.isDirectory && f.name.startsWith("session_") }
            ?.maxByOrNull { it.name }
        if (latest == null) {
            Snackbar.make(binding.root, R.string.export_none, Snackbar.LENGTH_SHORT).show()
            return
        }
        Snackbar.make(binding.root, R.string.export_preparing, Snackbar.LENGTH_SHORT).show()
        lifecycleScope.launch {
            val zip = withContext(Dispatchers.IO) {
                runCatching {
                    val shares = File(cacheDir, "shares").apply { mkdirs() }
                    val out = File(shares, "${latest.name}.zip")
                    zipDirectory(latest, out)
                    out
                }.getOrNull()
            }
            if (zip == null) {
                Snackbar.make(binding.root, R.string.export_failed, Snackbar.LENGTH_SHORT).show()
                return@launch
            }
            val uri = FileProvider.getUriForFile(
                this@SetupActivity,
                "$packageName.fileprovider",
                zip,
            )
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(send, getString(R.string.export_share_title)))
        }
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

    private fun onStartClicked() {
        val mode = selectedMode()
        if (mode == Mode.REPLAY) {
            Snackbar.make(binding.root, R.string.setup_replay_todo, Snackbar.LENGTH_LONG).show()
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
