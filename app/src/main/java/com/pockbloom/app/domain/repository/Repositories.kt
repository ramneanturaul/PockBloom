package com.pockbloom.app.domain.repository

import com.pockbloom.app.domain.model.Category
import com.pockbloom.app.domain.model.GoalAllocation
import com.pockbloom.app.domain.model.MonthlyBudget
import com.pockbloom.app.domain.model.Transaction
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.model.UserSettings
import com.pockbloom.app.domain.model.WeeklySavingsTarget
import com.pockbloom.app.domain.money.Money
import kotlinx.coroutines.flow.Flow

/** Repository interfaces. Implementations live in `data/repository` (ARCHITECTURE §2). */
interface TransactionRepository {
    /** All transactions, newest first (by local date, then instant). */
    fun observeAll(): Flow<List<Transaction>>
    fun observeById(id: String): Flow<Transaction?>
    suspend fun getById(id: String): Transaction?
    suspend fun insert(transaction: Transaction)
    suspend fun update(transaction: Transaction)

    /** R4.6: removes only this record. @return false if it no longer existed. */
    suspend fun delete(id: String): Boolean
}

/** What happened when the user removed a category (R5.6, R5.7). */
enum class CategoryRemoval { DELETED, ARCHIVED, PROTECTED, NOT_FOUND }

interface CategoryRepository {
    /** Every category, archived ones included, ordered by type and sort order. */
    fun observeAll(): Flow<List<Category>>
    suspend fun getAll(): List<Category>
    suspend fun getById(id: Long): Category?
    suspend fun insert(category: Category): Long
    suspend fun update(category: Category)

    /** Deletes an unused category or archives a used one, atomically (R5.6). */
    suspend fun remove(id: Long): CategoryRemoval
}

interface BudgetRepository {
    fun observeAll(): Flow<List<MonthlyBudget>>

    /** Writes the budget of one month (insert or replace). */
    suspend fun setBudget(budget: MonthlyBudget)
}

/** Weekly savings targets, one row per week (R8.1). Carry-forward is resolved in domain code. */
interface WeeklyTargetRepository {
    fun observeAll(): Flow<List<WeeklySavingsTarget>>

    /** Writes the target of one week (insert or replace). */
    suspend fun setTarget(target: WeeklySavingsTarget)
}

/** The goal ledger, read-only until goals arrive in M4. */
interface GoalLedgerRepository {
    /** Net amount set aside into goals (allocations − withdrawals), A_all in R6. */
    fun observeNetSetAside(currencyCode: String): Flow<Money>

    /** Every allocation and withdrawal, in all currencies (R8.2, R9 "Saved"). */
    fun observeAllocations(): Flow<List<GoalAllocation>>
}

interface UserSettingsRepository {
    val settings: Flow<UserSettings>

    /** R4.4: remember the last used category per type. */
    suspend fun setLastCategory(type: TransactionType, categoryId: Long)
}
