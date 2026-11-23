package com.pockbloom.app.data.local

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pockbloom.app.data.local.entity.TransactionEntity
import com.pockbloom.app.domain.model.TransactionType
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Data survives closing and reopening the database file (the "app restart" case). */
@RunWith(AndroidJUnit4::class)
class DatabaseRestartTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val fileName = "restart-test.db"

    @Before @After
    fun deleteFile() {
        context.deleteDatabase(fileName)
    }

    @Test
    fun dataSurvivesReopen() = runTest {
        val first = PockBloomDatabase.build(context, fileName)
        DefaultCategories.seedIfEmpty(first.categoryDao(), nowMillis = 1)
        val other = first.categoryDao().getAll().first { it.systemKey == DefaultCategories.KEY_OTHER_EXPENSE }
        first.transactionDao().insert(
            TransactionEntity(
                id = "persisted", type = TransactionType.EXPENSE, amountMinor = 999, currencyCode = "RON",
                categoryId = other.id, occurredAt = 0, occurredDate = LocalDate.of(2026, 1, 1),
                description = null, createdAt = 0, updatedAt = 0,
            ),
        )
        first.close()

        val reopened = PockBloomDatabase.build(context, fileName)
        assertEquals(12, reopened.categoryDao().count())
        assertEquals(999L, reopened.transactionDao().getById("persisted")?.amountMinor)
        reopened.close()
    }
}
