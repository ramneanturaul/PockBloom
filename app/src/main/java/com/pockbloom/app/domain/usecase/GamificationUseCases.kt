package com.pockbloom.app.domain.usecase

import com.pockbloom.app.domain.calculation.RewardRules
import com.pockbloom.app.domain.calculation.StreakCalculator
import com.pockbloom.app.domain.calculation.StreakSummary
import com.pockbloom.app.domain.calculation.WeeklySavingsCalculator
import com.pockbloom.app.domain.model.ActivityDay
import com.pockbloom.app.domain.model.ActivityType
import com.pockbloom.app.domain.model.Badge
import com.pockbloom.app.domain.model.Reward
import com.pockbloom.app.domain.model.RewardGrant
import com.pockbloom.app.domain.repository.GamificationRepository
import com.pockbloom.app.domain.repository.GoalLedgerRepository
import com.pockbloom.app.domain.repository.RecordOutcome
import com.pockbloom.app.domain.repository.UserSettingsRepository
import com.pockbloom.app.domain.repository.WeeklyTargetRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate

/**
 * The hook financial use cases call **after** a successful write (ARCHITECTURE §5). Implementations
 * never throw: a failed reward must never undo or block a saved transaction or allocation.
 */
interface ProgressRecorder {
    /** R10.1: adding or editing a transaction qualifies the day; the first one ever earns First Step. */
    suspend fun transactionSaved(isNew: Boolean)

    /** R10.9: first goal created (Dreamer). Creating a goal is not a qualifying action (R10.1). */
    suspend fun goalCreated()

    /** R10.1: an allocation or withdrawal; [completedGoalId] when it completed a goal for the first time (R7.8). */
    suspend fun goalMoneyMoved(completedGoalId: String?)

    /** R7.9: editing the target completed the goal for the first time. */
    suspend fun goalCompleted(goalId: String)

    /** R8.4: a changed target can make the current week "reached". */
    suspend fun weeklyTargetChanged()

    /** For tests and screens that don't need gamification. */
    object None : ProgressRecorder {
        override suspend fun transactionSaved(isNew: Boolean) = Unit
        override suspend fun goalCreated() = Unit
        override suspend fun goalMoneyMoved(completedGoalId: String?) = Unit
        override suspend fun goalCompleted(goalId: String) = Unit
        override suspend fun weeklyTargetChanged() = Unit
    }
}

/** Result of the dashboard's "Daily check-in". */
data class CheckInResult(
    /** False when today already qualified: nothing changed (R10.2). */
    val isNewDay: Boolean,
    val coinsEarned: Int,
)

/**
 * Records qualifying days and grants rewards (FINANCIAL_RULES R10). The activity date is always the
 * day the action is **performed** (R10.5), so a backdated transaction can't fake a past streak.
 */
class GamificationUseCase(
    private val repository: GamificationRepository,
    private val weeklyTargets: WeeklyTargetRepository,
    private val ledger: GoalLedgerRepository,
    private val settings: UserSettingsRepository,
    private val clock: Clock,
) : ProgressRecorder {

    /** R10.1 "I reviewed my budget today". Errors reach the caller, so the screen can say so. */
    suspend fun checkIn(): CheckInResult {
        val outcome = recordActivity(ActivityType.CHECK_IN, extra = emptyList())
        return CheckInResult(outcome.isNewActivityDay, outcome.granted.sumOf { it.coins })
    }

    override suspend fun transactionSaved(isNew: Boolean) = safely {
        recordActivity(ActivityType.TRANSACTION, extra = if (isNew) listOf(RewardRules.firstTransaction()) else emptyList())
    }

    override suspend fun goalCreated() = safely { grantOnly(listOf(RewardRules.firstGoal())) }

    override suspend fun goalMoneyMoved(completedGoalId: String?) = safely {
        val extra = listOfNotNull(completedGoalId?.let(RewardRules::goalCompleted), weeklyGrant())
        recordActivity(ActivityType.ALLOCATION, extra)
    }

    override suspend fun goalCompleted(goalId: String) = safely { grantOnly(listOf(RewardRules.goalCompleted(goalId))) }

    override suspend fun weeklyTargetChanged() = safely { grantOnly(listOfNotNull(weeklyGrant())) }

    private suspend fun recordActivity(type: ActivityType, extra: List<RewardGrant>): RecordOutcome {
        val today = LocalDate.now(clock)
        return repository.record(ActivityDay(today, type), clock.millis()) { days ->
            RewardRules.forActivity(today, days) + extra
        }
    }

    private suspend fun grantOnly(grants: List<RewardGrant>) {
        if (grants.isNotEmpty()) repository.record(activity = null, now = clock.millis()) { grants }
    }

    /** R10.9 `weekly_target:<weekMonday>` once the current week's target is reached (R8.4). */
    private suspend fun weeklyGrant(): RewardGrant? {
        val today = LocalDate.now(clock)
        val week = WeeklySavingsCalculator.summarize(
            date = today,
            targets = weeklyTargets.observeAll().first(),
            allocations = ledger.observeAllocations().first(),
            activeCurrency = settings.settings.first().activeCurrency.code,
        )
        return if (week.isReached) RewardRules.weeklyTarget(week.weekStart) else null
    }

    private suspend fun safely(block: suspend () -> Any?) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Gamification never blocks or rolls back a financial write (ARCHITECTURE §5).
        }
    }
}

/** A badge and when it was earned (null = not yet). */
data class BadgeStatus(val badge: Badge, val earnedAt: Long?) {
    val isEarned: Boolean get() = earnedAt != null
}

data class RewardsOverview(
    val streak: StreakSummary,
    /** R10.12: sum of the reward ledger. Virtual points only (R10.8). */
    val coins: Long,
    /** Every V1 badge in a fixed order, earned or not (R10.10). */
    val badges: List<BadgeStatus>,
    /** Newest first. */
    val rewards: List<Reward>,
)

/** Everything the Rewards screen and the dashboard's streak card show, derived from the gamification tables. */
class ObserveRewardsUseCase(
    private val repository: GamificationRepository,
    private val clock: Clock,
) {
    operator fun invoke(): Flow<RewardsOverview> = combine(
        repository.observeActivityDays(),
        repository.observeRewards(),
        repository.observeBadges(),
    ) { days, rewards, badges ->
        val earned = badges.associate { it.badge to it.earnedAt }
        RewardsOverview(
            streak = StreakCalculator.summarize(LocalDate.now(clock), days),
            coins = rewards.sumOf { it.coins.toLong() },
            badges = Badge.entries.map { BadgeStatus(it, earned[it]) },
            rewards = rewards,
        )
    }
}
