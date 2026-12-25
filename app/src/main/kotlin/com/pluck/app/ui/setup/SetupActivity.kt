package com.pluck.app.ui.setup

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.pluck.app.card.CardRegistry
import com.pluck.app.databinding.ActivitySetupBinding
import com.pluck.core.model.Mode
import com.pluck.core.model.Rules

/**
 * Setup screen (spec §9): pick a card, a mode and the rules, then start. The
 * rules are locked for the session once started (spec §5).
 *
 * Scaffold: shows the available cards and the suggested starting rules. Wiring
 * the pickers and launching [com.pluck.app.ui.overlay.FloatingControlService]
 * is the next step.
 */
class SetupActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySetupBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val cards = CardRegistry.all().joinToString("\n") { "• ${it.card.name} — ${it.card.status}" }
        val modes = Mode.entries.joinToString(", ") { it.name }
        val r = Rules.APPLE_OF_FORTUNE_DEFAULTS
        binding.content.text = buildString {
            appendLine("Cards:")
            appendLine(cards)
            appendLine()
            appendLine("Modes: $modes")
            appendLine()
            appendLine("Default rules (Apple of Fortune):")
            appendLine("  Stake ${r.stake}, cash out at row ${r.cashOutRow}")
            appendLine("  Session loss ${r.sessionLossLimit}, target ${r.sessionProfitTarget}")
            appendLine("  Max rounds ${r.maxRoundsPerSession}, daily loss ${r.dailyLossLimit}")
        }

        binding.startButton.setOnClickListener {
            // TODO: gather the chosen card/mode/rules and start the session
            //  (FloatingControlService). Live mode requires the accessibility
            //  service enabled and the MediaProjection consent (spec §7, §11).
        }
    }
}
