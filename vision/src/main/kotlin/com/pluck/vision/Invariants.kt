package com.pluck.vision

import com.pluck.core.model.CashOut
import com.pluck.core.model.Money
import kotlin.math.abs

/**
 * Cross-field consistency checks — the auto-correct half of the loop (ADR-1).
 * A reading that fails one of these is self-contradictory, so the loop re-reads
 * (clarify) rather than trusting it, and stops if it keeps failing.
 */
object Invariants {

    /** A couple of cents of rounding slack between read and computed money. */
    private const val MONEY_TOLERANCE_CENTS = 2L
    private const val MULTIPLIER_TOLERANCE = 0.02

    /** The ladder must be strictly increasing from the bottom row up. */
    fun ladderMonotonic(multipliers: List<Double>): Boolean =
        multipliers.size >= 2 && multipliers.zipWithNext().all { (a, b) -> b > a }

    /** Winnings shown should equal stake × the multiplier at the current row. */
    fun winningsConsistent(stake: Money, multiplier: Double, winnings: Money): Boolean =
        abs(stake.times(multiplier).cents - winnings.cents) <= MONEY_TOLERANCE_CENTS

    /**
     * Infer which 1-based row the round is on from winnings/stake, by matching
     * the ratio to a ladder multiplier — an independent read of `rowsClimbed`
     * that the loop can cross-check against the active-row highlight.
     */
    fun rowFromWinnings(stake: Money, winnings: Money, cashOuts: List<CashOut>): Int? {
        if (stake.isZero) return null
        val ratio = winnings.cents.toDouble() / stake.cents
        return cashOuts
            .firstOrNull { abs(it.multiplier - ratio) <= MULTIPLIER_TOLERANCE }
            ?.row
    }
}
