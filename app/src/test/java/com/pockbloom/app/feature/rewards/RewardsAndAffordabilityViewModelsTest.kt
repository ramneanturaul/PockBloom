package com.pockbloom.app.feature.rewards

import com.pockbloom.app.domain.calculation.AffordabilityOutcome
import com.pockbloom.app.domain.model.MonthlyBudget
import com.pockbloom.app.domain.model.TransactionType.INCOME
import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.usecase.CheckAffordabilityUseCase
import com.pockbloom.app.domain.usecase.GamificationUseCase
import com.pockbloom.app.domain.usecase.ObserveDashboardUseCase
import com.pockbloom.app.domain.usecase.ObserveRewardsUseCase
import com.pockbloom.app.feature.budget.AffordabilityViewModel
import com.pockbloom.app.testing.FakeBudgetRepository
import com.pockbloom.app.testing.FakeCategoryRepository
import com.pockbloom.app.testing.FakeGamificationRepository
import com.pockbloom.app.testing.FakeGoalLedgerRepository
import com.pockbloom.app.testing.FakeGoalRepository
import com.pockbloom.app.testing.FakeTransactionRepository
import com.pockbloom.app.testing.FakeUserSettingsRepository
import com.pockbloom.app.testing.FakeWeeklyTargetRepository
import com.pockbloom.app.testing.category
import com.pockbloom.app.testing.fixedClock
import com.pockbloom.app.testing.transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class RewardsAndAffordabilityViewModelsTest {

    private val main = UnconfinedTestDispatcher()
    private val clock = fixedClock()
    private val repo = FakeGamificationRepository()
    private val ledger = FakeGoalLedgerRepository()
    private val targets = FakeWeeklyTargetRepository()
    private val settings = FakeUserSettingsRepository()
    private val transactions = FakeTransactionRepository(listOf(transaction("i", INCOME, 50_000, LocalDate.of(2026, 11, 1), categoryId = 2)))
    private val dashboard = ObserveDashboardUseCase(
        transactions,
        FakeCategoryRepository(listOf(category(1), category(2, INCOME))),
        FakeBudgetRepository(listOf(MonthlyBudget(YearMonth.of(2026, 11), Money(40_000), "RON", 0))),
        ledger, FakeGoalRepository(ledger, transactions), settings, clock,
    )

    @Before fun setUp() = Dispatchers.setMain(main)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun rewardsVm() = RewardsViewModel(ObserveRewardsUseCase(repo, clock), GamificationUseCase(repo, targets, ledger, settings, clock))

    @Test fun `check-in shows the coins once and the streak updates`() = runTest(main) {
        val vm = rewardsVm()
        vm.uiState.launchIn(backgroundScope)
        vm.checkIn()
        assertEquals(5, vm.checkIn.value.earnedCoins)
        val content = vm.uiState.value as RewardsUiState.Content
        assertEquals(1, content.overview.streak.current)
        assertTrue(content.overview.streak.isTodayQualified)

        vm.checkIn() // same day: nothing new, the message stays
        assertEquals(5, vm.checkIn.value.earnedCoins)
        assertEquals(5L, (vm.uiState.value as RewardsUiState.Content).overview.coins)
    }

    @Test fun `a failed check-in shows an error and can be retried`() = runTest(main) {
        repo.failing = true
        val vm = rewardsVm()
        vm.checkIn()
        assertTrue(vm.checkIn.value.failed)
        assertNull(vm.checkIn.value.earnedCoins)

        repo.failing = false
        vm.checkIn()
        assertEquals(5, vm.checkIn.value.earnedCoins)
    }

    private fun affordVm() = AffordabilityViewModel(CheckAffordabilityUseCase(dashboard, targets, ledger, clock), settings.settings.map { it.activeCurrency })

    @Test fun `affordability shows the result and prefills the expense form`() = runTest(main) {
        val vm = affordVm()
        assertEquals("RON", vm.uiState.value.currency?.code) // shown before the first check
        vm.onNameChange("  Sneakers ")
        vm.onPriceChange("120,5")
        vm.check()
        val s = vm.uiState.value
        // B 400, no expenses: R 400, F 500 → R − p = 279.50 ≥ 40.
        assertEquals(AffordabilityOutcome.Comfortable(Money(27_950)), s.result!!.outcome)
        assertEquals("120.50", s.prefillAmount)
        assertEquals("Sneakers", s.prefillDescription)
        assertTrue(transactions.items.value.size == 1) // R12.2: nothing recorded
    }

    @Test fun `changing the price hides the old answer, invalid prices show an error`() = runTest(main) {
        val vm = affordVm()
        vm.onPriceChange("10")
        vm.check()
        vm.onPriceChange("10.555")
        assertNull(vm.uiState.value.result)
        vm.check()
        assertEquals(AmountError.TOO_MANY_DECIMALS, vm.uiState.value.priceError)
        assertNull(vm.uiState.value.result)
    }

    @Test fun `the product name is limited to 40 characters`() {
        val vm = affordVm()
        vm.onNameChange("x".repeat(60))
        assertEquals(AffordabilityViewModel.MAX_NAME_LENGTH, vm.uiState.value.name.length)
    }
}
