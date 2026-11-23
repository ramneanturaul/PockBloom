package com.pockbloom.app.domain.calculation

import com.pockbloom.app.domain.model.AllocationKind.ALLOCATE
import com.pockbloom.app.domain.model.AllocationKind.WITHDRAW
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.testing.allocation
import com.pockbloom.app.testing.weeklyTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** FINANCIAL_RULES R3.4 and R8. */
class WeeklySavingsCalculatorTest {

    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)
    private val mon = d(2026, 11, 9) // Monday of the week that contains Thu 12 Nov 2026

    // --- R3.4 weeks ---

    @Test fun `R3_4 a week runs Monday to Sunday`() {
        assertEquals(mon, Weeks.startOf(d(2026, 11, 9)))
        assertEquals(mon, Weeks.startOf(d(2026, 11, 12)))
        assertEquals(mon, Weeks.startOf(d(2026, 11, 15))) // Sunday still belongs to the same week
        assertEquals(d(2026, 11, 16), Weeks.startOf(d(2026, 11, 16)))
        assertEquals(d(2026, 11, 15), Weeks.endOf(d(2026, 11, 12)))
    }

    @Test fun `R3_4 a week spanning two months belongs to its Monday`() {
        assertEquals(d(2026, 11, 30), Weeks.startOf(d(2026, 12, 6)))
        assertEquals(d(2026, 12, 6), Weeks.endOf(d(2026, 11, 30)))
    }

    @Test fun `R3_4 a week spanning Dec to Jan belongs to its Monday`() {
        assertEquals(d(2026, 12, 28), Weeks.startOf(d(2027, 1, 3)))
        assertEquals(d(2027, 1, 3), Weeks.endOf(d(2026, 12, 31)))
        // FINANCIAL_RULES example: Mon 29 Dec 2025 – Sun 4 Jan 2026
        assertEquals(d(2025, 12, 29), Weeks.startOf(d(2026, 1, 4)))
    }

    @Test fun `R3_4 the week of a leap day`() {
        assertEquals(d(2028, 2, 28), Weeks.startOf(d(2028, 2, 29)))
        assertEquals(d(2028, 3, 5), Weeks.endOf(d(2028, 2, 29)))
    }

    // --- R8.1 target and carry-forward ---

    @Test fun `R8_1 no target when none was ever set`() {
        val week = WeeklySavingsCalculator.summarize(mon, emptyList(), emptyList(), "RON")
        assertNull(week.target)
        assertFalse(week.hasTarget)
        assertEquals(0, week.progressPercent)
        assertFalse(week.isReached)
    }

    @Test fun `R8_1 a target carries forward to later weeks, across months and years`() {
        val targets = listOf(weeklyTarget(d(2026, 11, 2), 5_000))
        assertEquals(Money(5_000), WeeklyTargetResolver.targetFor(mon, targets, "RON"))
        assertEquals(Money(5_000), WeeklyTargetResolver.targetFor(d(2026, 11, 30), targets, "RON"))
        assertEquals(Money(5_000), WeeklyTargetResolver.targetFor(d(2026, 12, 28), targets, "RON"))
        assertEquals(Money(5_000), WeeklyTargetResolver.targetFor(d(2027, 1, 4), targets, "RON"))
    }

    @Test fun `R8_1 editing changes this week onward, past weeks keep theirs`() {
        val targets = listOf(weeklyTarget(d(2026, 11, 2), 5_000), weeklyTarget(mon, 7_000))
        assertEquals(Money(5_000), WeeklyTargetResolver.targetFor(d(2026, 11, 2), targets, "RON"))
        assertEquals(Money(7_000), WeeklyTargetResolver.targetFor(mon, targets, "RON"))
        assertEquals(Money(7_000), WeeklyTargetResolver.targetFor(d(2026, 11, 16), targets, "RON"))
        assertNull(WeeklyTargetResolver.targetFor(d(2026, 10, 26), targets, "RON"))
    }

    @Test fun `R8_1 a target of 0 means no target, and it carries forward too`() {
        val targets = listOf(weeklyTarget(d(2026, 11, 2), 5_000), weeklyTarget(mon, 0))
        assertNull(WeeklyTargetResolver.targetFor(mon, targets, "RON"))
        assertNull(WeeklyTargetResolver.targetFor(d(2026, 11, 23), targets, "RON"))
        assertEquals(Money(5_000), WeeklyTargetResolver.targetFor(d(2026, 11, 2), targets, "RON"))
    }

    @Test fun `R11 targets in another currency are ignored`() {
        val targets = listOf(weeklyTarget(mon, 5_000, currency = "EUR"))
        assertNull(WeeklyTargetResolver.targetFor(mon, targets, "RON"))
    }

    // --- R8.2 actual ---

    @Test fun `R8_2 actual is allocations minus withdrawals dated Monday to Sunday`() {
        val allocations = listOf(
            allocation("a", ALLOCATE, 3_000, mon),
            allocation("b", ALLOCATE, 2_000, d(2026, 11, 15)), // Sunday, included
            allocation("c", WITHDRAW, 500, d(2026, 11, 12)),
            allocation("x", ALLOCATE, 9_999, d(2026, 11, 8)), // previous Sunday, excluded
            allocation("y", ALLOCATE, 9_999, d(2026, 11, 16)), // next Monday, excluded
            allocation("z", ALLOCATE, 9_999, d(2026, 11, 12), currency = "EUR"), // other currency, excluded
        )
        val week = WeeklySavingsCalculator.summarize(d(2026, 11, 12), emptyList(), allocations, "RON")
        assertEquals(mon, week.weekStart)
        assertEquals(d(2026, 11, 15), week.weekEnd)
        assertEquals(Money(4_500), week.actual)
    }

    @Test fun `R8_2 a week spanning Dec to Jan counts both years`() {
        val allocations = listOf(
            allocation("a", ALLOCATE, 1_000, d(2026, 12, 30)),
            allocation("b", ALLOCATE, 2_000, d(2027, 1, 2)),
        )
        val targets = listOf(weeklyTarget(d(2026, 12, 28), 3_000))
        val week = WeeklySavingsCalculator.summarize(d(2027, 1, 3), targets, allocations, "RON")
        assertEquals(d(2026, 12, 28), week.weekStart)
        assertEquals(Money(3_000), week.actual)
        assertTrue(week.isReached)
    }

    // --- R8.3 to R8.5 progress and reached ---

    @Test fun `R8_3 progress rounds down`() {
        val week = WeeklySavingsCalculator.summarize(
            mon, listOf(weeklyTarget(mon, 3_000)), listOf(allocation("a", ALLOCATE, 1_999, mon)), "RON",
        )
        assertEquals(66, week.progressPercent) // 66.63 → 66
        assertFalse(week.isReached)
        assertEquals(Money(1_001), week.remainingToTarget)
    }

    @Test fun `R8_3 progress is capped at 100`() {
        val week = WeeklySavingsCalculator.summarize(
            mon, listOf(weeklyTarget(mon, 1_000)), listOf(allocation("a", ALLOCATE, 5_000, mon)), "RON",
        )
        assertEquals(100, week.progressPercent)
        assertTrue(week.isReached)
        assertEquals(Money.ZERO, week.remainingToTarget)
    }

    @Test fun `R8_4 reached exactly at the target, not one bani below`() {
        val targets = listOf(weeklyTarget(mon, 5_000))
        val exact = WeeklySavingsCalculator.summarize(mon, targets, listOf(allocation("a", ALLOCATE, 5_000, mon)), "RON")
        assertTrue(exact.isReached)
        assertEquals(100, exact.progressPercent)
        val below = WeeklySavingsCalculator.summarize(mon, targets, listOf(allocation("a", ALLOCATE, 4_999, mon)), "RON")
        assertFalse(below.isReached)
        assertEquals(99, below.progressPercent)
    }

    @Test fun `R8_4 savings without a target are never reached`() {
        val week = WeeklySavingsCalculator.summarize(mon, emptyList(), listOf(allocation("a", ALLOCATE, 5_000, mon)), "RON")
        assertEquals(Money(5_000), week.actual)
        assertFalse(week.isReached)
        assertEquals(0, week.progressPercent)
    }

    @Test fun `R8_5 a negative actual shows 0 percent`() {
        val week = WeeklySavingsCalculator.summarize(
            mon,
            listOf(weeklyTarget(mon, 5_000)),
            listOf(allocation("a", ALLOCATE, 1_000, mon), allocation("b", WITHDRAW, 3_000, mon)),
            "RON",
        )
        assertEquals(Money(-2_000), week.actual)
        assertTrue(week.isActualNegative)
        assertEquals(0, week.progressPercent)
        assertFalse(week.isReached)
        assertEquals(Money(5_000), week.remainingToTarget)
    }
}
