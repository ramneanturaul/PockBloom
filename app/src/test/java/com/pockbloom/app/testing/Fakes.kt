package com.pockbloom.app.testing

import com.pockbloom.app.domain.model.ActivityDay
import com.pockbloom.app.domain.model.ActivityType
import com.pockbloom.app.domain.model.AllocationKind
import com.pockbloom.app.domain.model.EarnedBadge
import com.pockbloom.app.domain.model.Reward
import com.pockbloom.app.domain.model.RewardGrant
import com.pockbloom.app.domain.repository.GamificationRepository
import com.pockbloom.app.domain.repository.RecordOutcome
import com.pockbloom.app.domain.repository.RecordsRepository
import com.pockbloom.app.domain.calculation.BudgetCalculator
import com.pockbloom.app.domain.calculation.LedgerDecision
import com.pockbloom.app.domain.calculation.LedgerError
import com.pockbloom.app.domain.calculation.LedgerState
import com.pockbloom.app.domain.model.Category
import com.pockbloom.app.domain.model.Goal
import com.pockbloom.app.domain.model.GoalAllocation
import com.pockbloom.app.domain.model.MonthlyBudget
import com.pockbloom.app.domain.model.Transaction
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.model.UserSettings
import com.pockbloom.app.domain.model.WeeklySavingsTarget
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.repository.BudgetRepository
import com.pockbloom.app.domain.repository.CategoryRemoval
import com.pockbloom.app.domain.repository.CategoryRepository
import com.pockbloom.app.domain.repository.GoalImageStore
import com.pockbloom.app.domain.repository.GoalLedgerRepository
import com.pockbloom.app.domain.repository.GoalRepository
import com.pockbloom.app.domain.repository.TransactionRepository
import com.pockbloom.app.domain.repository.UserSettingsRepository
import com.pockbloom.app.domain.repository.WeeklyTargetRepository
import com.pockbloom.app.domain.validation.CategoryRemovalDecision
import com.pockbloom.app.domain.validation.CategoryRemovalPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

/** Fixed clock: 2026-11-12 14:30 in Bucharest (matches the FINANCIAL_RULES worked example). */
fun fixedClock(date: LocalDate = LocalDate.of(2026, 11, 12), zone: ZoneId = ZoneId.of("Europe/Bucharest")): Clock =
    Clock.fixed(date.atTime(14, 30).atZone(zone).toInstant(), zone)

fun category(
    id: Long,
    type: TransactionType = TransactionType.EXPENSE,
    name: String = "Cat $id",
    systemKey: String? = null,
    archived: Boolean = false,
) = Category(id, type, name, "🍔", systemKey, archived, id.toInt(), 0, 0)

fun transaction(
    id: String,
    type: TransactionType,
    minor: Long,
    date: LocalDate,
    categoryId: Long = 1,
    currency: String = "RON",
) = Transaction(
    id = id, type = type, amount = Money(minor), currencyCode = currency, categoryId = categoryId,
    occurredAt = date.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli(), occurredDate = date,
    description = null, createdAt = 0, updatedAt = 0,
)

class FakeTransactionRepository(initial: List<Transaction> = emptyList()) : TransactionRepository {
    val items = MutableStateFlow(initial)
    override fun observeAll(): Flow<List<Transaction>> =
        items.map { list -> list.sortedWith(compareByDescending<Transaction> { it.occurredDate }.thenByDescending { it.occurredAt }) }
    override fun observeById(id: String): Flow<Transaction?> = items.map { list -> list.firstOrNull { it.id == id } }
    override suspend fun getById(id: String): Transaction? = items.value.firstOrNull { it.id == id }
    override suspend fun insert(transaction: Transaction) = items.update { it + transaction }
    override suspend fun update(transaction: Transaction) = items.update { list -> list.map { if (it.id == transaction.id) transaction else it } }
    override suspend fun delete(id: String): Boolean {
        val before = items.value.size
        items.update { list -> list.filterNot { it.id == id } }
        return items.value.size < before
    }
}

