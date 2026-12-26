package com.pluck.vision

import com.pluck.core.model.CashOut
import com.pluck.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InvariantsTest {

    private val ladder = listOf(
        CashOut(1, 1.23), CashOut(2, 1.54), CashOut(3, 1.93), CashOut(4, 2.41),
    )

    @Test fun monotonic_ladder_passes() =
        assertTrue(Invariants.ladderMonotonic(listOf(1.23, 1.54, 1.93)))

    @Test fun non_monotonic_ladder_fails() =
        assertFalse(Invariants.ladderMonotonic(listOf(1.23, 1.93, 1.54)))

    @Test fun winnings_matching_stake_times_multiplier_is_consistent() =
        assertTrue(Invariants.winningsConsistent(Money.shillings(2.0), 1.23, Money.cents(246)))

    @Test fun winnings_off_by_more_than_rounding_is_inconsistent() =
        assertFalse(Invariants.winningsConsistent(Money.shillings(2.0), 1.23, Money.cents(260)))

    @Test fun row_inferred_from_winnings_over_stake() {
        assertEquals(1, Invariants.rowFromWinnings(Money.shillings(2.0), Money.cents(246), ladder))
        assertEquals(2, Invariants.rowFromWinnings(Money.shillings(2.0), Money.cents(308), ladder))
    }

    @Test fun no_row_when_ratio_matches_nothing() =
        assertNull(Invariants.rowFromWinnings(Money.shillings(2.0), Money.cents(999), ladder))
}
