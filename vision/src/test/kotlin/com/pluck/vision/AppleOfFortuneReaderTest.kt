package com.pluck.vision

import com.pluck.core.model.CashOut
import com.pluck.core.model.Money
import com.pluck.core.model.ScreenKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppleOfFortuneReaderTest {

    private val fullLadder =
        listOf(1.23, 1.54, 1.93, 2.41, 4.02, 6.71, 11.18, 27.97, 69.93, 349.68)
    private val cardCashOuts = fullLadder.mapIndexed { i, m -> CashOut(i + 1, m) }

    /** Ladder labels in the left column, row 1 (first) lowest on screen. */
    private fun labelColumn(bottomToTop: List<Double>): List<TextBox> =
        bottomToTop.mapIndexed { i, m ->
            val y = 0.80 - i * 0.06
            TextBox("x $m", left = 0.04, top = y - 0.02, right = 0.26, bottom = y + 0.02)
        }

    private fun money(text: String, cx: Double, cy: Double) =
        TextBox(text, left = cx - 0.1, top = cy - 0.02, right = cx + 0.1, bottom = cy + 0.02)

    @Test fun aligned_picking_reads_rows_ladder_and_keeps_confidence() {
        val boxes = labelColumn(fullLadder) +
            money("4 KSh", cx = 0.40, cy = 0.96) +      // stake
            money("4.92 KSh", cx = 0.50, cy = 0.87)     // current winnings
        val parsed = AppleOfFortuneReader.interpret(
            BoardReading(ScreenKind.PICKING, 0.9), boxes, cardCashOuts,
        )
        assertEquals(1, parsed.state.rowsClimbed)               // 4.92 / 4.00 = x1.23 = row 1
        assertEquals(Money.cents(400), parsed.state.stake)
        assertEquals(10, parsed.state.readCashOuts?.size)
        assertEquals(CashOut(1, 1.23), parsed.state.readCashOuts?.first())
        assertEquals(0.9, parsed.confidence, 1e-9)
    }

    @Test fun winnings_are_not_picked_from_the_ladder_column() {
        // A decoy ladder label sits at the winnings height but in the left column.
        val boxes = listOf(
            TextBox("x 9.99", left = 0.04, top = 0.85, right = 0.26, bottom = 0.89),
            money("4 KSh", cx = 0.40, cy = 0.96),
            money("4.92 KSh", cx = 0.55, cy = 0.87),
        )
        val parsed = AppleOfFortuneReader.interpret(
            BoardReading(ScreenKind.PICKING, 0.9), boxes, cardCashOuts,
        )
        // Row comes from 4.92 (row 1), not from the decoy 9.99 in the left column.
        assertEquals(1, parsed.state.rowsClimbed)
    }

    @Test fun row_is_unknown_without_a_read_stake() {
        val boxes = labelColumn(fullLadder) + money("4.92 KSh", cx = 0.50, cy = 0.87)
        val parsed = AppleOfFortuneReader.interpret(
            BoardReading(ScreenKind.PICKING, 0.9), boxes, cardCashOuts,
        )
        assertNull(parsed.state.stake)
        assertEquals(0, parsed.state.rowsClimbed) // never guessed from a default stake
    }

    @Test fun unaligned_ladder_on_a_play_screen_still_reads_the_screen() {
        val boxes = labelColumn(listOf(1.50, 2.00, 3.00)) // not a slice of the card ladder
        val parsed = AppleOfFortuneReader.interpret(
            BoardReading(ScreenKind.PICKING, 0.9), boxes, cardCashOuts,
        )
        // A ladder that does not align to the card must NOT sink the screen read
        // below the confirm gate — the screen is still PICKING at the classifier's
        // confidence, and the misaligned ladder is reported as-read for verify (§4).
        assertEquals(ScreenKind.PICKING, parsed.state.screen)
        assertEquals(0.9, parsed.confidence, 1e-9)
        assertEquals(3, parsed.state.readCashOuts?.size)
        assertEquals(CashOut(1, 1.50), parsed.state.readCashOuts?.first())
    }

    @Test fun unaligned_ladder_on_a_result_screen_keeps_confidence() {
        val boxes = labelColumn(listOf(1.50, 2.00, 3.00))
        val parsed = AppleOfFortuneReader.interpret(
            BoardReading(ScreenKind.REVEALED_WIN, 0.9), boxes, cardCashOuts,
        )
        // Result screens are recorded, not acted on, so a dim/garbled ladder must
        // not block confirming the win.
        assertEquals(0.9, parsed.confidence, 1e-9)
    }

    @Test fun picking_surfaces_the_current_winnings_from_the_bottom_bar() {
        val boxes = labelColumn(fullLadder) +
            money("4 KSh", cx = 0.40, cy = 0.96) +
            money("4.92 KSh", cx = 0.50, cy = 0.87)      // CURRENT WINNINGS bar
        val parsed = AppleOfFortuneReader.interpret(
            BoardReading(ScreenKind.PICKING, 0.9), boxes, cardCashOuts,
        )
        assertEquals(Money.cents(492), parsed.state.winnings)
    }

    @Test fun implausible_winnings_are_dropped() {
        // An OCR run-together ("2158498.20") dwarfs stake × top multiplier, so it
        // must not be surfaced or held as winnings.
        val boxes = listOf(
            money("2 KSh", cx = 0.40, cy = 0.96),         // stake
            money("2158498.20", cx = 0.50, cy = 0.87),    // garbage in the bar
        )
        val parsed = AppleOfFortuneReader.interpret(
            BoardReading(ScreenKind.PICKING, 0.9), boxes, cardCashOuts,
        )
        assertNull(parsed.state.winnings)
    }

    @Test fun win_screen_prefers_the_centred_you_won_amount() {
        // The bottom bar is gone on a result; "You won 3.08 KSh" sits centred.
        val boxes = listOf(money("3.08 KSh", cx = 0.50, cy = 0.52))
        val parsed = AppleOfFortuneReader.interpret(
            BoardReading(ScreenKind.REVEALED_WIN, 0.9), boxes, cardCashOuts,
        )
        assertEquals(Money.cents(308), parsed.state.winnings)
    }

    @Test fun unknown_board_passes_through() {
        val parsed = AppleOfFortuneReader.interpret(
            BoardReading(ScreenKind.UNKNOWN, 0.8), labelColumn(fullLadder), cardCashOuts,
        )
        assertEquals(ScreenKind.UNKNOWN, parsed.state.screen)
        assertEquals(0.8, parsed.confidence, 1e-9)
    }

    @Test fun unknown_screen_reads_the_account_balance_from_the_top_left_pill() {
        val boxes = listOf(money("101.8 KSh", cx = 0.14, cy = 0.08))
        val parsed = AppleOfFortuneReader.interpret(
            BoardReading(ScreenKind.UNKNOWN, 0.8), boxes, cardCashOuts,
        )
        assertEquals(ScreenKind.UNKNOWN, parsed.state.screen)   // still "no game"
        assertEquals(Money.cents(10180), parsed.state.balance)  // but balance read
    }

    @Test fun account_balance_read_is_currency_agnostic() {
        val boxes = listOf(money("12,500 NGN", cx = 0.14, cy = 0.08))
        val parsed = AppleOfFortuneReader.interpret(
            BoardReading(ScreenKind.UNKNOWN, 0.8), boxes, cardCashOuts,
        )
        assertEquals(Money.cents(1_250_000), parsed.state.balance)
    }

    @Test fun unknown_screen_ignores_a_bare_number_as_a_balance() {
        // A notification badge / count with no currency marker must not surface.
        val boxes = listOf(money("3", cx = 0.14, cy = 0.08))
        val parsed = AppleOfFortuneReader.interpret(
            BoardReading(ScreenKind.UNKNOWN, 0.8), boxes, cardCashOuts,
        )
        assertNull(parsed.state.balance)
    }

    @Test fun unknown_screen_ignores_a_timer_like_figure() {
        // "12:45" has a digit next to a non-digit but no currency cue → not money.
        val boxes = listOf(money("12:45", cx = 0.14, cy = 0.08))
        val parsed = AppleOfFortuneReader.interpret(
            BoardReading(ScreenKind.UNKNOWN, 0.8), boxes, cardCashOuts,
        )
        assertNull(parsed.state.balance)
    }

    @Test fun account_balance_reads_a_symbol_prefixed_amount() {
        val boxes = listOf(money("₦12,500", cx = 0.14, cy = 0.08))
        val parsed = AppleOfFortuneReader.interpret(
            BoardReading(ScreenKind.UNKNOWN, 0.8), boxes, cardCashOuts,
        )
        assertEquals(Money.cents(1_250_000), parsed.state.balance)
    }

    @Test fun account_balance_reads_a_three_letter_code_currency() {
        val boxes = listOf(money("1,234 KWD", cx = 0.14, cy = 0.08))
        val parsed = AppleOfFortuneReader.interpret(
            BoardReading(ScreenKind.UNKNOWN, 0.8), boxes, cardCashOuts,
        )
        assertEquals(Money.cents(123_400), parsed.state.balance)
    }

    @Test fun account_balance_falls_back_to_a_money_shaped_number_when_marker_dropped() {
        // OCR dropped the currency text; the decimal shape still reads (tier 2).
        val boxes = listOf(money("101.8", cx = 0.14, cy = 0.08))
        val parsed = AppleOfFortuneReader.interpret(
            BoardReading(ScreenKind.UNKNOWN, 0.8), boxes, cardCashOuts,
        )
        assertEquals(Money.cents(10180), parsed.state.balance)
    }
}
