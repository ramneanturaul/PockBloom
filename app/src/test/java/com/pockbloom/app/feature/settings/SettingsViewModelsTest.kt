package com.pockbloom.app.feature.settings

import com.pockbloom.app.domain.model.MonthlyBudget
import com.pockbloom.app.domain.model.SystemCategories
import com.pockbloom.app.domain.model.TransactionType.INCOME
import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.usecase.ChangeCurrencyUseCase
import com.pockbloom.app.domain.usecase.CompleteOnboardingUseCase
import com.pockbloom.app.domain.usecase.CurrencyChange
import com.pockbloom.app.domain.usecase.SaveGoalUseCase
import com.pockbloom.app.domain.usecase.SetMonthlyBudgetUseCase
import com.pockbloom.app.feature.onboarding.OnboardingStep
import com.pockbloom.app.feature.onboarding.OnboardingViewModel
import com.pockbloom.app.testing.FakeBudgetRepository
import com.pockbloom.app.testing.FakeCategoryRepository
import com.pockbloom.app.testing.FakeGoalImageStore
import com.pockbloom.app.testing.FakeGoalLedgerRepository
import com.pockbloom.app.testing.FakeGoalRepository
import com.pockbloom.app.testing.FakeRecordsRepository
import com.pockbloom.app.testing.FakeTransactionRepository
import com.pockbloom.app.testing.FakeUserSettingsRepository
import com.pockbloom.app.testing.category
import com.pockbloom.app.testing.fixedClock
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
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelsTest {

    private val main = UnconfinedTestDispatcher()
    private val clock = fixedClock()
    private val settings = FakeUserSettingsRepository()
    private val transactions = FakeTransactionRepository()
    private val budgets = FakeBudgetRepository()
    private val ledger = FakeGoalLedgerRepository()
    private val goals = FakeGoalRepository(ledger, transactions)
    private val categories = FakeCategoryRepository(listOf(category(1), category(9, INCOME, systemKey = SystemCategories.STARTING_BALANCE)))

    private class FakeDataControls : DataControls {
        var exportResult = true
        var exported: String? = null
        var demo: Boolean? = null
        var deleted = 0
        var fail = false
        override suspend fun export(uri: String): Boolean { exported = uri; return exportResult }
        override suspend fun setDemoMode(enabled: Boolean) { if (fail) error("boom"); demo = enabled }
        override suspend fun deleteAll() { if (fail) error("boom"); deleted++ }
    }

    private val data = FakeDataControls()

    @Before fun setUp() = Dispatchers.setMain(main)
    @After fun tearDown() = Dispatchers.resetMain()

    // --- Onboarding ---

    private fun onboardingVm() = OnboardingViewModel(
        CompleteOnboardingUseCase(
            settings, SetMonthlyBudgetUseCase(budgets, settings, clock), transactions, categories,
            SaveGoalUseCase(goals, ledger, FakeGoalImageStore(), settings, clock), clock,
        ),
    )

    @Test fun `onboarding walks through the steps and stops on invalid input`() = runTest(main) {
        val vm = onboardingVm()
        vm.next()
        assertEquals(OnboardingStep.ABOUT_YOU, vm.uiState.value.step)
        vm.onNickname("x".repeat(25))
        vm.next()
        assertTrue(vm.uiState.value.validation.nicknameTooLong)
        assertEquals(OnboardingStep.ABOUT_YOU, vm.uiState.value.step)
        vm.onNickname("Ana")
        vm.onCurrency(SupportedCurrency.EUR)
        vm.next()
        assertEquals(OnboardingStep.PLAN, vm.uiState.value.step)
        vm.onBudget("abc")
        vm.next()
        assertEquals(AmountError.INVALID_FORMAT, vm.uiState.value.validation.budgetError)
        vm.onBudget("400")
        vm.next()
        assertEquals(OnboardingStep.GOAL, vm.uiState.value.step)
        assertEquals(4, vm.uiState.value.stepNumber)
        vm.back()
        assertEquals(OnboardingStep.PLAN, vm.uiState.value.step)
        assertEquals("400", vm.uiState.value.input.budgetText) // kept when going back
        vm.next()
        vm.onGoalTitle("Bike")
        vm.next() // no amount
        assertEquals(AmountError.EMPTY, vm.uiState.value.validation.goal!!.targetError)
        assertFalse(settings.state.value.onboardingCompleted)
        vm.onGoalTarget("250")
        vm.next()
        assertTrue(settings.state.value.onboardingCompleted)
        assertEquals("Ana", settings.state.value.nickname)
        assertEquals("Bike", goals.items.value.single().title)
    }

    @Test fun `skipping the goal finishes without one`() = runTest(main) {
        val vm = onboardingVm()
        repeat(3) { vm.next() }
        vm.onGoalTitle("Half typed")
        vm.skipGoal()
        assertTrue(settings.state.value.onboardingCompleted)
        assertTrue(goals.items.value.isEmpty())
    }

    // --- Profile ---

    private fun profileVm() = ProfileViewModel(settings, data)

    @Test fun `nickname is saved trimmed, too long is refused`() = runTest(main) {
        val vm = profileVm()
        vm.uiState.launchIn(backgroundScope)
        assertFalse(vm.saveNickname("x".repeat(21)))
        assertTrue(vm.uiState.value.nicknameTooLong)
        assertTrue(vm.saveNickname("  Mia "))
        assertEquals("Mia", vm.uiState.value.settings!!.nickname)
        assertFalse(vm.uiState.value.nicknameTooLong)
    }

    @Test fun `export reports success and failure`() = runTest(main) {
        val vm = profileVm()
        vm.uiState.launchIn(backgroundScope)
        vm.export("content://doc/1")
        assertEquals("content://doc/1", data.exported)
        assertEquals(ExportStatus.DONE, vm.uiState.value.export)
        data.exportResult = false
        vm.export("content://doc/2")
        assertEquals(ExportStatus.FAILED, vm.uiState.value.export)
    }

    @Test fun `demo mode and delete all call the data controls and report failures`() = runTest(main) {
        val vm = profileVm()
        vm.uiState.launchIn(backgroundScope)
        vm.setDemoMode(true)
        assertEquals(true, data.demo)
        vm.deleteAll()
        assertEquals(1, data.deleted)
        data.fail = true
        vm.deleteAll()
        assertTrue(vm.uiState.value.failed)
        assertFalse(vm.uiState.value.isBusy)
    }

    // --- Currency ---

    private fun currencyVm() = CurrencyViewModel(settings, ChangeCurrencyUseCase(FakeRecordsRepository(transactions, goals, budgets), settings))

    @Test fun `currency changes directly without records`() = runTest(main) {
        val vm = currencyVm()
        vm.uiState.launchIn(backgroundScope)
        vm.select(SupportedCurrency.GBP)
        assertEquals(SupportedCurrency.GBP, vm.uiState.value.active)
        assertEquals(SupportedCurrency.GBP, vm.uiState.value.changedTo)
        assertNull(vm.uiState.value.pending)
    }

    @Test fun `currency asks for confirmation with records, cancel keeps it`() = runTest(main) {
        budgets.setBudget(MonthlyBudget(YearMonth.of(2026, 11), Money(1_000), "RON", 0))
        val vm = currencyVm()
        vm.uiState.launchIn(backgroundScope)
        vm.select(SupportedCurrency.EUR)
        assertEquals(CurrencyChange.NeedsConfirmation(SupportedCurrency.RON, SupportedCurrency.EUR), vm.uiState.value.pending)
        vm.dismiss()
        assertEquals(SupportedCurrency.RON, vm.uiState.value.active)
        vm.select(SupportedCurrency.EUR)
        vm.confirm()
        assertEquals(SupportedCurrency.EUR, vm.uiState.value.active)
        assertNull(vm.uiState.value.pending)
    }
}
