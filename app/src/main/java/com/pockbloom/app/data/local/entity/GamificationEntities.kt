package com.pockbloom.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.pockbloom.app.domain.model.ActivityType
import java.time.LocalDate

/** DATA_MODEL: `activity_days`. One row per qualifying local date (FINANCIAL_RULES R10.2). */
@Entity(tableName = "activity_days")
data class ActivityDayEntity(
    @PrimaryKey val date: LocalDate,
    val firstActivityType: ActivityType,
    val createdAt: Long,
)

/** DATA_MODEL: `reward_ledger`. The unique key prevents duplicate rewards (R10.9). */
@Entity(
    tableName = "reward_ledger",
    indices = [Index(value = ["rewardKey"], unique = true)],
)
data class RewardLedgerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rewardKey: String,
    val coins: Int,
    val earnedAt: Long,
)

/** DATA_MODEL: `achievements`. Each badge is earned once (R10.10). */
@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val badgeId: String,
    val earnedAt: Long,
)