class FakeCategoryRepository(
    initial: List<Category>,
    private val transactions: FakeTransactionRepository = FakeTransactionRepository(),
) : CategoryRepository {
    val items = MutableStateFlow(initial)
    override fun observeAll(): Flow<List<Category>> = items
    override suspend fun getAll(): List<Category> = items.value
    override suspend fun getById(id: Long): Category? = items.value.firstOrNull { it.id == id }
    override suspend fun insert(category: Category): Long {
        val id = (items.value.maxOfOrNull { it.id } ?: 0) + 1
        items.update { it + category.copy(id = id) }
        return id
    }
    override suspend fun update(category: Category) = items.update { list -> list.map { if (it.id == category.id) category else it } }
    override suspend fun remove(id: Long): CategoryRemoval {
        val c = getById(id) ?: return CategoryRemoval.NOT_FOUND
        val count = transactions.items.value.count { it.categoryId == id }
        return when (CategoryRemovalPolicy.decide(c, count)) {
            CategoryRemovalDecision.REFUSE_PROTECTED -> CategoryRemoval.PROTECTED
            CategoryRemovalDecision.ARCHIVE -> { update(c.copy(isArchived = true)); CategoryRemoval.ARCHIVED }
            CategoryRemovalDecision.DELETE -> { items.update { list -> list.filterNot { it.id == id } }; CategoryRemoval.DELETED }
        }
    }
}

class FakeBudgetRepository(initial: List<MonthlyBudget> = emptyList()) : BudgetRepository {
    val items = MutableStateFlow(initial)
    override fun observeAll(): Flow<List<MonthlyBudget>> = items
    override suspend fun setBudget(budget: MonthlyBudget) =
        items.update { list -> list.filterNot { it.yearMonth == budget.yearMonth } + budget }
}

/**
 * [net] is an extra amount for tests that only need A_all; real rows go into [allocations] and are
 * added on top, so A_all always matches the ledger.
 */
class FakeGoalLedgerRepository(
    var net: MutableStateFlow<Money> = MutableStateFlow(Money.ZERO),
    val allocations: MutableStateFlow<List<GoalAllocation>> = MutableStateFlow(emptyList()),
) : GoalLedgerRepository {
    override fun observeNetSetAside(currencyCode: String): Flow<Money> = combine(net, allocations) { n, rows ->
        rows.filter { it.currencyCode == currencyCode }.fold(n) { acc, r -> acc + r.signedAmount }
    }
    override fun observeAllocations(): Flow<List<GoalAllocation>> = allocations
}

/** In-memory goals sharing the ledger and transactions of the other fakes. Ledger writes are serialized like Room's. */
class FakeGoalRepository(
    private val ledger: FakeGoalLedgerRepository,
    private val transactions: FakeTransactionRepository,
    initial: List<Goal> = emptyList(),
) : GoalRepository {
    val items = MutableStateFlow(initial)
    private val lock = Mutex()

    override fun observeAll(): Flow<List<Goal>> = items.map { list -> list.sortedWith(compareBy<Goal> { it.sortOrder }.thenBy { it.createdAt }) }
    override fun observeById(id: String): Flow<Goal?> = items.map { list -> list.firstOrNull { it.id == id } }
    override suspend fun getById(id: String): Goal? = items.value.firstOrNull { it.id == id }
    override suspend fun insert(goal: Goal) = items.update { it + goal }
    override suspend fun update(goal: Goal) = items.update { list -> list.map { if (it.id == goal.id) goal else it } }
    override suspend fun nextSortOrder(): Int = (items.value.maxOfOrNull { it.sortOrder } ?: -1) + 1
    override suspend fun delete(id: String): Boolean {
        val existed = items.value.any { it.id == id }
        items.update { list -> list.filterNot { it.id == id } }
        ledger.allocations.update { rows -> rows.filterNot { it.goalId == id } } // ON DELETE CASCADE
        return existed
    }

    override suspend fun appendToLedger(
        goalId: String,
        activeCurrency: String,
        decide: (LedgerState) -> LedgerDecision,
    ): LedgerDecision = lock.withLock {
        val goal = getById(goalId) ?: return LedgerDecision.Reject(LedgerError.GOAL_NOT_FOUND)
        val rows = ledger.allocations.value
        val state = LedgerState(
            goal = goal,
            goalEntries = rows.filter { it.goalId == goalId },
            trackedBalance = BudgetCalculator.trackedBalance(transactions.items.value, activeCurrency),
            netSetAside = rows.filter { it.currencyCode == activeCurrency }.fold(Money.ZERO) { acc, r -> acc + r.signedAmount },
            activeCurrency = activeCurrency,
        )
        val decision = decide(state)
        if (decision is LedgerDecision.Accept) {
            ledger.allocations.update { it + decision.entry }
            decision.completedAt?.let { at -> items.update { list -> list.map { if (it.id == goalId && it.firstCompletedAt == null) it.copy(firstCompletedAt = at) else it } } }
        }
        decision
    }
}

class FakeGoalImageStore : GoalImageStore {
    val deleted = mutableListOf<String>()
    var nextImport: String? = "goal_images/new.jpg"
    override suspend fun import(sourceUri: String): String? = nextImport
    override fun delete(path: String) {
        deleted += path
    }
}

