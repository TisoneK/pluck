package com.pluck.core.brain

import com.pluck.core.card.CardStatus
import com.pluck.core.card.CardVerification
import com.pluck.core.model.Decision
import com.pluck.core.model.GameState
import com.pluck.core.model.Money
import com.pluck.core.model.Rules
import com.pluck.core.model.ScreenKind
import com.pluck.core.model.StopReason
import com.pluck.core.model.TileStrategy
import com.pluck.core.testutil.FakeCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BrainTest {

    private val rules = Rules.APPLE_OF_FORTUNE_DEFAULTS
    private val card = FakeCard()
    private val fresh = SessionView(roundsPlayed = 0, sessionProfit = Money.ZERO, dailyProfit = Money.ZERO)

    private fun brain(seed: Long = 42) = Brain(Random(seed))

    @Test fun ready_screen_starts_a_round() {
        val d = brain().decide(GameState(ScreenKind.READY), fresh, rules, card)
        assertEquals(Decision.StartRound, d)
    }

    @Test fun ready_stops_when_a_limit_blocks_the_next_round() {
        val d = brain().decide(
            GameState(ScreenKind.READY),
            fresh.copy(sessionProfit = Money.shillings(-8.0), dailyProfit = Money.shillings(-8.0)),
            rules, card,
        )
        assertEquals(Decision.Stop(StopReason.SESSION_LOSS_LIMIT), d)
    }

    @Test fun picking_below_cashout_row_picks_a_tile_in_range() {
        val seed = 7L
        val d = brain(seed).decide(GameState(ScreenKind.PICKING, rowsClimbed = 0), fresh, rules, card)
        assertTrue(d is Decision.PickTile)
        val col = (d as Decision.PickTile).column!!
        assertTrue("column $col out of 0..${card.tilesPerRow - 1}", col in 0 until card.tilesPerRow)
        // Deterministic for a fixed seed.
        assertEquals(Random(seed).nextInt(card.tilesPerRow), col)
    }

    @Test fun picking_at_cashout_row_cashes_out() {
        // Default cashOutRow = 1; one row climbed means take the money.
        val d = brain().decide(GameState(ScreenKind.PICKING, rowsClimbed = 1), fresh, rules, card)
        assertEquals(Decision.CashOut, d)
    }

    @Test fun fixed_column_is_used_when_in_range() {
        val fixed = rules.copy(tileStrategy = TileStrategy.FixedColumn(2))
        val d = brain().decide(GameState(ScreenKind.PICKING, rowsClimbed = 0), fresh, fixed, card)
        assertEquals(Decision.PickTile(2), d)
    }

    @Test fun fixed_column_out_of_range_is_a_card_mismatch() {
        val fixed = rules.copy(tileStrategy = TileStrategy.FixedColumn(9))
        val d = brain().decide(GameState(ScreenKind.PICKING, rowsClimbed = 0), fresh, fixed, card)
        assertEquals(Decision.Stop(StopReason.CARD_MISMATCH), d)
    }

    @Test fun unknown_screen_stops() {
        assertEquals(
            Decision.Stop(StopReason.UNKNOWN_SCREEN),
            brain().decide(GameState(ScreenKind.UNKNOWN), fresh, rules, card),
        )
    }

    @Test fun interrupted_screen_stops() {
        assertEquals(
            Decision.Stop(StopReason.INTERRUPTED),
            brain().decide(GameState(ScreenKind.INTERRUPTED), fresh, rules, card),
        )
    }

    @Test fun stop_button_overrides_everything() {
        assertEquals(
            Decision.Stop(StopReason.STOP_PRESSED),
            brain().decide(
                GameState(ScreenKind.READY), fresh, rules, card,
                EnvironmentSignals(stopRequested = true),
            ),
        )
    }

    @Test fun low_battery_stops() {
        assertEquals(
            Decision.Stop(StopReason.BATTERY_LOW),
            brain().decide(
                GameState(ScreenKind.READY), fresh, rules, card,
                EnvironmentSignals(batteryLow = true),
            ),
        )
    }

    @Test fun card_mismatch_stops() {
        val mismatchCard = FakeCard(verifyResult = CardVerification.Mismatch("multipliers differ"))
        assertEquals(
            Decision.Stop(StopReason.CARD_MISMATCH),
            brain().decide(GameState(ScreenKind.READY, balance = Money.shillings(50.0)), fresh, rules, mismatchCard),
        )
    }

    @Test fun watch_only_card_still_decides_the_same() {
        // Card status gates whether taps are allowed (engine's job), not what
        // the Brain decides — a WATCH_ONLY card still yields StartRound.
        val watch = FakeCard(status = CardStatus.WATCH_ONLY)
        assertEquals(
            Decision.StartRound,
            brain().decide(GameState(ScreenKind.READY), fresh, rules, watch),
        )
    }
}
