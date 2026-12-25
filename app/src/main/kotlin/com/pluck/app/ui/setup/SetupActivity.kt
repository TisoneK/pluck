package com.pluck.app.ui.setup

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.pluck.app.R
import com.pluck.app.card.CardRegistry
import com.pluck.app.databinding.ActivitySetupBinding
import com.pluck.core.model.Rules

/**
 * Setup screen (spec §9): pick a card, a mode and the rules, then start. The
 * rules are locked for the session once started (spec §5).
 *
 * Scaffold: shows the first card, the default rules and a mode selector in a
 * Material 3 layout. Wiring the pickers and launching
 * [com.pluck.app.ui.overlay.FloatingControlService] is the next step.
 */
class SetupActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySetupBinding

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

        binding.startButton.setOnClickListener {
            // TODO: gather the chosen card/mode/rules and start the session
            //  (FloatingControlService). Live mode requires the accessibility
            //  service enabled and the MediaProjection consent (spec §7, §11).
            Snackbar.make(binding.root, R.string.setup_start_todo, Snackbar.LENGTH_LONG).show()
        }
    }
}
