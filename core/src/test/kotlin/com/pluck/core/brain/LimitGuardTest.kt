package com.pluck.core.brain

import com.pluck.core.model.Money
import com.pluck.core.model.Rules
import com.pluck.core.model.StopReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LimitGuardTest {

    // stake 2, sessionLoss 10, profitTarget 4, maxRounds 10, dailyLoss 20.
    private val rules = Rules.APPLE_OF_FORTUNE_DEFAULTS

    private fun view(profit: Double, rounds: Int = 0, daily: Double = profit) =
        SessionView(rounds, Money.shillings(profit), Money.shillings(daily))

    @Test fun fresh_session_may_start() {
        assertNull(LimitGuard.checkBeforeStart(rules, view(0.0)))
    }

    @Test fun profit_target_stops_happily() {
        assertEquals(
            StopReason.PROFIT_TARGET_REACHED,
            LimitGuard.checkBeforeStart(rules, view(4.0)),
        )
    }

    @Test fun round_cap_stops() {
        assertEquals(
            StopReason.MAX_ROUNDS_REACHED,
            LimitGuard.checkBeforeStart(rules, view(0.0, rounds = 10)),
        )
    }

    @Test fun worst_case_session_loss_stops_before_breaching() {
        // At -8, the next round's worst case is -10 = the limit → stop now.
        assertEquals(
            StopReason.SESSION_LOSS_LIMIT,
            LimitGuard.checkBeforeStart(rules, view(-8.0)),
        )
        // At -6, worst case is -8 < limit → still allowed.
        assertNull(LimitGuard.checkBeforeStart(rules, view(-6.0)))
    }

    @Test fun daily_loss_limit_stops_even_when_session_is_fine() {
        // Session worst case -4 (fine), but today is already -18 → worst -20 = limit.
        assertEquals(
            StopReason.DAILY_LOSS_LIMIT,
            LimitGuard.checkBeforeStart(rules, view(profit = -2.0, daily = -18.0)),
        )
    }
}
