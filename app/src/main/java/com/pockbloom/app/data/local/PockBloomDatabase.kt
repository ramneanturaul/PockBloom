package com.pockbloom.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.pockbloom.app.data.local.dao.CategoryDao
import com.pockbloom.app.data.local.dao.GamificationDao
import com.pockbloom.app.data.local.dao.GoalAllocationDao
import com.pockbloom.app.data.local.dao.GoalDao
import com.pockbloom.app.data.local.dao.MonthlyBudgetDao
import com.pockbloom.app.data.local.dao.RecordsDao
import com.pockbloom.app.data.local.dao.TransactionDao
import com.pockbloom.app.data.local.dao.WeeklySavingsTargetDao
import com.pockbloom.app.data.local.entity.AchievementEntity
import com.pockbloom.app.data.local.entity.ActivityDayEntity
import com.pockbloom.app.data.local.entity.CategoryEntity
import com.pockbloom.app.data.local.entity.GoalAllocationEntity
import com.pockbloom.app.data.local.entity.GoalEntity
import com.pockbloom.app.data.local.entity.MonthlyBudgetEntity
import com.pockbloom.app.data.local.entity.RewardLedgerEntity
import com.pockbloom.app.data.local.entity.TransactionEntity
import com.pockbloom.app.data.local.entity.WeeklySavingsTargetEntity

/**
 * The single Room database. Schema v1 contains every V1 table from docs/DATA_MODEL.md.
 * Schema JSON is exported to app/schemas. Destructive migration is never enabled.
 */
@Database(
    entities = [
        CategoryEntity::class,
        TransactionEntity::class,
        MonthlyBudgetEntity::class,
        WeeklySavingsTargetEntity::class,
        GoalEntity::class,
        GoalAllocationEntity::class,
        ActivityDayEntity::class,
        RewardLedgerEntity::class,
        AchievementEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class PockBloomDatabase : RoomDatabase() {

    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun monthlyBudgetDao(): MonthlyBudgetDao
    abstract fun goalDao(): GoalDao
    abstract fun goalAllocationDao(): GoalAllocationDao
    abstract fun weeklySavingsTargetDao(): WeeklySavingsTargetDao
    abstract fun gamificationDao(): GamificationDao
    abstract fun recordsDao(): RecordsDao

    companion object {
        const val FILE_NAME = "pockbloom.db"
        const val DEMO_FILE_NAME = "pockbloom_demo.db"

        fun build(context: Context, fileName: String = FILE_NAME): PockBloomDatabase =
            Room.databaseBuilder(context.applicationContext, PockBloomDatabase::class.java, fileName)
                .build()
    }
}
