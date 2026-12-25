package com.pluck.core.brain

import com.pluck.core.card.CardVerification
import com.pluck.core.card.GameCard
import com.pluck.core.model.Decision
import com.pluck.core.model.GameState
import com.pluck.core.model.Rules
import com.pluck.core.model.ScreenKind
import com.pluck.core.model.StopReason
import com.pluck.core.model.TileStrategy
import kotlin.random.Random

/**
 * The Brain (spec §2): given what the Eyes read, the rules, the session totals
 * and the game card, it decides the single next action. It is a pure function
 * of its inputs — no I/O, no Android — so the same decision can be replayed and
 * unit-tested with no device and no money (spec §12).
 *
 * The Brain is game-agnostic: anything game-specific comes from the [GameCard].
 * Adding a game must not change this class (spec §2).
 */
class Brain(private val random: Random = Random.Default) {

    fun decide(
        state: GameState,
        session: SessionView,
        rules: Rules,
        card: GameCard,
        signals: EnvironmentSignals = EnvironmentSignals(),
    ): Decision {
        // 1. Hard stops that override everything (spec §8).
        if (signals.stopRequested) return Decision.Stop(StopReason.STOP_PRESSED)
        if (signals.batteryLow) return Decision.Stop(StopReason.BATTERY_LOW)

        // 2. Screens we must stop on, never guess past (spec §8).
        when (state.screen) {
            ScreenKind.UNKNOWN -> return Decision.Stop(StopReason.UNKNOWN_SCREEN)
            ScreenKind.INTERRUPTED -> return Decision.Stop(StopReason.INTERRUPTED)
            else -> Unit
        }

        // 3. The screen must match the card (spec §4).
        if (card.verify(state) is CardVerification.Mismatch) {
            return Decision.Stop(StopReason.CARD_MISMATCH)
        }

        // 4. Act on a recognised, matching screen.
        return when (state.screen) {
            ScreenKind.READY -> {
                val blocked = LimitGuard.checkBeforeStart(rules, session)
                if (blocked != null) Decision.Stop(blocked) else Decision.StartRound
            }

            ScreenKind.PICKING -> decidePick(state, rules, card)

            // The round has resolved; the engine records the result and the
            // screen returns to READY. Nothing for the Brain to do but wait.
            ScreenKind.REVEALED_WIN, ScreenKind.REVEALED_LOSS -> Decision.Wait

            // Already handled in step 2; listed for exhaustiveness.
            ScreenKind.UNKNOWN -> Decision.Stop(StopReason.UNKNOWN_SCREEN)
            ScreenKind.INTERRUPTED -> Decision.Stop(StopReason.INTERRUPTED)
        }
    }

    private fun decidePick(state: GameState, rules: Rules, card: GameCard): Decision {
        // Reached the cash-out row? Take the money rather than climb further.
        if (state.rowsClimbed >= rules.cashOutRow) return Decision.CashOut

        return when (val strategy = rules.tileStrategy) {
            is TileStrategy.FixedColumn -> {
                // A fixed column outside the card's layout is a setup error the
                // Brain refuses to act on, rather than tap somewhere arbitrary.
                if (strategy.column >= card.tilesPerRow) {
                    Decision.Stop(StopReason.CARD_MISMATCH)
                } else {
                    Decision.PickTile(strategy.column)
                }
            }

            TileStrategy.Random -> Decision.PickTile(random.nextInt(card.tilesPerRow))
        }
    }
}
