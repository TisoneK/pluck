package com.pluck.vision

import com.pluck.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyOcrTest {

    @Test fun parses_decimal_with_currency() =
        assertEquals(Money.cents(386), MoneyOcr.parse("3.86 KSh"))

    @Test fun parses_thousands_and_decimal() =
        assertEquals(Money.cents(123450), MoneyOcr.parse("KSh 1,234.50"))

    @Test fun parses_tight_currency_suffix() =
        assertEquals(Money.cents(246), MoneyOcr.parse("2.46KSh"))

    @Test fun parses_bare_integer_as_shillings() =
        assertEquals(Money.cents(10000), MoneyOcr.parse("100"))

    @Test fun treats_thousands_group_as_not_decimal() =
        assertEquals(Money.cents(100000), MoneyOcr.parse("1,000"))

    @Test fun returns_null_without_digits() {
        assertNull(MoneyOcr.parse(""))
        assertNull(MoneyOcr.parse("KSh"))
    }

    @Test fun picks_money_from_a_region() {
        val boxes = listOf(
            TextBox("x 1.23", left = 0.04, top = 0.78, right = 0.26, bottom = 0.82),
            TextBox("512.00 KSh", left = 0.40, top = 0.02, right = 0.74, bottom = 0.07),
        )
        assertEquals(Money.cents(51200), MoneyOcr.pick(boxes, 0.3, 0.0, 1.0, 0.12))
    }
}
