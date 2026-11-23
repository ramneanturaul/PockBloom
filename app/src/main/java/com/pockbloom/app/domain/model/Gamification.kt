package com.pockbloom.app.domain.model

import java.time.LocalDate

/**
 * Gamification records (FINANCIAL_RULES R10). They are kept apart from the money tables and never
 * affect a financial total. Coins are virtual points with no real-money value (R10.8).
 */

/** R10.10: each badge is earned once. The [id] is what is stored in `achievements.badgeId`. */
enum class Badge(val id: String) {
    FIRST_STEP("FIRST_STEP"),
    DREAMER("DREAMER"),
    STREAK_3("STREAK_3"),
    STREAK_7("STREAK_7"),
    STREAK_30("STREAK_30"),
    GOAL_GETTER("GOAL_GETTER"),
    WEEKLY_SAVER("WEEKLY_SAVER"),
    ;

    companion object {
        fun fromId(id: String): Badge? = entries.firstOrNull { it.id == id }
    }
}

/** A qualifying day (R10.2), dated when the action was performed (R10.5). */
data class ActivityDay(val date: LocalDate, val firstActivityType: ActivityType)

/** A reward to grant. The unique [key] makes granting it twice impossible (R10.9). */
data class RewardGrant(val key: String, val coins: Int, val badge: Badge? = null)

/** A row of the reward ledger. */
data class Reward(val key: String, val coins: Int, val earnedAt: Long)

data class EarnedBadge(val badge: Badge, val earnedAt: Long)
