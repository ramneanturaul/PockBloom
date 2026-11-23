package com.pockbloom.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.pockbloom.app.data.local.entity.AchievementEntity
import com.pockbloom.app.data.local.entity.ActivityDayEntity
import com.pockbloom.app.data.local.entity.CategoryEntity
import com.pockbloom.app.data.local.entity.GoalAllocationEntity
import com.pockbloom.app.data.local.entity.GoalEntity
import com.pockbloom.app.data.local.entity.MonthlyBudgetEntity
import com.pockbloom.app.data.local.entity.RewardLedgerEntity
import com.pockbloom.app.data.local.entity.TransactionEntity
import com.pockbloom.app.data.local.entity.WeeklySavingsTargetEntity

/** Whole-table reads for the currency check (R11.4) and the JSON export (R13.2). */
@Dao
interface RecordsDao {

    /** Financial records of any kind: transactions, goals, budgets and weekly targets (allocations need a goal). */
    @Query(
        """
        SELECT (SELECT COUNT(*) FROM transactions) + (SELECT COUNT(*) FROM goals)
             + (SELECT COUNT(*) FROM monthly_budgets) + (SELECT COUNT(*) FROM weekly_savings_targets)
        """,
    )
    suspend fun financialRecordCount(): Int

    @Query("SELECT * FROM categories ORDER BY id") suspend fun categories(): List<CategoryEntity>
    @Query("SELECT * FROM transactions ORDER BY occurredDate, occurredAt, id") suspend fun transactions(): List<TransactionEntity>
    @Query("SELECT * FROM monthly_budgets ORDER BY yearMonth") suspend fun monthlyBudgets(): List<MonthlyBudgetEntity>
    @Query("SELECT * FROM weekly_savings_targets ORDER BY weekStart") suspend fun weeklyTargets(): List<WeeklySavingsTargetEntity>
    @Query("SELECT * FROM goals ORDER BY sortOrder, createdAt") suspend fun goals(): List<GoalEntity>
    @Query("SELECT * FROM goal_allocations ORDER BY occurredAt, createdAt, id") suspend fun allocations(): List<GoalAllocationEntity>
    @Query("SELECT * FROM activity_days ORDER BY date") suspend fun activityDays(): List<ActivityDayEntity>
    @Query("SELECT * FROM reward_ledger ORDER BY id") suspend fun rewards(): List<RewardLedgerEntity>
    @Query("SELECT * FROM achievements ORDER BY earnedAt, badgeId") suspend fun achievements(): List<AchievementEntity>
}
