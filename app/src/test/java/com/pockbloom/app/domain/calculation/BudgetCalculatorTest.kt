package com.pockbloom.app.domain.calculation

import com.pockbloom.app.domain.model.MonthlyBudget
import com.pockbloom.app.domain.model.TransactionType.EXPENSE
import com.pockbloom.app.domain.model.TransactionType.INCOME
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.testing.transaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** FINANCIAL_RULES R6 (and R1.8 rounding). */
class BudgetCalculatorTest {

    private val startingBalanceId = 99L
    private fun d(day: Int, month: Int = 11, year: Int = 2026) = LocalDate.of(year, month, day)
    private fun budget(ym: String, minor: Long, currency: String = "RON") = MonthlyBudget(YearMonth.parse(ym), Money(minor), currency, 0)

    private fun summarize(
        today: LocalDate,
        tx: List<com.pockbloom.app.domain.model.Transaction>,
        budgets: List<MonthlyBudget> = listOf(budget("2026-11", 50_000)),
        setAside: Long = 0,
        currency: String = "RON",
    ) = BudgetCalculator.summarize(today, tx, budgets, currency, Money(setAside), startingBalanceId)

    @Test fun `worked example from FINANCIAL_RULES`() {
        val tx = listOf(
            transaction("sb", INCOME, 30_000, d(1), categoryId = startingBalanceId),
            transaction("allowance", INCOME, 20_000, d(3)),
            transaction("food", EXPENSE, 3_000, d(5)),
            transaction("shopping", EXPENSE, 12_000, d(12)),
        )
        val s = summarize(d(12), tx, setAside = 10_000)
        assertEquals(Money(20_000), s.incomeThisMonth)     // R6.8, starting balance excluded
        assertEquals(Money(15_000), s.expensesThisMonth)
        assertEquals(Money(35_000), s.remaining)           // R6.1
        assertEquals(Money(35_000), s.trackedBalance)      // R6.3
        assertEquals(Money(25_000), s.freeBalance)         // R6.5
        assertEquals(Money(25_000), s.availableToSpend)    // R6.6
        assertEquals(19, s.daysLeftIncludingToday)
        assertEquals(Money(1_315), s.dailyGuide)           // R6.7: floor(S 25000 / 19)
        assertEquals(30, s.budgetUsedPercent)              // floor(15000 × 100 / 50000)
    }

    @Test fun `R6_2 no budget ever set gives no budget figures`() {
        val s = summarize(d(12), listOf(transaction("a", EXPENSE, 500, d(2))), budgets = emptyList())
        assertFalse(s.hasBudget)
        assertNull(s.remaining)
        assertNull(s.availableToSpend)
        assertNull(s.dailyGuide)
        assertNull(s.budgetUsedPercent)
        assertEquals(Money(500), s.expensesThisMonth)
        assertEquals(Money(-500), s.trackedBalance)
    }

    @Test fun `R6_2 budget carries forward from an earlier month`() {
        val s = summarize(d(12), emptyList(), budgets = listOf(budget("2026-08", 40_000), budget("2026-09", 45_000)))
        assertEquals(Money(45_000), s.budget)
    }

    @Test fun `R6_2 carry forward crosses a year boundary`() {
        val s = summarize(LocalDate.of(2027, 1, 5), emptyList(), budgets = listOf(budget("2026-12", 60_000)))
        assertEquals(Money(60_000), s.budget)
    }

    @Test fun `R6_2 a later month's budget does not apply to an earlier month`() {
        val s = summarize(d(12), emptyList(), budgets = listOf(budget("2026-12", 60_000)))
        assertNull(s.budget)
    }

    @Test fun `R6_2 the month's own budget wins over earlier ones`() {
        val s = summarize(d(12), emptyList(), budgets = listOf(budget("2026-10", 10_000), budget("2026-11", 20_000)))
        assertEquals(Money(20_000), s.budget)
    }

    @Test fun `R6_1 and R6_9 over budget gives negative remaining and zero available`() {
        val tx = listOf(transaction("in", INCOME, 100_000, d(1)), transaction("big", EXPENSE, 60_000, d(10)))
        val s = summarize(d(12), tx)
        assertEquals(Money(-10_000), s.remaining)
        assertTrue(s.isOverBudget)
        assertEquals(Money.ZERO, s.availableToSpend)
        assertEquals(Money.ZERO, s.dailyGuide)
        assertEquals(120, s.budgetUsedPercent)
    }

    @Test fun `R6_6 available is limited by free balance when it is smaller`() {
        val tx = listOf(transaction("in", INCOME, 10_000, d(1)), transaction("e", EXPENSE, 2_000, d(2)))
        val s = summarize(d(12), tx)
        assertEquals(Money(48_000), s.remaining)
        assertEquals(Money(8_000), s.availableToSpend)
    }

    @Test fun `R6_6 available is limited by remaining budget when it is smaller`() {
        val tx = listOf(transaction("in", INCOME, 500_000, d(1)), transaction("e", EXPENSE, 45_000, d(2)))
        assertEquals(Money(5_000), summarize(d(12), tx).availableToSpend)
    }

    @Test fun `R6_10 negative free balance is flagged and available is zero`() {
        val s = summarize(d(12), listOf(transaction("e", EXPENSE, 1_000, d(2))))
        assertTrue(s.isFreeBalanceNegative)
        assertEquals(Money.ZERO, s.availableToSpend)
    }

