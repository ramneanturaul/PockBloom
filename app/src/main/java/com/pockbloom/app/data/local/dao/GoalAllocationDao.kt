package com.pockbloom.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.pockbloom.app.data.local.entity.GoalAllocationEntity
import kotlinx.coroutines.flow.Flow

/**
 * The append-only goal ledger (R7.3–R7.6). Rows are only inserted, never updated; they are deleted
 * only together with their goal. Writes go through `RoomGoalRepository.appendToLedger`.
 */
@Dao
interface GoalAllocationDao {

    /** A_all for one currency: allocations − withdrawals, in minor units. */
    @Query(
        """
        SELECT COALESCE(SUM(CASE kind WHEN 'ALLOCATE' THEN amountMinor ELSE -amountMinor END), 0)
        FROM goal_allocations WHERE currencyCode = :currencyCode
        """,
    )
    fun observeNetSetAside(currencyCode: String): Flow<Long>

    /** Every ledger row, in date order (weekly savings R8.2, calendar "Saved" R9). */
    @Query("SELECT * FROM goal_allocations ORDER BY occurredDate, occurredAt")
    fun observeAll(): Flow<List<GoalAllocationEntity>>

    @Insert
    suspend fun insert(allocation: GoalAllocationEntity)

    @Query("SELECT * FROM goal_allocations WHERE goalId = :goalId ORDER BY occurredAt, createdAt")
    suspend fun getByGoal(goalId: String): List<GoalAllocationEntity>

    /** A_all for one currency, read inside the allocation transaction (R7.3). */
    @Query(
        """
        SELECT COALESCE(SUM(CASE kind WHEN 'ALLOCATE' THEN amountMinor ELSE -amountMinor END), 0)
        FROM goal_allocations WHERE currencyCode = :currencyCode
        """,
    )
    suspend fun netSetAside(currencyCode: String): Long
}
