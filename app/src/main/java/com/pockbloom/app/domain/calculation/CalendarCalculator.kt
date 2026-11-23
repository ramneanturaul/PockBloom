package com.pockbloom.app.domain.calculation

import com.pockbloom.app.domain.model.GoalAllocation
import com.pockbloom.app.domain.model.MonthlyBudget
import com.pockbloom.app.domain.model.Transaction
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.sum
import java.time.LocalDate
import java.time.YearMonth

/** R9: the status of one calendar day. Each one has an icon and a text label in the UI, never color alone. */
enum class DayStatus {
    /** No transactions and no allocations dated that day: plain day number. */
    NO_ACTIVITY,

    /** After today: plain day number. */
    FUTURE,

    /** Net positive allocation that day; overrides the pace statuses. */
    SAVED,

    /** cum(d) ≤ 85% of the prorated budget. */
    ON_TRACK,

    /** Above 85% but not above the prorated budget. */
    NEAR_LIMIT,

    /** cum(d) > prorated budget. */
    OVER_PLAN,

    /** B(M) = 0: activity dot only, no pace status. */
    NO_BUDGET,
}

/** One day of the month grid. Money values count only the active currency (R11). */
data class CalendarDay(
    val date: LocalDate,
    val status: DayStatus,
    val income: Money,
    val expenses: Money,
    /** Allocations − withdrawals dated that day. */
    val netSetAside: Money,
    /** Any transaction or allocation dated that day, in any currency. */
    val hasActivity: Boolean,
)

data class CalendarMonth(
    val month: YearMonth,
    /** B(M) with carry-forward (R6.2), or null if no budget was ever set. */
    val budget: Money?,
    val days: List<CalendarDay>,
) {
    fun day(date: LocalDate): CalendarDay? = days.firstOrNull { it.date == date }
}

object CalendarCalculator {

    /** R9 thresholds, as integer percentages so comparisons need no division. */
    private const val ON_TRACK_PERCENT = 85L

    fun month(
        month: YearMonth,
        today: LocalDate,
        transactions: List<Transaction>,
        allocations: List<GoalAllocation>,
        budgets: List<MonthlyBudget>,
        activeCurrency: String,
    ): CalendarMonth {
        val budget = BudgetResolver.budgetFor(month, budgets, activeCurrency)
        val monthTransactions = transactions.filter { YearMonth.from(it.occurredDate) == month }
        val monthAllocations = allocations.filter { YearMonth.from(it.occurredDate) == month }
        val transactionsByDay = monthTransactions.groupBy { it.occurredDate }
        val allocationsByDay = monthAllocations.groupBy { it.occurredDate }

        var cumulativeExpenses = Money.ZERO
        val days = (1..month.lengthOfMonth()).map { dayOfMonth ->
            val date = month.atDay(dayOfMonth)
            val dayTransactions = transactionsByDay[date].orEmpty()
            val dayAllocations = allocationsByDay[date].orEmpty()
            val counted = dayTransactions.filter { it.currencyCode == activeCurrency }
            val income = counted.filter { it.type == TransactionType.INCOME }.map { it.amount }.sum()
            val expenses = counted.filter { it.type == TransactionType.EXPENSE }.map { it.amount }.sum()
            val netSetAside = dayAllocations.filter { it.currencyCode == activeCurrency }.map { it.signedAmount }.sum()
            cumulativeExpenses += expenses
            val hasActivity = dayTransactions.isNotEmpty() || dayAllocations.isNotEmpty()
            CalendarDay(
                date = date,
                status = status(date, today, hasActivity, netSetAside, cumulativeExpenses, budget, month),
                income = income,
                expenses = expenses,
                netSetAside = netSetAside,
                hasActivity = hasActivity,
            )
        }
        return CalendarMonth(month, budget, days)
    }

    /**
     * R9, in order: future, no activity, saved, no budget, then pace.
     * With `prorated(d) = B × day / D`, the comparisons are multiplied out so they stay in integers:
     * on track ⇔ `cum × 100 × D ≤ B × day × 85`, near limit ⇔ `cum × D ≤ B × day`.
     */
    internal fun status(
        date: LocalDate,
        today: LocalDate,
        hasActivity: Boolean,
        netSetAside: Money,
        cumulativeExpenses: Money,
        budget: Money?,
        month: YearMonth,
    ): DayStatus {
        if (date.isAfter(today)) return DayStatus.FUTURE
        if (!hasActivity) return DayStatus.NO_ACTIVITY
        if (netSetAside.isPositive) return DayStatus.SAVED
        if (budget == null || !budget.isPositive) return DayStatus.NO_BUDGET

        val daysInMonth = month.lengthOfMonth().toLong()
        val dayOfMonth = date.dayOfMonth.toLong()
        val spentScaled = Math.multiplyExact(cumulativeExpenses.minor, daysInMonth)
        val planScaled = Math.multiplyExact(budget.minor, dayOfMonth)
        return when {
            Math.multiplyExact(spentScaled, 100L) <= Math.multiplyExact(planScaled, ON_TRACK_PERCENT) -> DayStatus.ON_TRACK
            spentScaled <= planScaled -> DayStatus.NEAR_LIMIT
            else -> DayStatus.OVER_PLAN
        }
    }

    /**
     * Cells for a Monday-first month grid: `null` for the blanks before the 1st (R3.4).
     * The list length is a multiple of 7.
     */
    fun gridCells(month: YearMonth): List<LocalDate?> {
        val leading = month.atDay(1).dayOfWeek.value - 1 // Monday = 1
        val days = (1..month.lengthOfMonth()).map { month.atDay(it) }
        val cells = List<LocalDate?>(leading) { null } + days
        val trailing = (7 - cells.size % 7) % 7
        return cells + List(trailing) { null }
    }
}
