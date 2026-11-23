package com.pockbloom.app.feature.transactions

import com.pockbloom.app.domain.model.TransactionType.EXPENSE
import com.pockbloom.app.domain.model.TransactionType.INCOME
import com.pockbloom.app.domain.model.UserSettings
import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.usecase.SaveTransactionUseCase
import com.pockbloom.app.testing.FakeCategoryRepository
import com.pockbloom.app.testing.FakeTransactionRepository
import com.pockbloom.app.testing.FakeUserSettingsRepository
import com.pockbloom.app.testing.category
import com.pockbloom.app.testing.fixedClock
import com.pockbloom.app.testing.transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class AddEditTransactionViewModelTest {

    private val clock = fixedClock()
    private val transactions = FakeTransactionRepository()
    private val categories = FakeCategoryRepository(
        listOf(category(1, EXPENSE, "Food"), category(2, INCOME, "Allowance"), category(3, EXPENSE, "Old", archived = true)),
        transactions,
    )
    private val settings = FakeUserSettingsRepository(UserSettings(lastExpenseCategoryId = 1, lastIncomeCategoryId = 2))

    private val main = UnconfinedTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(main)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(id: String? = null, initialType: com.pockbloom.app.domain.model.TransactionType = EXPENSE) =
        AddEditTransactionViewModel(
            id, SaveTransactionUseCase(transactions, categories, settings, clock), transactions, categories, settings, clock, initialType,
        )

    @Test fun `R6_11 the Add income button opens the form as income with the last income category`() = runTest(main) {
        val vm = viewModel(initialType = INCOME)
        vm.uiState.launchIn(backgroundScope)
        assertEquals(INCOME, vm.uiState.value.type)
        assertEquals(2L, vm.uiState.value.categoryId)
        assertEquals(listOf(2L), vm.uiState.value.categories.map { it.id })
    }

    @Test fun `R4_4 a new form defaults to today and the last used category`() = runTest(main) {
        val vm = viewModel()
        vm.uiState.launchIn(backgroundScope)
        val s = vm.uiState.value
        assertFalse(s.isLoading)
        assertEquals(LocalDate.of(2026, 11, 12), s.date)
        assertEquals(1L, s.categoryId)
        assertEquals(listOf(1L), s.categories.map { it.id }) // archived category hidden
    }

    @Test fun `switching type selects that type's last category`() = runTest(main) {
        val vm = viewModel()
        vm.uiState.launchIn(backgroundScope)
        vm.onTypeChange(INCOME)
        assertEquals(INCOME, vm.uiState.value.type)
        assertEquals(2L, vm.uiState.value.categoryId)
    }

    @Test fun `errors appear only after saving, and clear while the user fixes them`() = runTest(main) {
        val vm = viewModel()
        vm.uiState.launchIn(backgroundScope)
        assertNull(vm.uiState.value.validation)
        vm.save()
        assertEquals(AmountError.EMPTY, vm.uiState.value.validation?.amountError)
        vm.onAmountChange("12,5")
        assertNull(vm.uiState.value.validation?.amountError)
        assertTrue(transactions.items.value.isEmpty())
    }

    @Test fun `a valid save persists and signals the screen to close`() = runTest(main) {
        val vm = viewModel()
        vm.uiState.launchIn(backgroundScope)
        vm.onAmountChange("12.50")
        vm.save()
        assertTrue(vm.uiState.value.saved)
        assertEquals(Money(1_250), transactions.items.value.single().amount)
    }

    @Test fun `editing loads the existing values, including an archived category`() = runTest(main) {
        transactions.insert(transaction("t", EXPENSE, 4_205, LocalDate.of(2026, 11, 2), categoryId = 3))
        val vm = viewModel("t")
        vm.uiState.launchIn(backgroundScope)
        val s = vm.uiState.value
        assertTrue(s.isEditing)
        assertEquals("42.05", s.amountText)
        assertEquals(3L, s.categoryId)
        assertTrue(s.categories.any { it.id == 3L })
    }

    @Test fun `editing a missing transaction shows not found`() = runTest(main) {
        val vm = viewModel("missing")
        vm.uiState.launchIn(backgroundScope)
        assertTrue(vm.uiState.value.notFound)
    }
}
