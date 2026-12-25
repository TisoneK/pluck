package com.pluck.core.model

import kotlin.math.roundToLong

/**
 * An exact money amount, stored in minor units (cents of a shilling) to avoid
 * floating-point drift. Pluck deals in small KSh amounts (a KSh 2 stake, a
 * KSh 10 loss limit — spec §5), so exactness matters.
 *
 * A [Money] may be negative; session profit/loss is expressed as a [Money].
 */
@JvmInline
value class Money(val cents: Long) : Comparable<Money> {

    val shillings: Double get() = cents / 100.0

    operator fun plus(other: Money) = Money(cents + other.cents)
    operator fun minus(other: Money) = Money(cents - other.cents)
    operator fun unaryMinus() = Money(-cents)

    /** Multiply by a game multiplier (e.g. x1.23), rounding to the nearest cent. */
    fun times(multiplier: Double): Money = Money((cents * multiplier).roundToLong())

    val isNegative: Boolean get() = cents < 0
    val isZero: Boolean get() = cents == 0L

    override fun compareTo(other: Money): Int = cents.compareTo(other.cents)

    override fun toString(): String = "KSh %.2f".format(shillings)

    companion object {
        val ZERO = Money(0)

        /** `Money.shillings(2.0)` → KSh 2.00. */
        fun shillings(amount: Double): Money = Money((amount * 100).roundToLong())

        /** `Money.cents(246)` → KSh 2.46. */
        fun cents(amount: Long): Money = Money(amount)
    }
}
