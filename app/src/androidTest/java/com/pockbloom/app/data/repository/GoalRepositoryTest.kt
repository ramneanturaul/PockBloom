package com.pockbloom.app.data.repository

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pockbloom.app.data.local.DefaultCategories
import com.pockbloom.app.data.local.PockBloomDatabase
import com.pockbloom.app.domain.calculation.LedgerError
import com.pockbloom.app.domain.model.AllocationKind
import com.pockbloom.app.domain.model.GoalAllocation
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.repository.GoalImageStore
import com.pockbloom.app.domain.repository.UserSettingsRepository
import com.pockbloom.app.domain.model.UserSettings
import com.pockbloom.app.domain.usecase.DeleteGoalUseCase
import com.pockbloom.app.domain.usecase.GoalMoneyResult
import com.pockbloom.app.domain.usecase.GoalMoneyUseCase
import com.pockbloom.app.domain.usecase.ObserveGoalsUseCase
import com.pockbloom.app.domain.usecase.SaveGoalResult
import com.pockbloom.app.domain.usecase.SaveGoalUseCase
import com.pockbloom.app.domain.validation.GoalInput
import com.pockbloom.app.domain.validation.TransactionInput
import com.pockbloom.app.domain.usecase.SaveTransactionUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random

/** Goals and the ledger on a real Room database (TEST_PLAN §3, FINANCIAL_RULES R7). */
@RunWith(AndroidJUnit4::class)
class GoalRepositoryTest {

    private lateinit var db: PockBloomDatabase
    private lateinit var goals: RoomGoalRepository
    private lateinit var ledger: RoomGoalLedgerRepository
    private lateinit var transactions: RoomTransactionRepository
    private lateinit var saveGoal: SaveGoalUseCase
    private lateinit var money: GoalMoneyUseCase
    private lateinit var saveTransaction: SaveTransactionUseCase
    private lateinit var observe: ObserveGoalsUseCase
    private val today = LocalDate.of(2026, 11, 12)
    private val zone = ZoneId.of("Europe/Bucharest")
    private val clock = Clock.fixed(today.atTime(14, 30).atZone(zone).toInstant(), zone)

    private val settings = object : UserSettingsRepository {
        override val settings = MutableStateFlow(UserSettings())
        override suspend fun setLastCategory(type: TransactionType, categoryId: Long) = Unit
        override suspend fun setNickname(nickname: String) = Unit
        override suspend fun setActiveCurrency(currency: com.pockbloom.app.domain.money.SupportedCurrency) = Unit
        override suspend fun setOnboardingCompleted(completed: Boolean) = Unit
    }
    private val noImages = object : GoalImageStore {
        override suspend fun import(sourceUri: String): String? = null
        override fun delete(path: String) = Unit
    }

