package com.pockbloom.app.domain.calculation

import com.pockbloom.app.domain.model.AllocationKind.ALLOCATE
import com.pockbloom.app.domain.model.AllocationKind.WITHDRAW
import com.pockbloom.app.domain.model.MonthlyBudget
import com.pockbloom.app.domain.model.Transaction
import com.pockbloom.app.domain.model.TransactionType.EXPENSE
import com.pockbloom.app.domain.model.TransactionType.INCOME
import com.pockbloom.app.domain.model.GoalAllocation
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.testing.allocation
import com.pockbloom.app.testing.transaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** FINANCIAL_RULES R9 (calendar day status) and the Monday-first grid (R3.4). */
class CalendarCalculatorTest {

    private val nov = YearMonth.of(2026, 11) // 30 days, starts on a Sunday
    private val today = LocalDate.of(2026, 11, 20)
    private fun nov(day: Int) = nov.atDay(day)

    /** 300.00 RON in a 30-day month: the prorated plan is exactly 10.00 per day. */
    private val budget300 = listOf(MonthlyBudget(nov, Money(30_000), "RON", 0))

    private fun month(
        transactions: List<Transaction> = emptyList(),
        allocations: List<GoalAllocation> = emptyList(),
        budgets: List<MonthlyBudget> = budget300,
        month: YearMonth = nov,
        today: LocalDate = this.today,
    ) = CalendarCalculator.month(month, today, transactions, allocations, budgets, "RON")

    private fun statusOn(day: Int, vararg expenses: Pair<Int, Long>): DayStatus =
        month(expenses.mapIndexed { i, (d, minor) -> transaction("e$i", EXPENSE, minor, nov(d)) }).day(nov(day))!!.status

    @Test fun `R9 a day without records has no marker`() {
        assertEquals(DayStatus.NO_ACTIVITY, month().day(nov(5))!!.status)
    }

    @Test fun `R9 days after today are future, even with a budget`() {
        val m = month(listOf(transaction("e", EXPENSE, 100, nov(5))))
        assertEquals(DayStatus.FUTURE, m.day(nov(21))!!.status)
        assertEquals(DayStatus.FUTURE, m.day(nov(30))!!.status)
        assertEquals(DayStatus.NO_ACTIVITY, m.day(nov(20))!!.status) // today itself is not future
    }

    @Test fun `R9 on track up to exactly 85 percent of the prorated budget`() {
        // Day 10: prorated = 300.00 × 10 / 30 = 100.00; 85% = 85.00
        assertEquals(DayStatus.ON_TRACK, statusOn(10, 10 to 8_500))
        assertEquals(DayStatus.NEAR_LIMIT, statusOn(10, 10 to 8_501))
    }

    @Test fun `R9 near limit up to exactly 100 percent, over plan above`() {
        assertEquals(DayStatus.NEAR_LIMIT, statusOn(10, 10 to 10_000))
        assertEquals(DayStatus.OVER_PLAN, statusOn(10, 10 to 10_001))
    }

    @Test fun `R9 pace uses cumulative expenses from the 1st`() {
        // 60.00 on day 1 is over the day-1 plan (10.00), but by day 10 the cumulative 70.00 is on track.
        val m = month(listOf(transaction("a", EXPENSE, 6_000, nov(1)), transaction("b", EXPENSE, 1_000, nov(10))))
        assertEquals(DayStatus.OVER_PLAN, m.day(nov(1))!!.status)
        assertEquals(DayStatus.ON_TRACK, m.day(nov(10))!!.status)
    }

    @Test fun `R9 comparisons stay exact when the prorated budget is not a whole number`() {
        // B = 10.00 in 30 days: prorated day 1 = 0.3333…; 85% = 0.2833…
        val small = listOf(MonthlyBudget(nov, Money(1_000), "RON", 0))
        fun status(minor: Long) = month(listOf(transaction("e", EXPENSE, minor, nov(1))), budgets = small).day(nov(1))!!.status
        assertEquals(DayStatus.ON_TRACK, status(28))
        assertEquals(DayStatus.NEAR_LIMIT, status(29))
        assertEquals(DayStatus.NEAR_LIMIT, status(33))
        assertEquals(DayStatus.OVER_PLAN, status(34))
    }

    @Test fun `R9 a day with only income shows the pace so far`() {
        val m = month(listOf(transaction("i", INCOME, 50_000, nov(3))))
        assertEquals(DayStatus.ON_TRACK, m.day(nov(3))!!.status)
    }

    @Test fun `R9 no budget shows an activity dot only`() {
        val m = month(listOf(transaction("e", EXPENSE, 99_999, nov(3))), budgets = emptyList())
        assertNull(m.budget)
        assertEquals(DayStatus.NO_BUDGET, m.day(nov(3))!!.status)
        assertEquals(DayStatus.NO_ACTIVITY, m.day(nov(4))!!.status)
    }

    @Test fun `R6_2 the calendar uses the carried-forward budget`() {
        val m = month(listOf(transaction("e", EXPENSE, 100, nov(3))), budgets = listOf(MonthlyBudget(YearMonth.of(2026, 9), Money(30_000), "RON", 0)))
        assertEquals(Money(30_000), m.budget)
        assertEquals(DayStatus.ON_TRACK, m.day(nov(3))!!.status)
    }

    @Test fun `R9 a net positive allocation is Saved and overrides the pace`() {
        val m = month(
            transactions = listOf(transaction("e", EXPENSE, 90_000, nov(3))), // far over plan
            allocations = listOf(allocation("a", ALLOCATE, 1_000, nov(3))),
        )
        assertEquals(DayStatus.SAVED, m.day(nov(3))!!.status)
        assertEquals(Money(1_000), m.day(nov(3))!!.netSetAside)
    }

