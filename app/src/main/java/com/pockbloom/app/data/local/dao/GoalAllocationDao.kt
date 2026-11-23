package com.pockbloom.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Read-only in M2 (needed for the free balance, R6.5). Writes arrive with goals in M4. */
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
}
