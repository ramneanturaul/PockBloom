package com.pockbloom.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.pockbloom.app.data.local.entity.MonthlyBudgetEntity
import kotlinx.coroutines.flow.Flow

/** The carry-forward lookup (R6.2) is done in domain code (`BudgetResolver`), so it is unit-tested. */
@Dao
interface MonthlyBudgetDao {

    @Upsert
    suspend fun upsert(budget: MonthlyBudgetEntity)

    @Query("SELECT * FROM monthly_budgets ORDER BY yearMonth")
    fun observeAll(): Flow<List<MonthlyBudgetEntity>>
}
