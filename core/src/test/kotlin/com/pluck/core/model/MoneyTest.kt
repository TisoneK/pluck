package com.pluck.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyTest {

    @Test fun shillings_and_cents_agree() {
        assertEquals(Money.cents(200), Money.shillings(2.0))
        assertEquals(200L, Money.shillings(2.0).cents)
    }

    @Test fun multiplier_rounds_to_nearest_cent() {
        // KSh 2.00 × 1.23 = 2.46
        assertEquals(Money.cents(246), Money.shillings(2.0).times(1.23))
        // KSh 2.00 × 1.54 = 3.08
        assertEquals(Money.cents(308), Money.shillings(2.0).times(1.54))
        // KSh 2.00 × 1.93 = 3.86
        assertEquals(Money.cents(386), Money.shillings(2.0).times(1.93))
    }

    @Test fun arithmetic_and_sign() {
        assertEquals(Money.cents(46), Money.cents(246) - Money.shillings(2.0))
        assertTrue((Money.shillings(2.0) - Money.shillings(5.0)).isNegative)
        assertEquals(Money.shillings(3.0), -Money.shillings(-3.0))
    }

    @Test fun formats_as_ksh() {
        assertEquals("KSh 2.46", Money.cents(246).toString())
    }
}
