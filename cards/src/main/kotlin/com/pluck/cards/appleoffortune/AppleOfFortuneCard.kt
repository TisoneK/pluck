package com.pluck.cards.appleoffortune

import com.pluck.core.card.CardStatus
import com.pluck.core.card.CardVerification
import com.pluck.core.card.GameCard
import com.pluck.core.model.CashOut
import com.pluck.core.model.GameState
import com.pluck.core.model.Money
import kotlin.math.abs

/**
 * Apple of Fortune — Pluck's first game card (spec §4).
 *
 * - 5 tiles per row, 10 rows, climb from the bottom.
 * - Cash-out multipliers (row 1 = bottom → row 10 = top): x1.23, x1.54, x1.93,
 *   x2.41, x4.02, x6.71, x11.18, x27.97, x69.93, x349.68 — as read from the
 *   real LineBet board in a captured session (2026-12-25). The board scrolls,
 *   showing ~8 rows at a time with the active row in view, so recognition must
 *   locate rows by their multiplier label rather than a fixed screen position.
 * - Minimum stake confirmed against the app before going live (spec §4, §11).
 *
 * This is the rule-level definition only. Screen recognition, reference images
 * and tap coordinates are supplied by the Android layer and are **not** here —
 * that is what keeps the card portable to a future browser version (spec §13).
 */
class AppleOfFortuneCard(
    override val status: CardStatus = CardStatus.DRAFT,
    override val recommendedStake: Money = Money.shillings(2.0),
) : GameCard {

    override val name = "Apple of Fortune"
    override val tilesPerRow = 5
    override val rows = 10

    /**
     * The spec notes KSh 2, "confirm the app allows it" (§4). The real minimum
     * is confirmed on-device before live play (§11) and may be updated here.
     */
    override val minStake = Money.shillings(2.0)

    override val cashOuts = listOf(
        CashOut(row = 1, multiplier = 1.23),
        CashOut(row = 2, multiplier = 1.54),
        CashOut(row = 3, multiplier = 1.93),
        CashOut(row = 4, multiplier = 2.41),
        CashOut(row = 5, multiplier = 4.02),
        CashOut(row = 6, multiplier = 6.71),
        CashOut(row = 7, multiplier = 11.18),
        CashOut(row = 8, multiplier = 27.97),
        CashOut(row = 9, multiplier = 69.93),
        CashOut(row = 10, multiplier = 349.68),
    )

    /**
     * Compare what the Eyes read against the card. If the screen reports
     * multipliers that differ from the card, stop — the game may have changed
     * (spec §4).
     */
    override fun verify(state: GameState): CardVerification {
        val read = state.readCashOuts ?: return CardVerification.Ok // nothing read yet
        for (expected in cashOuts) {
            val onScreen = read.firstOrNull { it.row == expected.row }
                ?: return CardVerification.Mismatch("row ${expected.row} multiplier missing on screen")
            if (abs(onScreen.multiplier - expected.multiplier) > MULTIPLIER_TOLERANCE) {
                return CardVerification.Mismatch(
                    "row ${expected.row}: screen x${onScreen.multiplier} vs card x${expected.multiplier}",
                )
            }
        }
        return CardVerification.Ok
    }

    companion object {
        /** Multipliers are shown to 2 dp; anything beyond rounding is a mismatch. */
        private const val MULTIPLIER_TOLERANCE = 0.005
    }
}
