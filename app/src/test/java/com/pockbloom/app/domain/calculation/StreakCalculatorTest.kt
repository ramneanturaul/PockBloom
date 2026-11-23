package com.pockbloom.app.domain.calculation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** FINANCIAL_RULES R10.3, R10.4, R10.7. */
class StreakCalculatorTest {

    private val today = LocalDate.of(2026, 11, 12)
    private fun d(day: Int, month: Int = 11, year: Int = 2026) = LocalDate.of(year, month, day)

    @Test fun `no activity means no streak and no history`() {
        val s = StreakCalculator.summarize(today, emptyList())
        assertEquals(0, s.current)
        assertEquals(0, s.longest)
        assertFalse(s.hasHistory)
        assertFalse(s.isBroken)
    }

    @Test fun `R10_3 consecutive days ending today`() {
        assertEquals(3, StreakCalculator.current(today, setOf(d(10), d(11), d(12))))
    }

    @Test fun `R10_3 today not qualified yet keeps yesterday's streak alive`() {
        val s = StreakCalculator.summarize(today, listOf(d(9), d(10), d(11)))
        assertEquals(3, s.current)
        assertFalse(s.isTodayQualified)
        assertFalse(s.isBroken)
    }

    @Test fun `R10_3 a one-day gap breaks the streak`() {
        val s = StreakCalculator.summarize(today, listOf(d(8), d(9), d(10)))
        assertEquals(0, s.current)
        assertTrue(s.isBroken)
        assertEquals(3, s.longest) // R10.7: the longest streak remains
    }

    @Test fun `R10_3 a gap inside the history only counts the latest run`() {
        assertEquals(2, StreakCalculator.current(today, setOf(d(5), d(6), d(7), d(8), d(11), d(12))))
    }

    @Test fun `streak runs across month and year boundaries`() {
        val days = setOf(d(30, 12, 2025), d(31, 12, 2025), d(1, 1, 2026), d(2, 1, 2026))
        assertEquals(4, StreakCalculator.current(d(2, 1, 2026), days))
        assertEquals(StreakRun(d(30, 12, 2025), d(2, 1, 2026)), StreakCalculator.runEndingOn(d(2, 1, 2026), days))
        val leap = setOf(d(28, 2, 2028), d(29, 2, 2028), d(1, 3, 2028))
        assertEquals(3, StreakCalculator.current(d(1, 3, 2028), leap))
    }

    @Test fun `R10_4 longest streak is the longest run, in any order`() {
        val days = listOf(d(20, 10), d(1), d(2), d(3), d(4), d(21, 10), d(11), d(12))
        assertEquals(4, StreakCalculator.longest(days))
        assertEquals(1, StreakCalculator.longest(listOf(d(1))))
        assertEquals(0, StreakCalculator.longest(emptyList()))
    }

    @Test fun `runEndingOn is null when the day doesn't qualify`() {
        assertNull(StreakCalculator.runEndingOn(today, setOf(d(11))))
        assertEquals(1, StreakCalculator.runEndingOn(today, setOf(today))!!.length)
    }
}
