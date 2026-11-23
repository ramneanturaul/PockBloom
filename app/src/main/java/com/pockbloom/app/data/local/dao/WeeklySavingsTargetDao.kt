package com.pockbloom.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.pockbloom.app.data.local.entity.WeeklySavingsTargetEntity
import kotlinx.coroutines.flow.Flow

/** The carry-forward lookup (R8.1) is done in domain code (`WeeklyTargetResolver`), so it is unit-tested. */
@Dao
interface WeeklySavingsTargetDao {

    @Upsert
    suspend fun upsert(target: WeeklySavingsTargetEntity)

    @Query("SELECT * FROM weekly_savings_targets ORDER BY weekStart")
    fun observeAll(): Flow<List<WeeklySavingsTargetEntity>>
}
