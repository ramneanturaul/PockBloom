package com.pockbloom.app.domain.usecase

import com.pockbloom.app.domain.model.MonthlyBudget
import com.pockbloom.app.domain.model.SystemCategories
import com.pockbloom.app.domain.model.TransactionType.EXPENSE
import com.pockbloom.app.domain.model.TransactionType.INCOME
import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.validation.GoalTitleError
import com.pockbloom.app.testing.FakeBudgetRepository
import com.pockbloom.app.testing.FakeCategoryRepository
import com.pockbloom.app.testing.FakeGoalImageStore
import com.pockbloom.app.testing.FakeGoalLedgerRepository
import com.pockbloom.app.testing.FakeGoalRepository
import com.pockbloom.app.testing.FakeRecordsRepository
import com.pockbloom.app.testing.FakeTransactionRepository
import com.pockbloom.app.testing.FakeUserSettingsRepository
import com.pockbloom.app.testing.FakeWeeklyTargetRepository
import com.pockbloom.app.testing.category
import com.pockbloom.app.testing.fixedClock
import com.pockbloom.app.testing.transaction
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** Onboarding (MASTER_PROMPT feature A, R6.4) and currency changes (R11). Today: 12 Nov 2026. */
class SettingsUseCasesTest {

    private val today = LocalDate.of(2026, 11, 12)
    private val clock = fixedClock(today)
    private val transactions = FakeTransactionRepository()
    private val categories = FakeCategoryRepository(
        listOf(category(1), category(2, INCOME), category(9, INCOME, systemKey = SystemCategories.STARTING_BALANCE)),
        transactions,
    )
    private val ledger = FakeGoalLedgerRepository()
    private val goals = FakeGoalRepository(ledger, transactions)
    private val budgets = FakeBudgetRepository()
    private val targets = FakeWeeklyTargetRepository()
    private val settings = FakeUserSettingsRepository()
    private val setBudget = SetMonthlyBudgetUseCase(budgets, settings, clock)
    private val saveGoal = SaveGoalUseCase(goals, ledger, FakeGoalImageStore(), settings, clock)
    private var ids = 0
    private val onboarding = CompleteOnboardingUseCase(settings, setBudget, transactions, categories, saveGoal, clock) { "sb${ids++}" }
    private val currency = ChangeCurrencyUseCase(FakeRecordsRepository(transactions, goals, budgets, targets), settings)
    private val dashboard = ObserveDashboardUseCase(transactions, categories, budgets, ledger, goals, settings, clock)

    // --- Onboarding ---

    @Test fun `everything but the currency is optional`() = runTest {
        assertEquals(OnboardingResult.Completed, onboarding(OnboardingInput()))
        val s = settings.state.value
        assertTrue(s.onboardingCompleted)
        assertEquals("", s.nickname)
        assertEquals(SupportedCurrency.RON, s.activeCurrency)
        assertTrue(transactions.items.value.isEmpty())
        assertTrue(budgets.items.value.isEmpty())
        assertTrue(goals.items.value.isEmpty())
    }

    @Test fun `full onboarding stores nickname, currency, budget, starting balance and first goal`() = runTest {
        val input = OnboardingInput(" Ana ", SupportedCurrency.EUR, "300", "150,50", "Bike", "400")
        assertEquals(OnboardingResult.Completed, onboarding(input))

        assertEquals("Ana", settings.state.value.nickname)
        assertEquals(SupportedCurrency.EUR, settings.state.value.activeCurrency)
        assertEquals(MonthlyBudget(YearMonth.of(2026, 11), Money(30_000), "EUR", clock.millis()), budgets.items.value.single())
        val start = transactions.items.value.single()
        assertEquals(Money(15_050), start.amount)
        assertEquals("EUR", start.currencyCode)
        assertEquals(9L, start.categoryId)
        assertEquals(today, start.occurredDate)
        assertEquals("EUR", goals.items.value.single().currencyCode)
        assertEquals("Bike", goals.items.value.single().title)
    }

