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

    @Test fun layout_matches_spec() {
        assertEquals("Apple of Fortune", card.name)
        assertEquals(5, card.tilesPerRow)
        assertEquals(3, card.rows)
        assertEquals(1.23, card.multiplierForRow(1)!!, 0.0001)
        assertEquals(1.54, card.multiplierForRow(2)!!, 0.0001)
        assertEquals(1.93, card.multiplierForRow(3)!!, 0.0001)
    }

    @Test fun cashout_payout_on_two_shillings() {
        assertEquals(Money.cents(246), card.cashOuts[0].payout(Money.shillings(2.0)))
    }

    @Test fun verify_ok_when_nothing_read_yet() {
        assertEquals(CardVerification.Ok, card.verify(GameState(ScreenKind.READY)))
    }

    @Test fun verify_ok_when_screen_matches() {
        val state = GameState(
            screen = ScreenKind.READY,
            readCashOuts = listOf(
                CashOut(1, 1.23), CashOut(2, 1.54), CashOut(3, 1.93),
            ),
        )
        assertEquals(CardVerification.Ok, card.verify(state))
    }

    @Test fun verify_mismatch_when_a_multiplier_differs() {
        val state = GameState(
            screen = ScreenKind.READY,
            readCashOuts = listOf(
                CashOut(1, 1.20), CashOut(2, 1.54), CashOut(3, 1.93),
            ),
        )
        assertTrue(card.verify(state) is CardVerification.Mismatch)
    }
}
