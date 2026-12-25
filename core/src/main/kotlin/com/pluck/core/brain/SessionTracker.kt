package com.pluck.core.brain

import com.pluck.core.model.Money
import com.pluck.core.model.Rules

/**
 * Accumulates the running totals of a session as rounds resolve. Pure logic:
 * the engine feeds it results, the Brain reads [view] back. Daily totals are
 * seeded from persistence so they survive a restart or reboot (spec §5).
 */
class SessionTracker(
    private val rules: Rules,
    startingDailyProfit: Money = Money.ZERO,
) {
    var roundsPlayed: Int = 0
        private set
    var sessionProfit: Money = Money.ZERO
        private set
    var dailyProfit: Money = startingDailyProfit
        private set

    /** Record a win that returned [payout] gross (stake × multiplier). */
    fun recordWin(payout: Money) = apply(payout - rules.stake)

    /** Record a lost round (the stake is gone). */
    fun recordLoss() = apply(-rules.stake)

    private fun apply(net: Money) {
        roundsPlayed++
        sessionProfit += net
        dailyProfit += net
    }

    fun view(): SessionView = SessionView(roundsPlayed, sessionProfit, dailyProfit)
}
