package com.pockbloom.app.domain.money

/**
 * An exact amount of money in integer minor units (bani, cents). See FINANCIAL_RULES R1.
 *
 * Floating point is never used for money. Arithmetic uses [Math.addExact] and
 * [Math.subtractExact], so an overflow throws instead of silently wrapping.
 */
@JvmInline
value class Money(val minor: Long) : Comparable<Money> {

    operator fun plus(other: Money): Money = Money(Math.addExact(minor, other.minor))

    operator fun minus(other: Money): Money = Money(Math.subtractExact(minor, other.minor))

    operator fun unaryMinus(): Money = Money(Math.negateExact(minor))

    override fun compareTo(other: Money): Int = minor.compareTo(other.minor)

    val isNegative: Boolean get() = minor < 0
    val isPositive: Boolean get() = minor > 0
    val isZero: Boolean get() = minor == 0L

    companion object {
        val ZERO = Money(0)

        /** R1.5: largest single amount the user may enter, 1,000,000.00. */
        val MAX_SINGLE_AMOUNT = Money(100_000_000)

        /** Number of minor units per major unit for all V1 currencies (R1.3). */
        const val MINOR_UNITS_PER_MAJOR = 100L
        const val FRACTION_DIGITS = 2

        fun ofMajor(major: Long): Money = Money(Math.multiplyExact(major, MINOR_UNITS_PER_MAJOR))
    }
}

/** Sums money values exactly. */
fun Iterable<Money>.sum(): Money = fold(Money.ZERO) { acc, m -> acc + m }

fun maxOf(a: Money, b: Money): Money = if (a >= b) a else b

fun minOf(a: Money, b: Money): Money = if (a <= b) a else b
