package com.pockbloom.app.domain.calculation

import com.pockbloom.app.domain.calculation.AffordabilityOutcome.Comfortable
import com.pockbloom.app.domain.calculation.AffordabilityOutcome.MoreThanFree
import com.pockbloom.app.domain.calculation.AffordabilityOutcome.NoBudget
import com.pockbloom.app.domain.calculation.AffordabilityOutcome.OverPlan
import com.pockbloom.app.domain.calculation.AffordabilityOutcome.Tight
import com.pockbloom.app.domain.money.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** FINANCIAL_RULES R12, including every boundary from TEST_PLAN §2. Amounts in bani. */
class AffordabilityCalculatorTest {

    /** Budget B, remaining R and free balance F; S = max(0, min(R, F)) as in R6.6. */
    private fun month(budget: Long?, remaining: Long?, free: Long) = MonthSummary(
        month = YearMonth.of(2026, 11),
        budget = budget?.let(::Money),
        incomeThisMonth = Money.ZERO,
        expensesThisMonth = Money.ZERO,
        remaining = remaining?.let(::Money),
        trackedBalance = Money(free),
        freeBalance = Money(free),
        availableToSpend = remaining?.let { Money(maxOf(0, minOf(it, free))) },
        dailyGuide = null,
        daysLeftIncludingToday = 19,
        budgetUsedPercent = null,
    )

    private fun week(target: Long?, actual: Long) = WeekSummary(
        weekStart = LocalDate.of(2026, 11, 9),
        weekEnd = LocalDate.of(2026, 11, 15),
        target = target?.let(::Money),
        actual = Money(actual),
        progressPercent = 0,
        isReached = target != null && actual >= target,
    )

    private fun eval(price: Long, m: MonthSummary, w: WeekSummary? = null) = AffordabilityCalculator.evaluate(Money(price), m, w)

    // B = 500.00, R = 350.00, F = 250.00 → S = 250.00 (worked example). B / 10 = 50.00.
    private val example = month(budget = 50_000, remaining = 35_000, free = 25_000)

    @Test fun `fits comfortably when R minus p stays at least B over 10`() {
        assertEquals(Comfortable(Money(25_000)), eval(10_000, example).outcome)
    }

    @Test fun `boundary R minus p equal to B over 10 is still comfortable`() {
        // R = 350, B/10 = 50 → p = 300 leaves exactly 50. Needs F ≥ 300.
        val m = month(budget = 50_000, remaining = 35_000, free = 40_000)
        assertEquals(Comfortable(Money(5_000)), eval(30_000, m).outcome)
        assertEquals(Tight(Money(4_999)), eval(30_001, m).outcome)
    }

    @Test fun `boundary p equal to S fits`() {
        // S = min(R, F) = 250 (F). R − p = 100 ≥ 50.
        assertEquals(Comfortable(Money(10_000)), eval(25_000, example).outcome)
        // S = R = 100 < F: p = S leaves 0 → tight.
        val m = month(budget = 50_000, remaining = 10_000, free = 30_000)
        assertEquals(Tight(Money.ZERO), eval(10_000, m).outcome)
    }

    @Test fun `over the monthly plan when p is above R but within F`() {
        val m = month(budget = 50_000, remaining = 10_000, free = 30_000)
        assertEquals(OverPlan(Money(1)), eval(10_001, m).outcome)
        assertEquals(OverPlan(Money(20_000)), eval(30_000, m).outcome) // boundary p = F
    }

    @Test fun `already over budget adds the price to what is over`() {
        val m = month(budget = 50_000, remaining = -2_000, free = 30_000)
        assertEquals(OverPlan(Money(12_000)), eval(10_000, m).outcome)
    }

    @Test fun `more than the free balance comes first, even when also over the plan`() {
        assertEquals(MoreThanFree(Money(1)), eval(25_001, example).outcome)
        val overBoth = month(budget = 50_000, remaining = 1_000, free = 2_000)
        assertEquals(MoreThanFree(Money(8_000)), eval(10_000, overBoth).outcome)
    }

    @Test fun `negative free balance needs the whole gap`() {
        val m = month(budget = 50_000, remaining = 50_000, free = -1_000)
        assertEquals(MoreThanFree(Money(6_000)), eval(5_000, m).outcome)
        assertEquals(Money(-6_000), eval(5_000, m).freeAfter)
    }

    @Test fun `D11 without a budget only the free balance is compared`() {
        val m = month(budget = null, remaining = null, free = 10_000)
        assertEquals(NoBudget, eval(10_000, m).outcome)
        assertEquals(MoreThanFree(Money(1)), eval(10_001, m).outcome)
    }

    @Test fun `R12_1 free balance after the purchase`() {
        assertEquals(Money(15_000), eval(10_000, example).freeAfter)
    }

    @Test fun `R12_1 weekly target still covered or not`() {
        // Target 70, saved 20 this week → 50 to go.
        val w = week(target = 7_000, actual = 2_000)
        val covered = eval(20_000, example, w).weekly!! // F − p = 50 = remaining → covered
        assertEquals(Money(5_000), covered.remainingToTarget)
        assertTrue(covered.stillCovered)
        assertFalse(eval(20_001, example, w).weekly!!.stillCovered)
    }

    @Test fun `R12_1 no weekly effect without a target or when it is already reached`() {
        assertNull(eval(1_000, example, week(target = null, actual = 0)).weekly)
        assertNull(eval(1_000, example, week(target = 7_000, actual = 7_000)).weekly)
        assertNull(eval(1_000, example, null).weekly)
    }

    @Test fun `R12_1 negative weekly actual counts as nothing saved`() {
        val w = week(target = 7_000, actual = -3_000)
        assertEquals(Money(7_000), eval(1_000, example, w).weekly!!.remainingToTarget)
    }
}