    @Before fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PockBloomDatabase::class.java).build()
        DefaultCategories.seedIfEmpty(db.categoryDao(), 0)
        goals = RoomGoalRepository(db)
        ledger = RoomGoalLedgerRepository(db)
        transactions = RoomTransactionRepository(db)
        val categories = RoomCategoryRepository(db, clock)
        saveGoal = SaveGoalUseCase(goals, ledger, noImages, settings, clock)
        money = GoalMoneyUseCase(goals, settings, clock)
        saveTransaction = SaveTransactionUseCase(transactions, categories, settings, clock)
        observe = ObserveGoalsUseCase(goals, ledger, transactions, settings)
    }

    @After fun tearDown() = db.close()

    private suspend fun categoryId(type: TransactionType) =
        db.categoryDao().getAll().first { it.type == type && it.name == if (type == TransactionType.INCOME) "Allowance" else "Food" }.id

    private suspend fun income(amount: String) =
        saveTransaction(TransactionType.INCOME, TransactionInput(amount, categoryId(TransactionType.INCOME), today, ""))

    private suspend fun expense(amount: String) =
        saveTransaction(TransactionType.EXPENSE, TransactionInput(amount, categoryId(TransactionType.EXPENSE), today, ""))

    private suspend fun goal(target: String = "200") = (saveGoal(null, GoalInput("Headphones", target, null), null) as SaveGoalResult.Saved).goalId

    @Test fun goalIsStoredAndEdited() = runBlocking {
        val id = goal()
        assertEquals(Money(20_000), goals.getById(id)!!.target)
        saveGoal(id, GoalInput("New headphones", "250", today.plusDays(30)), null)
        val g = goals.observeById(id).first()!!
        assertEquals("New headphones", g.title)
        assertEquals(today.plusDays(30), g.targetDate)
        assertEquals(1, goals.observeAll().first().size)
    }

    @Test fun allocationIsCheckedAndInsertedInOneTransaction() = runBlocking {
        income("350")
        val id = goal()
        assertEquals(GoalMoneyResult.Done(Money(10_000)), money.allocate(id, "100", null))
        assertEquals(GoalMoneyResult.Refused(LedgerError.MORE_THAN_REMAINING), money.allocate(id, "100.01", null))
        assertEquals(Money(10_000), ledger.observeNetSetAside("RON").first())
        assertEquals(Money(25_000), observe.board().first().freeBalance)
    }

    /** TEST_PLAN §3: two quick taps can't both pass the free-balance check (R7.3). */
    @Test fun twoConcurrentAllocationsCannotBothExceedTheFreeBalance() = runBlocking {
        income("100")
        val a = goal("1000")
        val b = goal("1000")
        repeat(5) { round ->
            val results = listOf(a, b).map { id -> async(Dispatchers.IO) { money.allocate(id, "60", "round $round") } }.awaitAll()
            if (round == 0) {
                assertEquals(1, results.count { it is GoalMoneyResult.Done })
                assertEquals(1, results.count { it == GoalMoneyResult.Refused(LedgerError.MORE_THAN_FREE_BALANCE) })
            }
            val board = observe.board().first()
            assertFalse("free balance never goes below zero", board.freeBalance.isNegative)
        }
        assertEquals(Money(6_000), ledger.observeNetSetAside("RON").first())
    }

    @Test fun firstCompletionIsRecordedOnce() = runBlocking {
        income("500")
        val id = goal("100")
        money.allocate(id, "100", null)
        val first = goals.getById(id)!!.firstCompletedAt
        assertNotNull(first)
        assertEquals(0, db.goalDao().markFirstCompleted(id, first!! + 1)) // already set: no change
        assertEquals(first, goals.getById(id)!!.firstCompletedAt)
    }

    @Test fun reversalIsLinkedAndUniqueInTheDatabase() = runBlocking {
        income("500")
        val id = goal()
        money.allocate(id, "50", null)
        val original = ledger.observeAllocations().first().single()
        assertTrue(money.reverse(id, original.id) is GoalMoneyResult.Done)
        val reversal = ledger.observeAllocations().first().last()
        assertEquals(original.id, reversal.reversesAllocationId)
        assertEquals(AllocationKind.WITHDRAW, reversal.kind)

        // The unique index refuses a second reversal even if the rules were bypassed.
        val duplicate = GoalAllocation("dup", id, AllocationKind.WITHDRAW, Money(5_000), "RON", 0, today, original.id, null, 0)
        val failed = runCatching { withContext(Dispatchers.IO) { db.goalAllocationDao().insert(duplicate.toEntity()) } }
        assertTrue(failed.exceptionOrNull() is SQLiteConstraintException)
    }

    /** R7.10: ON DELETE CASCADE removes the history and the money returns to F. */
    @Test fun deletingAGoalDeletesItsHistory() = runBlocking {
        income("300")
        val id = goal()
        money.allocate(id, "120", null)
        assertTrue(DeleteGoalUseCase(goals, noImages)(id))
        assertTrue(ledger.observeAllocations().first().isEmpty())
        assertEquals(Money(30_000), observe.board().first().freeBalance)
    }

    /** R7.6 on the real database: F + Σ saved = T after a fixed-seed random sequence. */
    @Test fun moneyIsConservedOnTheRealDatabase() = runBlocking {
        val random = Random(42)
        val ids = mutableListOf<String>()
        fun amount() = "${random.nextInt(1, 200)}.${random.nextInt(0, 100).toString().padStart(2, '0')}"
        repeat(150) { step ->
            when (random.nextInt(10)) {
                0, 1 -> income(amount())
                2 -> expense(amount())
                3 -> ids += goal("${random.nextInt(50, 600)}")
                4, 5, 6 -> ids.randomOrNull(random)?.let { money.allocate(it, amount(), null) }
                7 -> ids.randomOrNull(random)?.let { money.withdraw(it, amount(), null) }
                8 -> ids.randomOrNull(random)?.let { g ->
                    ledger.observeAllocations().first().filter { it.goalId == g }.randomOrNull(random)?.let { money.reverse(g, it.id) }
                }
                9 -> ids.randomOrNull(random)?.let { g -> ids -= g; DeleteGoalUseCase(goals, noImages)(g) }
            }
            val board = observe.board().first()
            val tracked = Money(db.transactionDao().trackedBalance("RON"))
            val saved = board.goals.fold(Money.ZERO) { acc, p -> acc + p.saved }
            assertEquals("step $step", tracked, board.freeBalance + saved)
            board.goals.forEach { assertFalse("step $step", it.saved.isNegative) }
        }
    }
}
