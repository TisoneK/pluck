package com.pluck.core.brain

import com.pluck.core.model.Money
import com.pluck.core.model.Rules
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionTrackerTest {

    private val rules = Rules.APPLE_OF_FORTUNE_DEFAULTS // stake KSh 2

    @Test fun loss_subtracts_the_stake() {
        val t = SessionTracker(rules)
        t.recordLoss()
        assertEquals(1, t.roundsPlayed)
        assertEquals(Money.shillings(-2.0), t.sessionProfit)
        assertEquals(Money.shillings(-2.0), t.dailyProfit)
    }

    @Test fun win_adds_net_gain_only() {
        val t = SessionTracker(rules)
        // Cash out at x1.23 → gross 2.46, net +0.46.
        t.recordWin(payout = Money.cents(246))
        assertEquals(1, t.roundsPlayed)
        assertEquals(Money.cents(46), t.sessionProfit)
    }

    @Test fun daily_profit_is_seeded_from_persistence() {
        val t = SessionTracker(rules, startingDailyProfit = Money.shillings(-6.0))
        t.recordLoss() // -2 more
        assertEquals(Money.shillings(-2.0), t.sessionProfit)
        assertEquals(Money.shillings(-8.0), t.dailyProfit)
    }
}
