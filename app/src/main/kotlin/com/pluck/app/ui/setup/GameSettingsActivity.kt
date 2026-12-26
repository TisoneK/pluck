package com.pluck.app.ui.setup

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.pluck.app.R
import com.pluck.app.card.CardRegistry
import com.pluck.app.databinding.ActivityGameSettingsBinding
import com.pluck.app.settings.PluckPrefs
import com.pluck.core.model.Money
import com.pluck.core.model.Rules
import com.pluck.core.model.TileStrategy

/**
 * Editor for the game's [Rules] (spec §5): stake, cash-out row (ladder step),
 * the loss/profit/round limits and the tile strategy. All settings are editable
 * here; Setup opens it with a button and reads the saved values back.
 *
 * Saving validates the numbers (via [Rules]'s own invariants plus the card's
 * row/stake bounds) and only persists a sane set — the engine locks whatever is
 * saved at the start of a run.
 */
class GameSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGameSettingsBinding
    private val card = CardRegistry.all().first().card

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGameSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.backButton.setOnClickListener { finish() }
        binding.cashOutRowLayout.helperText = getString(R.string.game_settings_cash_out_hint, card.rows)

        binding.strategyGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                binding.fixedColumnLayout.visibility =
                    if (checkedId == binding.strategyFixed.id) View.VISIBLE else View.GONE
            }
        }

        fill(PluckPrefs.rules(this))
        binding.saveButton.setOnClickListener { onSave() }
    }

    private fun fill(rules: Rules) {
        binding.inputStake.setText(money(rules.stake))
        binding.inputCashOutRow.setText(rules.cashOutRow.toString())
        binding.inputSessionLoss.setText(money(rules.sessionLossLimit))
        binding.inputProfit.setText(money(rules.sessionProfitTarget))
        binding.inputMaxRounds.setText(rules.maxRoundsPerSession.toString())
        binding.inputDailyLoss.setText(money(rules.dailyLossLimit))

        when (val s = rules.tileStrategy) {
            TileStrategy.Random -> binding.strategyGroup.check(binding.strategyRandom.id)
            is TileStrategy.FixedColumn -> {
                binding.strategyGroup.check(binding.strategyFixed.id)
                binding.inputFixedColumn.setText((s.column + 1).toString()) // 1-based in the UI
            }
        }
    }

    private fun onSave() {
        val stake = money(binding.inputStake) ?: return fieldError(R.string.game_settings_err_stake)
        if (stake < card.minStake) {
            return fieldError(getString(R.string.game_settings_err_min_stake, card.minStake.toString()))
        }
        val cashOutRow = int(binding.inputCashOutRow)
        if (cashOutRow == null || cashOutRow < 1 || cashOutRow > card.rows) {
            return fieldError(getString(R.string.game_settings_err_row, card.rows))
        }
        val sessionLoss = money(binding.inputSessionLoss) ?: return fieldError(R.string.game_settings_err_amount)
        val profit = money(binding.inputProfit) ?: return fieldError(R.string.game_settings_err_amount)
        val maxRounds = int(binding.inputMaxRounds) ?: return fieldError(R.string.game_settings_err_amount)
        val dailyLoss = money(binding.inputDailyLoss) ?: return fieldError(R.string.game_settings_err_amount)

        val strategy = if (binding.strategyGroup.checkedButtonId == binding.strategyFixed.id) {
            val col = int(binding.inputFixedColumn)
            if (col == null || col < 1 || col > card.tilesPerRow) {
                return fieldError(getString(R.string.game_settings_err_column, card.tilesPerRow))
            }
            TileStrategy.FixedColumn(col - 1) // UI is 1-based, model is 0-based
        } else {
            TileStrategy.Random
        }

        val rules = try {
            Rules(
                stake = stake,
                cashOutRow = cashOutRow,
                sessionLossLimit = sessionLoss,
                sessionProfitTarget = profit,
                maxRoundsPerSession = maxRounds,
                dailyLossLimit = dailyLoss,
                tileStrategy = strategy,
            )
        } catch (e: IllegalArgumentException) {
            // Cross-field invariants (e.g. daily limit must be >= session limit).
            return fieldError(e.message ?: getString(R.string.game_settings_err_amount))
        }

        PluckPrefs.setRules(this, rules)
        finish()
    }

    private fun money(field: com.google.android.material.textfield.TextInputEditText): Money? =
        field.text?.toString()?.trim()?.toDoubleOrNull()
            ?.takeIf { it > 0 }
            ?.let { Money.shillings(it) }

    private fun int(field: com.google.android.material.textfield.TextInputEditText): Int? =
        field.text?.toString()?.trim()?.toIntOrNull()

    private fun money(value: Money): String = "%.2f".format(value.shillings)

    private fun fieldError(resId: Int) = fieldError(getString(resId))

    private fun fieldError(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
    }
}
