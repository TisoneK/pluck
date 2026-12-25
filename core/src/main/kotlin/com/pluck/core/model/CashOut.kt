package com.pluck.core.model

/**
 * A point at which a round can be cashed out: the row reached and the payout
 * multiplier there. For Apple of Fortune these are x1.23 (row 1), x1.54
 * (row 2) and x1.93 (row 3) — spec §4.
 *
 * The concrete values come from the game card, never hard-coded in the Brain.
 */
data class CashOut(
    /** 1-based row index, counting from the bottom. */
    val row: Int,
    /** Payout multiplier applied to the stake if cashed out here. */
    val multiplier: Double,
) {
    init {
        require(row >= 1) { "row must be 1-based (>= 1), was $row" }
        require(multiplier > 0.0) { "multiplier must be positive, was $multiplier" }
    }

    /** Payout for a given [stake] if the round is cashed out at this point. */
    fun payout(stake: Money): Money = stake.times(multiplier)
}