    @Test fun `R6_4 the starting balance counts in the tracked balance, not as income this month`() = runTest {
        onboarding(OnboardingInput(budgetText = "500", startingBalanceText = "300"))
        val summary = dashboard().first().summary
        assertEquals(Money(30_000), summary.trackedBalance)
        assertEquals(Money.ZERO, summary.incomeThisMonth)
        assertEquals(Money(30_000), summary.availableToSpend)
    }

    @Test fun `invalid fields are reported and nothing is written`() = runTest {
        val input = OnboardingInput("x".repeat(21), budgetText = "0", startingBalanceText = "12.345", goalTargetText = "50")
        val result = onboarding(input) as OnboardingResult.Invalid
        assertTrue(result.validation.nicknameTooLong)
        assertEquals(AmountError.NOT_POSITIVE, result.validation.budgetError)
        assertEquals(AmountError.TOO_MANY_DECIMALS, result.validation.startingBalanceError)
        assertEquals(GoalTitleError.EMPTY, result.validation.goal!!.titleError) // amount typed, name missing
        assertFalse(settings.state.value.onboardingCompleted)
        assertTrue(transactions.items.value.isEmpty() && budgets.items.value.isEmpty() && goals.items.value.isEmpty())
    }

    @Test fun `a goal is validated only when the user started one`() {
        assertNull(onboarding.validate(OnboardingInput()).goal)
        assertEquals(AmountError.EMPTY, onboarding.validate(OnboardingInput(goalTitle = "Bike")).goal!!.targetError)
        assertTrue(onboarding.validate(OnboardingInput(nickname = "x".repeat(20))).isValid)
    }

    // --- Currency (R11) ---

    @Test fun `R11_4 without records the currency changes right away`() = runTest {
        assertEquals(CurrencyChange.Changed, currency.request(SupportedCurrency.EUR))
        assertEquals(SupportedCurrency.EUR, settings.state.value.activeCurrency)
        assertEquals(CurrencyChange.Unchanged, currency.request(SupportedCurrency.EUR))
    }

    @Test fun `R11_5 with records the change needs confirmation`() = runTest {
        budgets.setBudget(MonthlyBudget(YearMonth.of(2026, 11), Money(50_000), "RON", 0))
        assertEquals(CurrencyChange.NeedsConfirmation(SupportedCurrency.RON, SupportedCurrency.EUR), currency.request(SupportedCurrency.EUR))
        assertEquals(SupportedCurrency.RON, settings.state.value.activeCurrency) // not changed yet
        currency.confirm(SupportedCurrency.EUR)
        assertEquals(SupportedCurrency.EUR, settings.state.value.activeCurrency)
    }

    @Test fun `R11_3 and R11_5 switching never converts, totals only count the active currency, switching back restores them`() = runTest {
        transactions.insert(transaction("i", INCOME, 50_000, today, categoryId = 2))
        transactions.insert(transaction("e", EXPENSE, 2_000, today))
        budgets.setBudget(MonthlyBudget(YearMonth.of(2026, 11), Money(30_000), "RON", 0))
        val before = transactions.items.value

        currency.confirm(SupportedCurrency.EUR)
        val eur = dashboard().first().summary
        assertEquals(Money.ZERO, eur.trackedBalance)
        assertEquals(Money.ZERO, eur.expensesThisMonth)
        assertNull(eur.budget) // the RON budget doesn't apply to EUR
        assertEquals(before, transactions.items.value) // no amount or currency changed

        transactions.insert(transaction("eur", INCOME, 1_000, today, categoryId = 2, currency = "EUR"))
        assertEquals(Money(1_000), dashboard().first().summary.trackedBalance)

        currency.confirm(SupportedCurrency.RON)
        val ron = dashboard().first().summary
        assertEquals(Money(48_000), ron.trackedBalance)
        assertEquals(Money(30_000), ron.budget)
    }

    @Test fun `NicknameRules trims and limits to 20 characters`() {
        assertEquals("Ana", NicknameRules.normalize("  Ana "))
        assertTrue(NicknameRules.isValid("  " + "x".repeat(20) + "  "))
        assertFalse(NicknameRules.isValid("x".repeat(21)))
    }
}
