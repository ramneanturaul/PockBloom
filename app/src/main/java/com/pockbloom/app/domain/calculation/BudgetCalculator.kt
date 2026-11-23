package com.pockbloom.app.domain.calculation

import com.pockbloom.app.domain.model.MonthlyBudget
import com.pockbloom.app.domain.model.Transaction
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.maxOf
import com.pockbloom.app.domain.money.minOf
import com.pockbloom.app.domain.money.sum
import java.time.LocalDate
import java.time.YearMonth

/**
 * Dashboard figures for the month that contains `today` (FINANCIAL_RULES R6).
 *
 * Budget-dependent values ([remaining], [availableToSpend], [dailyGuide], [budgetUsedPercent]) are null
 * when no budget was ever set: the dashboard then shows "Set your budget" instead of numbers (R6.2).
 */
data class MonthSummary(
    val month: YearMonth,
    /** B(M), or null if no budget was ever set in the active currency (R6.2). */
    val budget: Money?,
    /** I(M) without the starting balance (R6.4, R6.8). */
    val incomeThisMonth: Money,
    /** E(M) (R6.8). */
    val expensesThisMonth: Money,
    /** R(M) = B(M) − E(M); can be negative (R6.1). */
    val remaining: Money?,
    /** T = I_all − E_all; can be negative (R6.3). */
    val trackedBalance: Money,
    /** F = T − A_all; can be negative (R6.5). */
    val freeBalance: Money,
    /** S = max(0, min(R, F)) (R6.6). */
    val availableToSpend: Money?,
    /** floor(S / days left including today) (R6.7, changed by the owner in Q11). */
    val dailyGuide: Money?,
    val daysLeftIncludingToday: Int,
    /** floor(E × 100 / B), not capped, so overspending shows above 100 (R1.8). */
    val budgetUsedPercent: Int?,
) {
    val hasBudget: Boolean get() = budget != null

    /** R6.9 */
    val isOverBudget: Boolean get() = remaining?.isNegative == true

    /** R6.10 */
    val isFreeBalanceNegative: Boolean get() = freeBalance.isNegative

    /** R6.11: the plan still has room, but no money is logged to spend from. */
    val isLimitedByLoggedMoney: Boolean
        get() = remaining?.isPositive == true && !freeBalance.isPositive
}

object BudgetCalculator {

    /** R6.3: T = I_all − E_all, only records in [activeCurrency]. Can be negative. */
    fun trackedBalance(transactions: List<Transaction>, activeCurrency: String): Money {
        val counted = transactions.filter { it.currencyCode == activeCurrency }
        val income = counted.filter { it.type == TransactionType.INCOME }.map { it.amount }.sum()
        val expenses = counted.filter { it.type == TransactionType.EXPENSE }.map { it.amount }.sum()
        return income - expenses
    }

    /** Keeps an uncapped percentage readable; anything beyond this is shown as this value. */
    private const val MAX_PERCENT = 999L

    /**
     * @param transactions all transactions; only those in [activeCurrency] are counted (R6, R11).
     * @param budgets all stored monthly budgets; resolved with carry-forward (R6.2).
     * @param netSetAside A_all in the active currency (allocations − withdrawals).
     * @param startingBalanceCategoryId the system "Starting balance" category, excluded from I(M) (R6.4).
     */
    fun summarize(
        today: LocalDate,
        transactions: List<Transaction>,
        budgets: List<MonthlyBudget>,
        activeCurrency: String,
        netSetAside: Money,
        startingBalanceCategoryId: Long?,
    ): MonthSummary {
        val month = YearMonth.from(today)
        val counted = transactions.filter { it.currencyCode == activeCurrency }
        val inMonth = counted.filter { YearMonth.from(it.occurredDate) == month }

        val incomeMonth = inMonth
            .filter { it.type == TransactionType.INCOME && it.categoryId != startingBalanceCategoryId }
            .map { it.amount }.sum()
        val expensesMonth = inMonth.filter { it.type == TransactionType.EXPENSE }.map { it.amount }.sum()

        val tracked = trackedBalance(transactions, activeCurrency)
        val free = tracked - netSetAside
        val budget = BudgetResolver.budgetFor(month, budgets, activeCurrency)
        val daysLeft = month.lengthOfMonth() - today.dayOfMonth + 1

        val remaining = budget?.let { it - expensesMonth }
        val available = remaining?.let { maxOf(Money.ZERO, minOf(it, free)) }
        val dailyGuide = available?.let { Money(it.minor / daysLeft) }
        val usedPercent = budget?.let {
            minOf(Math.multiplyExact(expensesMonth.minor, 100L) / it.minor, MAX_PERCENT).toInt()
        }

        return MonthSummary(
            month = month,
            budget = budget,
            incomeThisMonth = incomeMonth,
            expensesThisMonth = expensesMonth,
            remaining = remaining,
            trackedBalance = tracked,
            freeBalance = free,
            availableToSpend = available,
            dailyGuide = dailyGuide,
            daysLeftIncludingToday = daysLeft,
            budgetUsedPercent = usedPercent,
        )
    }
}

/** R6.2: a month without its own budget uses the most recent earlier month's budget. */
object BudgetResolver {
    fun budgetFor(month: YearMonth, budgets: List<MonthlyBudget>, currencyCode: String): Money? =
        budgets
            .filter { it.currencyCode == currencyCode && it.yearMonth <= month }
            .maxByOrNull { it.yearMonth }
            ?.amount
}
