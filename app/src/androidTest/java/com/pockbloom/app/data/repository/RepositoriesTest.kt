package com.pockbloom.app.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pockbloom.app.data.local.DefaultCategories
import com.pockbloom.app.data.local.PockBloomDatabase
import com.pockbloom.app.domain.model.MonthlyBudget
import com.pockbloom.app.domain.model.Transaction
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.repository.CategoryRemoval
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth

/** Repositories against a real (in-memory) Room database: R4.5, R4.6, R5.6, R5.7, R6.2, R6.5. */
@RunWith(AndroidJUnit4::class)
class RepositoriesTest {

    private lateinit var db: PockBloomDatabase
    private lateinit var transactions: RoomTransactionRepository
    private lateinit var categories: RoomCategoryRepository

    @Before fun setUp() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PockBloomDatabase::class.java).build()
        DefaultCategories.seedIfEmpty(db.categoryDao(), 0)
        transactions = RoomTransactionRepository(db)
        categories = RoomCategoryRepository(db, Clock.systemUTC())
    }

    @After fun tearDown() = db.close()

    private suspend fun categoryId(name: String, type: TransactionType = TransactionType.EXPENSE) =
        categories.getAll().first { it.name == name && it.type == type }.id

    private fun tx(id: String, categoryId: Long, minor: Long = 1_000, date: LocalDate = LocalDate.of(2026, 11, 5)) =
        Transaction(id, TransactionType.EXPENSE, Money(minor), "RON", categoryId, 0, date, null, 1, 1)

    @Test fun updateChangesOnlyTheTargetRow() = runTest {
        val food = categoryId("Food")
        transactions.insert(tx("a", food))
        transactions.insert(tx("b", food))
        transactions.update(tx("a", food, minor = 2_500).copy(updatedAt = 9))
        assertEquals(Money(2_500), transactions.getById("a")?.amount)
        assertEquals(9L, transactions.getById("a")?.updatedAt)
        assertEquals(Money(1_000), transactions.getById("b")?.amount)
    }

    @Test fun deleteRemovesOnlyThatRecord() = runTest {
        val food = categoryId("Food")
        transactions.insert(tx("a", food))
        transactions.insert(tx("b", food))
        assertTrue(transactions.delete("a"))
        assertNull(transactions.getById("a"))
        assertNotNull(transactions.getById("b"))
        assertEquals(false, transactions.delete("a"))
    }

    @Test fun observeAllIsNewestFirst() = runTest {
        val food = categoryId("Food")
        transactions.insert(tx("old", food, date = LocalDate.of(2025, 12, 31)))
        transactions.insert(tx("new", food, date = LocalDate.of(2026, 1, 1)))
        assertEquals(listOf("new", "old"), transactions.observeAll().first().map { it.id })
    }

    @Test fun usedCategoryIsArchivedAndKeepsItsTransactions() = runTest {
        val beauty = categoryId("Beauty")
        transactions.insert(tx("a", beauty))
        assertEquals(CategoryRemoval.ARCHIVED, categories.remove(beauty))
        assertTrue(categories.getById(beauty)!!.isArchived)
        assertEquals(beauty, transactions.getById("a")!!.categoryId)
    }

    @Test fun unusedCategoryIsDeleted() = runTest {
        val outings = categoryId("Outings")
        assertEquals(CategoryRemoval.DELETED, categories.remove(outings))
        assertNull(categories.getById(outings))
    }

    @Test fun protectedCategoriesCannotBeRemoved() = runTest {
        val other = categoryId("Other")
        val startingBalance = categoryId("Starting balance", TransactionType.INCOME)
        assertEquals(CategoryRemoval.PROTECTED, categories.remove(other))
        assertEquals(CategoryRemoval.PROTECTED, categories.remove(startingBalance))
        assertNotNull(categories.getById(other))
    }

    @Test fun budgetUpsertKeepsOneRowPerMonth() = runTest {
        val budgets = RoomBudgetRepository(db)
        budgets.setBudget(MonthlyBudget(YearMonth.of(2026, 10), Money(40_000), "RON", 1))
        budgets.setBudget(MonthlyBudget(YearMonth.of(2026, 11), Money(50_000), "RON", 1))
        budgets.setBudget(MonthlyBudget(YearMonth.of(2026, 11), Money(55_000), "RON", 2))
        val all = budgets.observeAll().first()
        assertEquals(listOf(YearMonth.of(2026, 10), YearMonth.of(2026, 11)), all.map { it.yearMonth })
        assertEquals(Money(55_000), all.last().amount)
    }

    @Test fun netSetAsideSumsAllocationsMinusWithdrawalsPerCurrency() = runTest {
        val ledger = RoomGoalLedgerRepository(db)
        assertEquals(Money.ZERO, ledger.observeNetSetAside("RON").first())
        db.openHelper.writableDatabase.apply {
            execSQL("INSERT INTO goals (id, title, targetMinor, currencyCode, imagePath, targetDate, firstCompletedAt, sortOrder, createdAt, updatedAt) VALUES ('g', 'Headphones', 20000, 'RON', NULL, NULL, NULL, 0, 0, 0)")
            execSQL("INSERT INTO goal_allocations (id, goalId, kind, amountMinor, currencyCode, occurredAt, occurredDate, reversesAllocationId, note, createdAt) VALUES ('a1', 'g', 'ALLOCATE', 10000, 'RON', 0, '2026-11-10', NULL, NULL, 0)")
            execSQL("INSERT INTO goal_allocations (id, goalId, kind, amountMinor, currencyCode, occurredAt, occurredDate, reversesAllocationId, note, createdAt) VALUES ('a2', 'g', 'WITHDRAW', 2500, 'RON', 0, '2026-11-11', NULL, NULL, 0)")
            execSQL("INSERT INTO goal_allocations (id, goalId, kind, amountMinor, currencyCode, occurredAt, occurredDate, reversesAllocationId, note, createdAt) VALUES ('a3', 'g', 'ALLOCATE', 999, 'EUR', 0, '2026-11-11', NULL, NULL, 0)")
        }
        assertEquals(Money(7_500), ledger.observeNetSetAside("RON").first())
    }
}
