package com.pockbloom.app.domain.money

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyTest {

    @Test fun `addition and subtraction are exact`() {
        // 0.1 + 0.2 is the classic floating point failure; with minor units it is exact.
        assertEquals(Money(30), Money(10) + Money(20))
        assertEquals(Money(-50), Money(100) - Money(150))
    }

    @Test fun `summing many maximum amounts does not overflow`() {
        val total = List(100_000) { Money.MAX_SINGLE_AMOUNT }.sum()
        assertEquals(10_000_000_000_000L, total.minor)
    }

    @Test(expected = ArithmeticException::class)
    fun `overflow throws instead of wrapping`() {
        Money(Long.MAX_VALUE) + Money(1)
    }

    @Test fun `ofMajor converts to minor units`() = assertEquals(Money(50_000), Money.ofMajor(500))

    @Test fun `comparison and helpers`() {
        assertTrue(Money(5) < Money(6))
        assertEquals(Money(5), minOf(Money(5), Money(6)))
        assertEquals(Money(6), maxOf(Money(5), Money(6)))
        assertTrue(Money(-1).isNegative)
        assertTrue(Money.ZERO.isZero)
    }
}
