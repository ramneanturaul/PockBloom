package com.pockbloom.app.data.repository

import androidx.room.withTransaction
import com.pockbloom.app.data.local.PockBloomDatabase
import com.pockbloom.app.domain.calculation.LedgerDecision
import com.pockbloom.app.domain.calculation.LedgerError
import com.pockbloom.app.domain.calculation.LedgerState
import com.pockbloom.app.data.local.entity.AchievementEntity
import com.pockbloom.app.data.local.entity.ActivityDayEntity
import com.pockbloom.app.data.local.entity.RewardLedgerEntity
import com.pockbloom.app.domain.model.ActivityDay
import com.pockbloom.app.domain.model.Badge
import com.pockbloom.app.domain.model.Category
import com.pockbloom.app.domain.model.EarnedBadge
import com.pockbloom.app.domain.model.Reward
import com.pockbloom.app.domain.model.RewardGrant
import com.pockbloom.app.domain.model.Goal
import com.pockbloom.app.domain.model.GoalAllocation
import com.pockbloom.app.domain.model.MonthlyBudget
import com.pockbloom.app.domain.model.Transaction
import com.pockbloom.app.domain.model.WeeklySavingsTarget
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.repository.BudgetRepository
import com.pockbloom.app.domain.repository.CategoryRemoval
import com.pockbloom.app.domain.repository.CategoryRepository
import com.pockbloom.app.domain.repository.GamificationRepository
import com.pockbloom.app.domain.repository.RecordOutcome
import com.pockbloom.app.domain.repository.RecordsRepository
import com.pockbloom.app.domain.repository.GoalLedgerRepository
import com.pockbloom.app.domain.repository.GoalRepository
import com.pockbloom.app.domain.repository.TransactionRepository
import com.pockbloom.app.domain.repository.WeeklyTargetRepository
import com.pockbloom.app.domain.validation.CategoryRemovalDecision
import com.pockbloom.app.domain.validation.CategoryRemovalPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate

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

class RoomGoalRepository(private val db: PockBloomDatabase) : GoalRepository {
    private val dao = db.goalDao()
    private val ledger = db.goalAllocationDao()

    override fun observeAll(): Flow<List<Goal>> = dao.observeAll().map { list -> list.map { it.toDomain() } }
    override fun observeById(id: String): Flow<Goal?> = dao.observeById(id).map { it?.toDomain() }
    override suspend fun getById(id: String): Goal? = dao.getById(id)?.toDomain()
    override suspend fun insert(goal: Goal) = dao.insert(goal.toEntity())
    override suspend fun update(goal: Goal) {
        dao.update(goal.toEntity())
    }
    override suspend fun nextSortOrder(): Int = dao.maxSortOrder() + 1
    override suspend fun delete(id: String): Boolean = dao.deleteById(id) > 0

    /**
     * Read, decide and write in one SQLite transaction (R7.3). Room runs `withTransaction` blocks one at a
     * time, so a second tap sees the first tap's row and is checked against the reduced free balance.
     */
    override suspend fun appendToLedger(
        goalId: String,
        activeCurrency: String,
        decide: (LedgerState) -> LedgerDecision,
    ): LedgerDecision = db.withTransaction {
        val goal = dao.getById(goalId)?.toDomain() ?: return@withTransaction LedgerDecision.Reject(LedgerError.GOAL_NOT_FOUND)
        val state = LedgerState(
            goal = goal,
            goalEntries = ledger.getByGoal(goalId).map { it.toDomain() },
            trackedBalance = Money(db.transactionDao().trackedBalance(activeCurrency)),
            netSetAside = Money(ledger.netSetAside(activeCurrency)),
            activeCurrency = activeCurrency,
        )
        val decision = decide(state)
        if (decision is LedgerDecision.Accept) {
            ledger.insert(decision.entry.toEntity())
            decision.completedAt?.let { dao.markFirstCompleted(goalId, it) }
        }
        decision
    }
}

class RoomGamificationRepository(private val db: PockBloomDatabase) : GamificationRepository {
    private val dao = db.gamificationDao()

    override fun observeActivityDays(): Flow<List<LocalDate>> = dao.observeActivityDates()

    override fun observeRewards(): Flow<List<Reward>> =
        dao.observeRewards().map { list -> list.map { Reward(it.rewardKey, it.coins, it.earnedAt) } }

    /** Unknown badge ids (none in V1) are skipped rather than crashing the screen. */
    override fun observeBadges(): Flow<List<EarnedBadge>> =
        dao.observeAchievements().map { list -> list.mapNotNull { e -> Badge.fromId(e.badgeId)?.let { EarnedBadge(it, e.earnedAt) } } }

    override suspend fun record(
        activity: ActivityDay?,
        now: Long,
        grants: (days: Set<LocalDate>) -> List<RewardGrant>,
    ): RecordOutcome = db.withTransaction {
        val isNewDay = activity != null &&
            dao.insertActivityDay(ActivityDayEntity(activity.date, activity.firstActivityType, now)) != -1L
        val granted = grants(dao.activityDates().toSet()).filter { grant ->
            val inserted = dao.insertReward(RewardLedgerEntity(rewardKey = grant.key, coins = grant.coins, earnedAt = now)) != -1L
            grant.badge?.let { dao.insertAchievement(AchievementEntity(it.id, now)) }
            inserted
        }
        RecordOutcome(isNewDay, granted)
    }
}

class RoomRecordsRepository(db: PockBloomDatabase) : RecordsRepository {
    private val dao = db.recordsDao()
    override suspend fun hasFinancialRecords(): Boolean = dao.financialRecordCount() > 0
}
