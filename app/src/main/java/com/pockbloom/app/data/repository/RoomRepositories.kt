package com.pockbloom.app.data.repository

import androidx.room.withTransaction
import com.pockbloom.app.data.local.PockBloomDatabase
import com.pockbloom.app.domain.model.Category
import com.pockbloom.app.domain.model.GoalAllocation
import com.pockbloom.app.domain.model.MonthlyBudget
import com.pockbloom.app.domain.model.Transaction
import com.pockbloom.app.domain.model.WeeklySavingsTarget
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.repository.BudgetRepository
import com.pockbloom.app.domain.repository.CategoryRemoval
import com.pockbloom.app.domain.repository.CategoryRepository
import com.pockbloom.app.domain.repository.GoalLedgerRepository
import com.pockbloom.app.domain.repository.TransactionRepository
import com.pockbloom.app.domain.repository.WeeklyTargetRepository
import com.pockbloom.app.domain.validation.CategoryRemovalDecision
import com.pockbloom.app.domain.validation.CategoryRemovalPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock

class RoomTransactionRepository(private val db: PockBloomDatabase) : TransactionRepository {
    private val dao = db.transactionDao()

    override fun observeAll(): Flow<List<Transaction>> = dao.observeAll().map { list -> list.map { it.toDomain() } }
    override fun observeById(id: String): Flow<Transaction?> = dao.observeById(id).map { it?.toDomain() }
    override suspend fun getById(id: String): Transaction? = dao.getById(id)?.toDomain()
    override suspend fun insert(transaction: Transaction) = dao.insert(transaction.toEntity())
    override suspend fun update(transaction: Transaction) {
        dao.update(transaction.toEntity())
    }
    override suspend fun delete(id: String): Boolean = dao.deleteById(id) > 0
}

class RoomCategoryRepository(
    private val db: PockBloomDatabase,
    private val clock: Clock,
) : CategoryRepository {
    private val dao = db.categoryDao()

    override fun observeAll(): Flow<List<Category>> = dao.observeAll().map { list -> list.map { it.toDomain() } }
    override suspend fun getAll(): List<Category> = dao.getAll().map { it.toDomain() }
    override suspend fun getById(id: Long): Category? = dao.getById(id)?.toDomain()
    override suspend fun insert(category: Category): Long = dao.insert(category.toEntity().copy(id = 0))
    override suspend fun update(category: Category) {
        dao.update(category.toEntity())
    }

    /** The count and the delete/archive run in one database transaction (R5.6). */
    override suspend fun remove(id: Long): CategoryRemoval = db.withTransaction {
        val category = dao.getById(id)?.toDomain() ?: return@withTransaction CategoryRemoval.NOT_FOUND
        when (CategoryRemovalPolicy.decide(category, db.transactionDao().countByCategory(id))) {
            CategoryRemovalDecision.REFUSE_PROTECTED -> CategoryRemoval.PROTECTED
            CategoryRemovalDecision.ARCHIVE -> {
                dao.archive(id, clock.millis())
                CategoryRemoval.ARCHIVED
            }
            CategoryRemovalDecision.DELETE -> {
                dao.deleteById(id)
                CategoryRemoval.DELETED
            }
        }
    }
}

class RoomBudgetRepository(db: PockBloomDatabase) : BudgetRepository {
    private val dao = db.monthlyBudgetDao()

    override fun observeAll(): Flow<List<MonthlyBudget>> = dao.observeAll().map { list -> list.map { it.toDomain() } }
    override suspend fun setBudget(budget: MonthlyBudget) = dao.upsert(budget.toEntity())
}

class RoomGoalLedgerRepository(db: PockBloomDatabase) : GoalLedgerRepository {
    private val dao = db.goalAllocationDao()

    override fun observeNetSetAside(currencyCode: String): Flow<Money> =
        dao.observeNetSetAside(currencyCode).map { Money(it) }

    override fun observeAllocations(): Flow<List<GoalAllocation>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }
}

class RoomWeeklyTargetRepository(db: PockBloomDatabase) : WeeklyTargetRepository {
    private val dao = db.weeklySavingsTargetDao()

    override fun observeAll(): Flow<List<WeeklySavingsTarget>> = dao.observeAll().map { list -> list.map { it.toDomain() } }
    override suspend fun setTarget(target: WeeklySavingsTarget) = dao.upsert(target.toEntity())
}
