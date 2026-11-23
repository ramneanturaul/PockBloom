package com.pockbloom.app.domain.calculation

import com.pockbloom.app.domain.model.GoalAllocation
import com.pockbloom.app.domain.model.WeeklySavingsTarget
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.sum
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** R3.4: weeks run Monday to Sunday and are identified by their Monday, even across months and years. */
object Weeks {
    fun startOf(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    fun endOf(date: LocalDate): LocalDate = startOf(date).plusDays(6)
}

/** Savings figures for one week (FINANCIAL_RULES R8). */
data class WeekSummary(
    val weekStart: LocalDate,
    val weekEnd: LocalDate,
    /** The planned target, or null when there is none (unset or 0, R8.1). */
    val target: Money?,
    /** Allocations − withdrawals dated in the week; can be negative (R8.2, R8.5). */
    val actual: Money,
    /** floor(max(actual, 0) × 100 / target), capped at 100; 0 without a target (R8.3). */
    val progressPercent: Int,
    /** target > 0 && actual ≥ target (R8.4). */
    val isReached: Boolean,
) {
    val hasTarget: Boolean get() = target != null

    /** R8.5: more was withdrawn than set aside this week. Shown as 0% with a neutral note. */
    val isActualNegative: Boolean get() = actual.isNegative

    /** What is still missing to reach the target, never below 0. */
    val remainingToTarget: Money?
        get() = target?.let { Money(maxOf(it.minor - maxOf(actual.minor, 0L), 0L)) }
}

object WeeklySavingsCalculator {

    /**
     * @param date any day of the week to summarize (R8.6: the calendar passes the selected day).
     * @param allocations all goal ledger rows; only those in [activeCurrency] count (R11).
     */
    fun summarize(
        date: LocalDate,
        targets: List<WeeklySavingsTarget>,
        allocations: List<GoalAllocation>,
        activeCurrency: String,
    ): WeekSummary {
        val start = Weeks.startOf(date)
        val end = start.plusDays(6)
        val target = WeeklyTargetResolver.targetFor(start, targets, activeCurrency)
        val actual = allocations
            .filter { it.currencyCode == activeCurrency && it.occurredDate in start..end }
            .map { it.signedAmount }
            .sum()
        val progress = target?.let {
            minOf(Math.multiplyExact(maxOf(actual.minor, 0L), 100L) / it.minor, 100L).toInt()
        } ?: 0
        return WeekSummary(
            weekStart = start,
            weekEnd = end,
            target = target,
            actual = actual,
            progressPercent = progress,
            isReached = target != null && actual >= target,
        )
    }
}

/** R8.1: a week without its own target uses the most recent earlier week's target; 0 means "no target". */
object WeeklyTargetResolver {
    fun targetFor(weekStart: LocalDate, targets: List<WeeklySavingsTarget>, currencyCode: String): Money? =
        targets
            .filter { it.currencyCode == currencyCode && it.weekStart <= weekStart }
            .maxByOrNull { it.weekStart }
            ?.amount
            ?.takeIf { it.isPositive }
}