    @Test fun `R6_5 money set aside for goals reduces free balance, not tracked balance`() {
        val s = summarize(d(12), listOf(transaction("in", INCOME, 30_000, d(1))), setAside = 12_000)
        assertEquals(Money(30_000), s.trackedBalance)
        assertEquals(Money(18_000), s.freeBalance)
        assertEquals(Money(18_000), s.availableToSpend)
    }

    @Test fun `R6_4 starting balance counts in tracked balance but not in monthly income`() {
        val s = summarize(d(12), listOf(transaction("sb", INCOME, 30_000, d(1), categoryId = startingBalanceId)))
        assertEquals(Money.ZERO, s.incomeThisMonth)
        assertEquals(Money(30_000), s.trackedBalance)
    }

    @Test fun `only transactions of the current month count toward I(M) and E(M), all count toward T`() {
        val tx = listOf(
            transaction("old-in", INCOME, 10_000, d(30, 10)),
            transaction("old-e", EXPENSE, 4_000, d(31, 10)),
            transaction("e", EXPENSE, 1_000, d(1)),
        )
        val s = summarize(d(12), tx)
        assertEquals(Money.ZERO, s.incomeThisMonth)
        assertEquals(Money(1_000), s.expensesThisMonth)
        assertEquals(Money(5_000), s.trackedBalance)
    }

    @Test fun `R6 and R11 records in another currency are ignored`() {
        val tx = listOf(transaction("ron", EXPENSE, 1_000, d(2)), transaction("eur", EXPENSE, 7_000, d(2), currency = "EUR"))
        val s = summarize(d(12), tx)
        assertEquals(Money(1_000), s.expensesThisMonth)
    }

    @Test fun `R11 budgets in another currency are ignored`() {
        val s = summarize(d(12), emptyList(), budgets = listOf(budget("2026-11", 9_000, currency = "EUR")))
        assertNull(s.budget)
    }

    /** Plenty of logged income, so S equals the remaining budget in the daily-guide tests. */
    private fun richIncome(date: LocalDate) = listOf(transaction("rich", INCOME, 10_000_000, date.withDayOfMonth(1)))

    @Test fun `R6_7 daily guide on the last day of the month uses one day`() {
        val s = summarize(d(30), richIncome(d(30)))
        assertEquals(1, s.daysLeftIncludingToday)
        assertEquals(Money(50_000), s.dailyGuide)
    }

    @Test fun `R6_7 February has 28 days in a common year`() {
        val s = summarize(LocalDate.of(2027, 2, 1), richIncome(LocalDate.of(2027, 2, 1)), budgets = listOf(budget("2027-02", 2_800)))
        assertEquals(28, s.daysLeftIncludingToday)
        assertEquals(Money(100), s.dailyGuide)
    }

    @Test fun `R6_7 February has 29 days in a leap year`() {
        val s = summarize(LocalDate.of(2028, 2, 1), richIncome(LocalDate.of(2028, 2, 1)), budgets = listOf(budget("2028-02", 2_900)))
        assertEquals(29, s.daysLeftIncludingToday)
        assertEquals(Money(100), s.dailyGuide)
    }

    @Test fun `R1_8 daily guide rounds down`() {
        // 100.00 over 3 days = 33.333… → 33.33
        val s = summarize(d(28), richIncome(d(28)), budgets = listOf(budget("2026-11", 10_000)))
        assertEquals(3, s.daysLeftIncludingToday)
        assertEquals(Money(3_333), s.dailyGuide)
    }

    @Test fun `R6_7 daily guide follows available to spend, not the remaining budget`() {
        // Q11 example: budget 500, spent 12.50, no income → S = 0, so the guide is 0 too.
        val noIncome = summarize(d(23), listOf(transaction("food", EXPENSE, 1_250, d(23))))
        assertEquals(Money(48_750), noIncome.remaining)
        assertEquals(Money.ZERO, noIncome.availableToSpend)
        assertEquals(Money.ZERO, noIncome.dailyGuide)
        // With 300 income: S = 287.50 over 8 days → 35.93
        val withIncome = summarize(d(23), listOf(transaction("food", EXPENSE, 1_250, d(23)), transaction("in", INCOME, 30_000, d(1))))
        assertEquals(Money(28_750), withIncome.availableToSpend)
        assertEquals(Money(3_593), withIncome.dailyGuide)
    }

    @Test fun `R6_11 limited by logged money when the plan has room but free balance is not positive`() {
        assertTrue(summarize(d(12), emptyList()).isLimitedByLoggedMoney)                                   // F = 0
        assertTrue(summarize(d(12), listOf(transaction("e", EXPENSE, 100, d(2)))).isLimitedByLoggedMoney) // F < 0
        assertFalse(summarize(d(12), listOf(transaction("in", INCOME, 100, d(2)))).isLimitedByLoggedMoney) // F > 0
        assertFalse(summarize(d(12), emptyList(), budgets = emptyList()).isLimitedByLoggedMoney)           // no budget
        // Plan used up: the over-budget message explains it instead.
        assertFalse(summarize(d(12), listOf(transaction("e", EXPENSE, 60_000, d(2)))).isLimitedByLoggedMoney)
    }

    @Test fun `R1_8 budget percentage rounds down`() {
        val s = summarize(d(12), listOf(transaction("e", EXPENSE, 1, d(2))), budgets = listOf(budget("2026-11", 3)))
        assertEquals(33, s.budgetUsedPercent)
    }
}
