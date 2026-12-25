package com.pluck.cards.appleoffortune

import com.pluck.core.card.CardVerification
import com.pluck.core.model.CashOut
import com.pluck.core.model.GameState
import com.pluck.core.model.Money
import com.pluck.core.model.ScreenKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppleOfFortuneCardTest {

    private val card = AppleOfFortuneCard()

    @Test fun layout_matches_real_board() {
        assertEquals("Apple of Fortune", card.name)
        assertEquals(5, card.tilesPerRow)
        assertEquals(8, card.rows)
        assertEquals(1.93, card.multiplierForRow(1)!!, 0.0001)
        assertEquals(2.41, card.multiplierForRow(2)!!, 0.0001)
        assertEquals(4.02, card.multiplierForRow(3)!!, 0.0001)
        assertEquals(11.18, card.multiplierForRow(5)!!, 0.0001)
        assertEquals(349.68, card.multiplierForRow(8)!!, 0.0001)
    }

    @Test fun cashout_payout_on_two_shillings() {
        // Row 1 is x1.93 → 2.00 x 1.93 = 3.86.
        assertEquals(Money.cents(386), card.cashOuts[0].payout(Money.shillings(2.0)))
    }

    @Test fun verify_ok_when_nothing_read_yet() {
        assertEquals(CardVerification.Ok, card.verify(GameState(ScreenKind.READY)))
    }

    @Test fun verify_ok_when_screen_matches() {
        val state = GameState(
            screen = ScreenKind.READY,
            readCashOuts = listOf(
                CashOut(1, 1.93), CashOut(2, 2.41), CashOut(3, 4.02),
                CashOut(4, 6.71), CashOut(5, 11.18), CashOut(6, 27.97),
                CashOut(7, 69.93), CashOut(8, 349.68),
            ),
        )
        assertEquals(CardVerification.Ok, card.verify(state))
    }

    @Test fun verify_mismatch_when_a_multiplier_differs() {
        val state = GameState(
            screen = ScreenKind.READY,
            readCashOuts = listOf(
                CashOut(1, 1.90), CashOut(2, 2.41), CashOut(3, 4.02),
                CashOut(4, 6.71), CashOut(5, 11.18), CashOut(6, 27.97),
                CashOut(7, 69.93), CashOut(8, 349.68),
            ),
        )
        assertTrue(card.verify(state) is CardVerification.Mismatch)
    }
}
