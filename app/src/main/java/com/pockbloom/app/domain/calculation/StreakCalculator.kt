package com.pockbloom.app.domain.calculation

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** A run of consecutive qualifying days, both ends included. */
data class StreakRun(val start: LocalDate, val end: LocalDate) {
    val length: Int get() = (ChronoUnit.DAYS.between(start, end) + 1).toInt()
}

data class StreakSummary(
    /** R10.3: consecutive qualifying days ending today, or ending yesterday while today isn't qualified yet. */
    val current: Int,
    /** R10.4: the longest run ever. */
    val longest: Int,
    val isTodayQualified: Boolean,
    /** At least one qualifying day exists. */
    val hasHistory: Boolean,
) {
    /** R10.7: there was activity before, but the streak has ended. Shown with a kind message. */
    val isBroken: Boolean get() = current == 0 && hasHistory
}

/** FINANCIAL_RULES R10.3–R10.4. Streaks are derived from `activity_days`, never stored. */
object StreakCalculator {

    /** The run that ends exactly on [date], or null if [date] doesn't qualify. */
    fun runEndingOn(date: LocalDate, days: Set<LocalDate>): StreakRun? {
        if (date !in days) return null
        var start = date
        while (start.minusDays(1) in days) start = start.minusDays(1)
        return StreakRun(start, date)
    }

    /** R10.3: the streak is still alive until today ends, so an unqualified today keeps yesterday's run. */
    fun current(today: LocalDate, days: Set<LocalDate>): Int =
        (runEndingOn(today, days) ?: runEndingOn(today.minusDays(1), days))?.length ?: 0

    /** R10.4: the longest run in [days]. */
    fun longest(days: Collection<LocalDate>): Int {
        var best = 0
        var run = 0
        var previous: LocalDate? = null
        for (day in days.toSortedSet()) {
            run = if (previous != null && previous.plusDays(1) == day) run + 1 else 1
            best = maxOf(best, run)
            previous = day
        }
        return best
    }

    fun summarize(today: LocalDate, days: Collection<LocalDate>): StreakSummary {
        val set = days.toSet()
        return StreakSummary(
            current = current(today, set),
            longest = longest(set),
            isTodayQualified = today in set,
            hasHistory = set.isNotEmpty(),
        )
    }
}
