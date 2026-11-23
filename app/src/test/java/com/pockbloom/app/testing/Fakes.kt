package com.pockbloom.app.testing

import com.pockbloom.app.domain.model.AllocationKind
import com.pockbloom.app.domain.model.Category
import com.pockbloom.app.domain.model.GoalAllocation
import com.pockbloom.app.domain.model.MonthlyBudget
import com.pockbloom.app.domain.model.Transaction
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.model.UserSettings
import com.pockbloom.app.domain.model.WeeklySavingsTarget
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.repository.BudgetRepository
import com.pockbloom.app.domain.repository.CategoryRemoval
import com.pockbloom.app.domain.repository.CategoryRepository
import com.pockbloom.app.domain.repository.GoalLedgerRepository
import com.pockbloom.app.domain.repository.TransactionRepository
import com.pockbloom.app.domain.repository.UserSettingsRepository
import com.pockbloom.app.domain.repository.WeeklyTargetRepository
import com.pockbloom.app.domain.validation.CategoryRemovalDecision
import com.pockbloom.app.domain.validation.CategoryRemovalPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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

class FakeGoalLedgerRepository(
    var net: MutableStateFlow<Money> = MutableStateFlow(Money.ZERO),
    val allocations: MutableStateFlow<List<GoalAllocation>> = MutableStateFlow(emptyList()),
) : GoalLedgerRepository {
    override fun observeNetSetAside(currencyCode: String): Flow<Money> = net
    override fun observeAllocations(): Flow<List<GoalAllocation>> = allocations
}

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
}
