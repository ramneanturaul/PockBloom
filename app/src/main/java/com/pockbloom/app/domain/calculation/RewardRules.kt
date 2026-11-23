package com.pockbloom.app.domain.calculation

import com.pockbloom.app.domain.model.Badge
import com.pockbloom.app.domain.model.RewardGrant
import java.time.LocalDate

/**
 * FINANCIAL_RULES R10.9–R10.10: every reward has a deterministic key, so the database's unique index
 * turns a repeated grant into a no-op. Coins are virtual points with no real-money value (R10.8).
 */
object RewardRules {

    const val DAILY_COINS = 5
    const val FIRST_TRANSACTION_COINS = 10
    const val FIRST_GOAL_COINS = 10
    const val GOAL_COMPLETED_COINS = 50
    const val WEEKLY_TARGET_COINS = 15

    data class StreakMilestone(val days: Int, val coins: Int, val badge: Badge)

    val STREAK_MILESTONES = listOf(
        StreakMilestone(3, 20, Badge.STREAK_3),
        StreakMilestone(7, 50, Badge.STREAK_7),
        StreakMilestone(30, 150, Badge.STREAK_30),
    )

    /** First qualifying action of a day. */
    fun daily(date: LocalDate) = RewardGrant("daily:$date", DAILY_COINS)

    /**
     * Streak milestones reached by the run ending on [today]. Keyed by the run's start date, so a new
     * streak after a break can earn the coins again, while the badge stays earned once.
     */
    fun streak(today: LocalDate, days: Set<LocalDate>): List<RewardGrant> {
        val run = StreakCalculator.runEndingOn(today, days) ?: return emptyList()
        return STREAK_MILESTONES
            .filter { run.length >= it.days }
            .map { RewardGrant("streak:${it.days}:${run.start}", it.coins, it.badge) }
    }

    /** Everything a qualifying action on [today] earns, given the qualifying days including today. */
    fun forActivity(today: LocalDate, days: Set<LocalDate>): List<RewardGrant> =
        listOf(daily(today)) + streak(today, days)

    fun firstTransaction() = RewardGrant("first_transaction", FIRST_TRANSACTION_COINS, Badge.FIRST_STEP)
    fun firstGoal() = RewardGrant("first_goal", FIRST_GOAL_COINS, Badge.DREAMER)
    fun goalCompleted(goalId: String) = RewardGrant("goal_completed:$goalId", GOAL_COMPLETED_COINS, Badge.GOAL_GETTER)
    fun weeklyTarget(weekMonday: LocalDate) = RewardGrant("weekly_target:$weekMonday", WEEKLY_TARGET_COINS, Badge.WEEKLY_SAVER)
}
