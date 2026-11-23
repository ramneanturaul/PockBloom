package com.pockbloom.app.domain.usecase

import com.pockbloom.app.domain.model.SystemCategories
import com.pockbloom.app.domain.model.TransactionType.EXPENSE
import com.pockbloom.app.domain.model.TransactionType.INCOME
import com.pockbloom.app.domain.model.UserSettings
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.validation.DateError
import com.pockbloom.app.domain.validation.TransactionInput
import com.pockbloom.app.testing.FakeCategoryRepository
import com.pockbloom.app.testing.FakeTransactionRepository
import com.pockbloom.app.testing.FakeUserSettingsRepository
import com.pockbloom.app.testing.category
import com.pockbloom.app.testing.fixedClock
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/** FINANCIAL_RULES R4 (and R4.4 last category, R5.6 archived categories, R11.2 currency). */
class SaveTransactionUseCaseTest {

    private val clock = fixedClock()
    private val today = LocalDate.of(2026, 11, 12)
    private val transactions = FakeTransactionRepository()
    private val categories = FakeCategoryRepository(
        listOf(
            category(1, EXPENSE, "Food"),
            category(2, INCOME, "Allowance"),
            category(3, EXPENSE, "Old", archived = true),
            category(4, INCOME, "Starting balance", systemKey = SystemCategories.STARTING_BALANCE),
        ),
        transactions,
    )
    private val settings = FakeUserSettingsRepository(UserSettings(activeCurrency = SupportedCurrency.EUR))
    private var nextId = 0
    private val useCase = SaveTransactionUseCase(transactions, categories, settings, clock, newId = { "t${++nextId}" })

    private fun input(amount: String = "12.50", category: Long? = 1, date: LocalDate = today, description: String = "") =
        TransactionInput(amount, category, date, description)

    @Test fun `adding stores exact minor units, the active currency and timestamps`() = runTest {
        val result = useCase(EXPENSE, input(description = "  lunch "))
        assertEquals(SaveTransactionResult.Saved("t1"), result)
        val t = transactions.items.value.single()
        assertEquals(Money(1_250), t.amount)
        assertEquals("EUR", t.currencyCode)
        assertEquals(today, t.occurredDate)
        assertEquals("lunch", t.description)
        assertEquals(clock.millis(), t.createdAt)
        assertEquals(clock.millis(), t.occurredAt) // R4.4: default date/time is now
    }

    @Test fun `R4_4 the last used category is remembered per type`() = runTest {
        useCase(EXPENSE, input(category = 1))
        useCase(INCOME, input(category = 2))
        assertEquals(1L, settings.state.value.lastExpenseCategoryId)
        assertEquals(2L, settings.state.value.lastIncomeCategoryId)
    }

    @Test fun `R4_2 a backdated transaction keeps its chosen local date`() = runTest {
        useCase(EXPENSE, input(date = LocalDate.of(2025, 12, 31)))
        val t = transactions.items.value.single()
        assertEquals(LocalDate.of(2025, 12, 31), t.occurredDate)
        assertEquals(LocalDate.of(2025, 12, 31), java.time.Instant.ofEpochMilli(t.occurredAt).atZone(ZoneId.of("Europe/Bucharest")).toLocalDate())
    }

    @Test fun `R4_3 future dates are rejected and nothing is saved`() = runTest {
        val result = useCase(EXPENSE, input(date = today.plusDays(1)))
        assertEquals(DateError.IN_FUTURE, (result as SaveTransactionResult.Invalid).validation.dateError)
        assertTrue(transactions.items.value.isEmpty())
    }

    @Test fun `a category of the other type is rejected`() = runTest {
        val result = useCase(INCOME, input(category = 1))
        assertTrue((result as SaveTransactionResult.Invalid).validation.categoryMissing)
    }

    @Test fun `R5_6 a new transaction can't use an archived category`() = runTest {
        assertTrue((useCase(EXPENSE, input(category = 3)) as SaveTransactionResult.Invalid).validation.categoryMissing)
    }

    @Test fun `R5_4 the hidden starting balance category can't be picked`() = runTest {
        assertTrue((useCase(INCOME, input(category = 4)) as SaveTransactionResult.Invalid).validation.categoryMissing)
    }

    @Test fun `R4_5 editing updates in place, keeps id, currency and creation time`() = runTest {
        useCase(EXPENSE, input())
        val original = transactions.items.value.single()
        settings.state.value = settings.state.value.copy(activeCurrency = SupportedCurrency.RON)
        val result = useCase(INCOME, input(amount = "30", category = 2, date = LocalDate.of(2026, 10, 3)), editingId = original.id)
        assertEquals(SaveTransactionResult.Saved(original.id), result)
        val edited = transactions.items.value.single()
        assertEquals(INCOME, edited.type)
        assertEquals(Money(3_000), edited.amount)
        assertEquals("EUR", edited.currencyCode) // R11.2, never converted
        assertEquals(LocalDate.of(2026, 10, 3), edited.occurredDate)
        assertEquals(original.createdAt, edited.createdAt)
    }

    @Test fun `R5_6 an edit may keep the archived category it already had`() = runTest {
        useCase(EXPENSE, input(category = 1))
        val id = transactions.items.value.single().id
        transactions.update(transactions.items.value.single().copy(categoryId = 3))
        assertTrue(useCase(EXPENSE, input(amount = "5", category = 3), editingId = id) is SaveTransactionResult.Saved)
    }

    @Test fun `editing a transaction that was deleted reports not found`() = runTest {
        assertEquals(SaveTransactionResult.NotFound, useCase(EXPENSE, input(), editingId = "missing"))
    }
}
