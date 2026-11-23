package com.pockbloom.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pockbloom.app.data.local.entity.TransactionEntity
import com.pockbloom.app.domain.model.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class PockBloomDatabaseTest {

    private lateinit var db: PockBloomDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PockBloomDatabase::class.java).build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun seedingInsertsDefaultsExactlyOnce() = runTest {
        assertTrue(DefaultCategories.seedIfEmpty(db.categoryDao(), nowMillis = 1))
        assertFalse(DefaultCategories.seedIfEmpty(db.categoryDao(), nowMillis = 2))
        assertEquals(12, db.categoryDao().count())
    }

    @Test
    fun activeExpenseCategoriesAreReturnedInOrder() = runTest {
        DefaultCategories.seedIfEmpty(db.categoryDao(), nowMillis = 1)
        val names = db.categoryDao().observeActive(TransactionType.EXPENSE).first().map { it.name }
        assertEquals(listOf("Music & subscriptions", "Beauty", "Food", "Outings", "Shopping", "Other"), names)
    }

    @Test
    fun transactionIsPersistedWithExactAmountAndDate() = runTest {
        DefaultCategories.seedIfEmpty(db.categoryDao(), nowMillis = 1)
        val food = db.categoryDao().getAll().first { it.systemKey == "food" }
        val tx = transaction(id = "t1", categoryId = food.id)
        db.transactionDao().insert(tx)

        val loaded = db.transactionDao().getById("t1")
        assertNotNull(loaded)
        assertEquals(1250L, loaded!!.amountMinor)
        assertEquals(LocalDate.of(2026, 11, 20), loaded.occurredDate)
    }

    @Test(expected = SQLiteConstraintException::class)
    fun transactionWithUnknownCategoryIsRejectedByForeignKey() = runTest {
        db.transactionDao().insert(transaction(id = "t2", categoryId = 999))
    }

    private fun transaction(id: String, categoryId: Long) = TransactionEntity(
        id = id,
        type = TransactionType.EXPENSE,
        amountMinor = 1250,
        currencyCode = "RON",
        categoryId = categoryId,
        occurredAt = 0,
        occurredDate = LocalDate.of(2026, 11, 20),
        description = "Lunch at school",
        createdAt = 0,
        updatedAt = 0,
    )
}