fun goal(
    id: String,
    targetMinor: Long,
    title: String = "Goal $id",
    currency: String = "RON",
    imagePath: String? = null,
    sortOrder: Int = 0,
    firstCompletedAt: Long? = null,
) = Goal(id, title, Money(targetMinor), currency, imagePath, null, firstCompletedAt, sortOrder, 0, 0)

fun allocation(
    id: String,
    kind: AllocationKind,
    minor: Long,
    date: LocalDate,
    currency: String = "RON",
    goalId: String = "g1",
) = GoalAllocation(
    id = id, goalId = goalId, kind = kind, amount = Money(minor), currencyCode = currency,
    occurredAt = date.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli(), occurredDate = date,
    reversesAllocationId = null, note = null, createdAt = 0,
)

fun weeklyTarget(weekStart: LocalDate, minor: Long, currency: String = "RON") =
    WeeklySavingsTarget(weekStart, Money(minor), currency, 0)

class FakeWeeklyTargetRepository(initial: List<WeeklySavingsTarget> = emptyList()) : WeeklyTargetRepository {
    val items = MutableStateFlow(initial)
    override fun observeAll(): Flow<List<WeeklySavingsTarget>> = items
    override suspend fun setTarget(target: WeeklySavingsTarget) =
        items.update { list -> list.filterNot { it.weekStart == target.weekStart } + target }
}

class FakeUserSettingsRepository(initial: UserSettings = UserSettings()) : UserSettingsRepository {
    val state = MutableStateFlow(initial)
    override val settings: Flow<UserSettings> = state
    override suspend fun setLastCategory(type: TransactionType, categoryId: Long) = state.update {
        when (type) {
            TransactionType.EXPENSE -> it.copy(lastExpenseCategoryId = categoryId)
            TransactionType.INCOME -> it.copy(lastIncomeCategoryId = categoryId)
        }
    }
    override suspend fun setNickname(nickname: String) = state.update { it.copy(nickname = nickname.trim()) }
    override suspend fun setActiveCurrency(currency: SupportedCurrency) = state.update { it.copy(activeCurrency = currency) }
    override suspend fun setOnboardingCompleted(completed: Boolean) = state.update { it.copy(onboardingCompleted = completed) }
}

/** In-memory streaks, rewards and badges with the same insert-or-ignore behavior as Room (R10.2, R10.9). */
class FakeGamificationRepository : GamificationRepository {
    val days = MutableStateFlow<Map<LocalDate, ActivityType>>(emptyMap())
    val rewards = MutableStateFlow<List<Reward>>(emptyList())
    val badges = MutableStateFlow<List<EarnedBadge>>(emptyList())

    /** When true, every write throws, to prove gamification can't break a financial write. */
    var failing = false
    private val lock = Mutex()

    override fun observeActivityDays(): Flow<List<LocalDate>> = days.map { it.keys.sorted() }
    override fun observeRewards(): Flow<List<Reward>> = rewards.map { it.sortedByDescending { r -> r.earnedAt } }
    override fun observeBadges(): Flow<List<EarnedBadge>> = badges

    override suspend fun record(
        activity: ActivityDay?,
        now: Long,
        grants: (days: Set<LocalDate>) -> List<RewardGrant>,
    ): RecordOutcome = lock.withLock {
        if (failing) error("Simulated database failure")
        val isNew = activity != null && activity.date !in days.value
        if (isNew) days.update { it + (activity!!.date to activity.firstActivityType) }
        val granted = grants(days.value.keys).filter { grant ->
            val inserted = rewards.value.none { it.key == grant.key }
            if (inserted) rewards.update { it + Reward(grant.key, grant.coins, now) }
            grant.badge?.let { b -> if (badges.value.none { it.badge == b }) badges.update { it + EarnedBadge(b, now) } }
            inserted
        }
        RecordOutcome(isNew, granted)
    }

    val coins: Long get() = rewards.value.sumOf { it.coins.toLong() }
    fun keys(): List<String> = rewards.value.map { it.key }
}

/** R11.4 over the other fakes. */
class FakeRecordsRepository(
    private val transactions: FakeTransactionRepository,
    private val goals: FakeGoalRepository? = null,
    private val budgets: FakeBudgetRepository? = null,
    private val targets: FakeWeeklyTargetRepository? = null,
) : RecordsRepository {
    override suspend fun hasFinancialRecords(): Boolean =
        transactions.items.value.isNotEmpty() || goals?.items?.value.orEmpty().isNotEmpty() ||
            budgets?.items?.value.orEmpty().isNotEmpty() || targets?.items?.value.orEmpty().isNotEmpty()
}
