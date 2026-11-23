package com.pockbloom.app.domain.usecase

import com.pockbloom.app.domain.model.MonthlyBudget
import com.pockbloom.app.domain.model.TransactionType.EXPENSE
import com.pockbloom.app.domain.model.TransactionType.INCOME
import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.repository.CategoryRemoval
import com.pockbloom.app.domain.validation.CategoryNameError
import com.pockbloom.app.testing.FakeBudgetRepository
import com.pockbloom.app.testing.FakeCategoryRepository
import com.pockbloom.app.testing.FakeTransactionRepository
import com.pockbloom.app.testing.FakeUserSettingsRepository
import com.pockbloom.app.testing.category
import com.pockbloom.app.testing.fixedClock
import com.pockbloom.app.testing.transaction
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class BudgetAndCategoryUseCasesTest {

    private val clock = fixedClock()

    @Test fun `R6_2 setting the budget writes the current month only`() = runTest {
        val budgets = FakeBudgetRepository(listOf(MonthlyBudget(YearMonth.of(2026, 9), Money(40_000), "RON", 0)))
        val result = SetMonthlyBudgetUseCase(budgets, FakeUserSettingsRepository(), clock)("650")
        assertEquals(SetBudgetResult.Saved, result)
        val byMonth = budgets.items.value.associate { it.yearMonth to it.amount }
        assertEquals(Money(40_000), byMonth[YearMonth.of(2026, 9)]) // past month keeps its budget
        assertEquals(Money(65_000), byMonth[YearMonth.of(2026, 11)])
        assertEquals(2, byMonth.size)
    }

    @Test fun `R6_2 setting the budget again in the same month replaces it`() = runTest {
        val budgets = FakeBudgetRepository()
        val useCase = SetMonthlyBudgetUseCase(budgets, FakeUserSettingsRepository(), clock)
        useCase("100")
        useCase("200")
        assertEquals(listOf(Money(20_000)), budgets.items.value.map { it.amount })
    }

    @Test fun `R1 an invalid budget is rejected`() = runTest {
        val budgets = FakeBudgetRepository()
        val result = SetMonthlyBudgetUseCase(budgets, FakeUserSettingsRepository(), clock)("0")
        assertEquals(SetBudgetResult.Invalid(AmountError.NOT_POSITIVE), result)
        assertTrue(budgets.items.value.isEmpty())
    }

    @Test fun `R5_1 a new category gets the next sort order and trimmed values`() = runTest {
        val categories = FakeCategoryRepository(listOf(category(1, EXPENSE, "Food")))
        val result = SaveCategoryUseCase(categories, clock)(EXPENSE, "  Snacks ", " 🍿 ")
        val created = categories.items.value.first { it.id == (result as SaveCategoryResult.Saved).id }
        assertEquals("Snacks", created.name)
        assertEquals("🍿", created.emoji)
        assertEquals(2, created.sortOrder)
    }

    @Test fun `R5_1 a duplicate name is rejected`() = runTest {
        val categories = FakeCategoryRepository(listOf(category(1, EXPENSE, "Food")))
        val result = SaveCategoryUseCase(categories, clock)(EXPENSE, "FOOD", "🍕")
        assertEquals(CategoryNameError.DUPLICATE, (result as SaveCategoryResult.Invalid).validation.nameError)
    }

    @Test fun `R5_5 renaming keeps the category id, so past transactions show the new name`() = runTest {
        val categories = FakeCategoryRepository(listOf(category(1, EXPENSE, "Food")))
        SaveCategoryUseCase(categories, clock)(INCOME, "Meals", "🍽️", editingId = 1)
        val renamed = categories.items.value.single()
        assertEquals(1L, renamed.id)
        assertEquals("Meals", renamed.name)
        assertEquals(EXPENSE, renamed.type) // type never changes on edit
    }

    @Test fun `R5_6 removing archives a used category and deletes an unused one`() = runTest {
        val tx = FakeTransactionRepository(listOf(transaction("a", EXPENSE, 100, LocalDate.of(2026, 11, 1), categoryId = 1)))
        val categories = FakeCategoryRepository(listOf(category(1, EXPENSE, "Food"), category(2, EXPENSE, "Games")), tx)
        assertEquals(CategoryRemoval.ARCHIVED, categories.remove(1))
        assertEquals(CategoryRemoval.DELETED, categories.remove(2))
        assertEquals(listOf(true), categories.items.value.map { it.isArchived })
        assertEquals(1, tx.items.value.size) // no transaction deleted or recategorized
    }
}
