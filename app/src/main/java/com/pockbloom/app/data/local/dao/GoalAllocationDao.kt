package com.pockbloom.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.pockbloom.app.data.local.entity.GoalAllocationEntity
import kotlinx.coroutines.flow.Flow

/** Read-only until goals arrive in M4 (free balance R6.5, weekly savings R8.2, calendar R9). */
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
}
