package com.pockbloom.app.data.demo

import androidx.room.withTransaction
import com.pockbloom.app.core.common.AppClock
import com.pockbloom.app.data.local.entity.AchievementEntity
import com.pockbloom.app.data.local.entity.ActivityDayEntity
import com.pockbloom.app.data.local.entity.GoalAllocationEntity
import com.pockbloom.app.data.local.entity.GoalEntity
import com.pockbloom.app.data.local.entity.MonthlyBudgetEntity
import com.pockbloom.app.data.local.entity.RewardLedgerEntity
import com.pockbloom.app.data.local.entity.TransactionEntity
import com.pockbloom.app.data.local.entity.WeeklySavingsTargetEntity
import com.pockbloom.app.di.DataGraph
import com.pockbloom.app.domain.calculation.RewardRules
import com.pockbloom.app.domain.calculation.Weeks
import com.pockbloom.app.domain.model.ActivityType
import com.pockbloom.app.domain.model.AllocationKind
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.repository.UserSettingsRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.YearMonth

/**
 * R13.3: fills the **separate demo database** with believable sample data in the active currency.
 * Never runs against the real database. Every record is a normal record, so all rules (and the money
 * conservation F + Σ saved = T) hold: the sample sets aside less than the tracked balance.
 *
 * Amounts (in units of the active currency): last month income 700 and expenses 250; this month income 400,
 * expenses 180, budget 600; goals Headphones 120/300, Summer trip 250/1,000, Concert ticket 150/150 (completed);
 * weekly target 50; a 4-day streak.
 */
class DemoDataSeeder(
    private val graph: DataGraph,
    private val clock: AppClock,
    private val settings: UserSettingsRepository,
) {
    suspend fun seed() {
        check(graph.isDemo) { "Demo data only goes into the demo database" }
        val db = graph.database
        val currency = settings.settings.first().activeCurrency.code
        val today = clock.today()
        val now = clock.nowMillis()
        val month = YearMonth.from(today)
        val lastMonth = month.minusMonths(1)
        val categories = db.categoryDao().getAll().associateBy { it.systemKey }
        fun cat(key: String) = checkNotNull(categories[key]).id

        /** A day of this month, never after today. */
        fun thisMonth(day: Int): LocalDate = month.atDay(minOf(day, today.dayOfMonth))
        fun daysAgo(days: Long): LocalDate = maxOf(today.minusDays(days), month.atDay(1))

        var n = 0
        fun tx(type: TransactionType, major: Long, key: String, date: LocalDate, description: String?) = TransactionEntity(
            id = "demo-tx-${n++}", type = type, amountMinor = major * 100, currencyCode = currency, categoryId = cat(key),
            occurredAt = date.atTime(12, 0).atZone(clock.zone()).toInstant().toEpochMilli(), occurredDate = date,
            description = description, createdAt = now, updatedAt = now,
        )

        val transactions = listOf(
            tx(TransactionType.INCOME, 700, "allowance", lastMonth.atDay(1), "Monthly allowance"),
            tx(TransactionType.EXPENSE, 90, "food", lastMonth.atDay(8), "Lunches"),
            tx(TransactionType.EXPENSE, 100, "outings", lastMonth.atDay(15), "Cinema with friends"),
            tx(TransactionType.EXPENSE, 60, "shopping", lastMonth.atDay(22), null),
            tx(TransactionType.INCOME, 400, "allowance", thisMonth(1), "Monthly allowance"),
            tx(TransactionType.EXPENSE, 25, "food", thisMonth(2), "Snacks"),
            tx(TransactionType.EXPENSE, 15, "music_subscriptions", thisMonth(3), "Music app"),
            tx(TransactionType.EXPENSE, 60, "outings", thisMonth(9), "Bowling"),
            tx(TransactionType.EXPENSE, 80, "shopping", thisMonth(14), "T-shirt"),
        )

        fun goal(id: String, title: String, targetMajor: Long, sort: Int, completedAt: Long? = null) = GoalEntity(
            id = id, title = title, targetMinor = targetMajor * 100, currencyCode = currency, imagePath = null,
            targetDate = null, firstCompletedAt = completedAt, sortOrder = sort, createdAt = now, updatedAt = now,
        )
        val goals = listOf(
            goal("demo-goal-headphones", "New headphones", 300, 0),
            goal("demo-goal-trip", "Summer trip", 1_000, 1),
            goal("demo-goal-concert", "Concert ticket", 150, 2, completedAt = now),
        )
        fun allocation(goalId: String, major: Long, date: LocalDate) = GoalAllocationEntity(
            id = "demo-alloc-${n++}", goalId = goalId, kind = AllocationKind.ALLOCATE, amountMinor = major * 100,
            currencyCode = currency, occurredAt = date.atTime(18, 0).atZone(clock.zone()).toInstant().toEpochMilli(),
            occurredDate = date, reversesAllocationId = null, note = null, createdAt = now,
        )
        val allocations = listOf(
            allocation("demo-goal-concert", 150, thisMonth(1)),
            allocation("demo-goal-trip", 250, thisMonth(2)),
            allocation("demo-goal-headphones", 90, daysAgo(3)),
            allocation("demo-goal-headphones", 30, today),
        )

        val streakDays = (3L downTo 0L).map { today.minusDays(it) }
        val rewards = buildList {
            add(RewardRules.firstTransaction())
            add(RewardRules.firstGoal())
            add(RewardRules.goalCompleted("demo-goal-concert"))
            streakDays.forEach { add(RewardRules.daily(it)) }
            addAll(RewardRules.streak(today, streakDays.toSet()))
        }

        db.withTransaction {
            transactions.forEach { db.transactionDao().insert(it) }
            listOf(lastMonth, month).forEach { db.monthlyBudgetDao().upsert(MonthlyBudgetEntity(it, 60_000, currency, now)) }
            db.weeklySavingsTargetDao().upsert(WeeklySavingsTargetEntity(Weeks.startOf(today), 5_000, currency, now))
            goals.forEach { db.goalDao().insert(it) }
            allocations.forEach { db.goalAllocationDao().insert(it) }
            val gamification = db.gamificationDao()
            streakDays.forEach { gamification.insertActivityDay(ActivityDayEntity(it, ActivityType.CHECK_IN, now)) }
            rewards.forEach { grant ->
                gamification.insertReward(RewardLedgerEntity(rewardKey = grant.key, coins = grant.coins, earnedAt = now))
                grant.badge?.let { gamification.insertAchievement(AchievementEntity(it.id, now)) }
            }
        }
    }
}
