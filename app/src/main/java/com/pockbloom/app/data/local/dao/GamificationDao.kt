package com.pockbloom.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.pockbloom.app.data.local.entity.AchievementEntity
import com.pockbloom.app.data.local.entity.ActivityDayEntity
import com.pockbloom.app.data.local.entity.RewardLedgerEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Streaks, coins and badges (R10). Every insert ignores duplicates: the primary keys and the unique
 * `rewardKey` index make repeating an action or a reward a no-op (R10.2, R10.9, R10.10).
 */
@Dao
interface GamificationDao {

    /** @return the new row id, or -1 if the day was already recorded. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertActivityDay(day: ActivityDayEntity): Long

    @Query("SELECT date FROM activity_days ORDER BY date")
    fun observeActivityDates(): Flow<List<LocalDate>>

    @Query("SELECT date FROM activity_days")
    suspend fun activityDates(): List<LocalDate>

    /** @return the new row id, or -1 if the reward key already exists. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertReward(reward: RewardLedgerEntity): Long

    @Query("SELECT * FROM reward_ledger ORDER BY earnedAt DESC, id DESC")
    fun observeRewards(): Flow<List<RewardLedgerEntity>>

    @Query("SELECT * FROM reward_ledger ORDER BY id")
    suspend fun rewards(): List<RewardLedgerEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAchievement(achievement: AchievementEntity): Long

    @Query("SELECT * FROM achievements ORDER BY earnedAt")
    fun observeAchievements(): Flow<List<AchievementEntity>>
}
