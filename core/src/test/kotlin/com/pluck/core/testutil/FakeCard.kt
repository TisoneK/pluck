package com.pluck.core.testutil

import com.pluck.core.card.CardStatus
import com.pluck.core.card.CardVerification
import com.pluck.core.card.GameCard
import com.pluck.core.model.CashOut
import com.pluck.core.model.GameState
import com.pluck.core.model.Money

/**
 * A minimal in-test game card shaped like Apple of Fortune (spec §4), so the
 * Brain tests never depend on the real `:cards` module. [verifyResult] lets a
 * test force a card mismatch.
 */
class FakeCard(
    override val status: CardStatus = CardStatus.LIVE,
    private val verifyResult: CardVerification = CardVerification.Ok,
) : GameCard {
    override val name = "Fake Apple"
    override val tilesPerRow = 5
    override val rows = 3
    override val minStake = Money.shillings(1.0)
    override val recommendedStake = Money.shillings(2.0)
    override val cashOuts = listOf(
        CashOut(row = 1, multiplier = 1.23),
        CashOut(row = 2, multiplier = 1.54),
        CashOut(row = 3, multiplier = 1.93),
    )

    override fun verify(state: GameState): CardVerification = verifyResult
}