    @Test fun `R9 Saved also overrides no budget`() {
        val m = month(allocations = listOf(allocation("a", ALLOCATE, 1_000, nov(3))), budgets = emptyList())
        assertEquals(DayStatus.SAVED, m.day(nov(3))!!.status)
    }

    @Test fun `R9 a day where withdrawals cancel allocations is not Saved`() {
        val m = month(
            allocations = listOf(allocation("a", ALLOCATE, 1_000, nov(3)), allocation("w", WITHDRAW, 1_000, nov(3))),
        )
        assertEquals(DayStatus.ON_TRACK, m.day(nov(3))!!.status) // activity, nothing spent
        assertEquals(Money.ZERO, m.day(nov(3))!!.netSetAside)
        val withdrawOnly = month(allocations = listOf(allocation("w", WITHDRAW, 500, nov(4))))
        assertEquals(DayStatus.ON_TRACK, withdrawOnly.day(nov(4))!!.status)
    }

    @Test fun `R9 daily income and expense totals count only that day and the active currency`() {
        val m = month(
            listOf(
                transaction("a", EXPENSE, 1_250, nov(20)),
                transaction("b", EXPENSE, 3_000, nov(20)),
                transaction("c", INCOME, 5_000, nov(20)),
                transaction("d", EXPENSE, 7_777, nov(19)),
                transaction("e", EXPENSE, 9_999, nov(20), currency = "EUR"),
            ),
        )
        val day = m.day(nov(20))!!
        assertEquals(Money(4_250), day.expenses)
        assertEquals(Money(5_000), day.income)
        assertTrue(day.hasActivity)
    }

    @Test fun `R11 a day with only other-currency records shows activity but no amounts`() {
        val m = month(listOf(transaction("e", EXPENSE, 9_999, nov(7), currency = "EUR")))
        val day = m.day(nov(7))!!
        assertTrue(day.hasActivity)
        assertEquals(Money.ZERO, day.expenses)
        assertEquals(DayStatus.ON_TRACK, day.status)
    }

    @Test fun `records from other months are ignored`() {
        val m = month(listOf(transaction("e", EXPENSE, 99_999, LocalDate.of(2026, 10, 31))))
        assertFalse(m.days.any { it.hasActivity })
        assertEquals(30, m.days.size)
    }

    @Test fun `R9 a February with 29 days prorates by 29`() {
        val feb = YearMonth.of(2028, 2)
        val budgets = listOf(MonthlyBudget(feb, Money(29_000), "RON", 0)) // 10.00 per day
        val m = month(listOf(transaction("e", EXPENSE, 29_000, feb.atDay(29))), budgets = budgets, month = feb, today = LocalDate.of(2028, 3, 1))
        assertEquals(29, m.days.size)
        assertEquals(DayStatus.NEAR_LIMIT, m.day(feb.atDay(29))!!.status) // exactly 100% on the last day
    }

    @Test fun `R9 a February with 28 days prorates by 28`() {
        val feb = YearMonth.of(2027, 2)
        val budgets = listOf(MonthlyBudget(feb, Money(28_000), "RON", 0))
        val m = month(listOf(transaction("e", EXPENSE, 8_501, feb.atDay(10))), budgets = budgets, month = feb, today = LocalDate.of(2027, 3, 1))
        assertEquals(28, m.days.size)
        assertEquals(DayStatus.NEAR_LIMIT, m.day(feb.atDay(10))!!.status) // 85.01 of 100.00
    }

    @Test fun `December and January are separate months with their own budgets`() {
        val budgets = listOf(
            MonthlyBudget(YearMonth.of(2026, 12), Money(31_000), "RON", 0),
            MonthlyBudget(YearMonth.of(2027, 1), Money(3_100), "RON", 0),
        )
        val tx = listOf(transaction("d", EXPENSE, 1_000, LocalDate.of(2026, 12, 31)), transaction("j", EXPENSE, 1_000, LocalDate.of(2027, 1, 1)))
        val dec = month(tx, budgets = budgets, month = YearMonth.of(2026, 12), today = LocalDate.of(2027, 1, 5))
        val jan = month(tx, budgets = budgets, month = YearMonth.of(2027, 1), today = LocalDate.of(2027, 1, 5))
        assertEquals(DayStatus.ON_TRACK, dec.day(LocalDate.of(2026, 12, 31))!!.status) // 10 of 310
        assertEquals(DayStatus.OVER_PLAN, jan.day(LocalDate.of(2027, 1, 1))!!.status) // 10 of 1.00 prorated; Dec expenses not carried
        assertEquals(31, jan.days.size)
    }

    // --- Monday-first grid ---

    @Test fun `grid for November 2026 starts on Sunday after six blanks`() {
        val cells = CalendarCalculator.gridCells(nov)
        assertEquals(6, cells.takeWhile { it == null }.size)
        assertEquals(nov(1), cells[6])
        assertEquals(0, cells.size % 7)
        assertEquals(30, cells.count { it != null })
    }

    @Test fun `grid for February 2027 fills exactly four rows`() {
        val cells = CalendarCalculator.gridCells(YearMonth.of(2027, 2)) // Feb 1 2027 is a Monday
        assertEquals(28, cells.size)
        assertEquals(LocalDate.of(2027, 2, 1), cells.first())
    }

    @Test fun `grid for leap February 2028 has 29 days`() {
        val cells = CalendarCalculator.gridCells(YearMonth.of(2028, 2)) // Feb 1 2028 is a Tuesday
        assertEquals(1, cells.takeWhile { it == null }.size)
        assertEquals(29, cells.count { it != null })
        assertEquals(LocalDate.of(2028, 2, 29), cells.last { it != null })
        assertEquals(0, cells.size % 7)
    }
}
