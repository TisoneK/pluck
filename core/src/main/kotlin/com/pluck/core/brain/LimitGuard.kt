package com.pluck.core.brain

import com.pluck.core.model.Money
import com.pluck.core.model.Rules
import com.pluck.core.model.StopReason

/**
 * Decides whether it is safe to start another round (spec §5: "Stop before any
 * round that could take losses past a limit."). Returns the [StopReason] that
 * blocks a start, or null if the round is allowed.
 *
 * The loss checks are *worst-case*: they assume the next round loses the whole
 * stake, and stop now if that would breach a limit — Pluck never starts a round
 * it could not afford to lose.
 */
object LimitGuard {

    fun checkBeforeStart(rules: Rules, session: SessionView): StopReason? {
        // Happy stop: target hit.
        if (session.sessionProfit >= rules.sessionProfitTarget) {
            return StopReason.PROFIT_TARGET_REACHED
        }
        // Round cap.
        if (session.roundsPlayed >= rules.maxRoundsPerSession) {
            return StopReason.MAX_ROUNDS_REACHED
        }
        // Worst case for the next round is losing the stake.
        val worstSessionLoss = -(session.sessionProfit - rules.stake)
        if (worstSessionLoss >= rules.sessionLossLimit) {
            return StopReason.SESSION_LOSS_LIMIT
        }
        val worstDailyLoss = -(session.dailyProfit - rules.stake)
        if (worstDailyLoss >= rules.dailyLossLimit) {
            return StopReason.DAILY_LOSS_LIMIT
        }
        return null
    }

    /** Convenience: the loss (as a positive [Money]) implied by a profit value. */
    fun lossOf(profit: Money): Money = if (profit.isNegative) -profit else Money.ZERO
}
