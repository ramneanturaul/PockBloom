package com.pockbloom.app.domain.usecase

import com.pockbloom.app.domain.calculation.AffordabilityOutcome
import com.pockbloom.app.domain.model.AllocationKind
import com.pockbloom.app.domain.model.MonthlyBudget
import com.pockbloom.app.domain.model.SystemCategories
import com.pockbloom.app.domain.model.TransactionType.EXPENSE
import com.pockbloom.app.domain.model.TransactionType.INCOME
import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.testing.FakeBudgetRepository
import com.pockbloom.app.testing.FakeCategoryRepository
import com.pockbloom.app.testing.FakeGoalLedgerRepository
import com.pockbloom.app.testing.FakeGoalRepository
import com.pockbloom.app.testing.FakeTransactionRepository
import com.pockbloom.app.testing.FakeUserSettingsRepository
import com.pockbloom.app.testing.FakeWeeklyTargetRepository
import com.pockbloom.app.testing.allocation
import com.pockbloom.app.testing.category
import com.pockbloom.app.testing.fixedClock
import com.pockbloom.app.testing.goal
import com.pockbloom.app.testing.transaction
import com.pockbloom.app.testing.weeklyTarget
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/**
 * R12 on the FINANCIAL_RULES worked example: B 500, starting balance 300, allowance 200, food 30,
 * shopping 120, 100 set aside → R 350, F 250, S 250. Today: 12 Nov 2026.
 */
class CheckAffordabilityUseCaseTest {

    private val today = LocalDate.of(2026, 11, 12)
    private val clock = fixedClock(today)
    private val transactions = FakeTransactionRepository(
        listOf(
            transaction("s", INCOME, 30_000, LocalDate.of(2026, 11, 1), categoryId = 9),
            transaction("a", INCOME, 20_000, LocalDate.of(2026, 11, 3), categoryId = 2),
            transaction("f", EXPENSE, 3_000, LocalDate.of(2026, 11, 5)),
            transaction("x", EXPENSE, 12_000, today),
        ),
    )
    private val ledger = FakeGoalLedgerRepository()
    private val goals = FakeGoalRepository(ledger, transactions, listOf(goal("g1", 20_000)))
    private val targets = FakeWeeklyTargetRepository()
    private val categories = FakeCategoryRepository(
        listOf(category(1), category(2, INCOME), category(9, INCOME, systemKey = SystemCategories.STARTING_BALANCE)),
    )
    private val dashboard = ObserveDashboardUseCase(
        transactions, categories, FakeBudgetRepository(listOf(MonthlyBudget(YearMonth.of(2026, 11), Money(50_000), "RON", 0))),
        ledger, goals, FakeUserSettingsRepository(), clock,
    )
    private val check = CheckAffordabilityUseCase(dashboard, targets, ledger, clock)

    init {
        ledger.allocations.value = listOf(allocation("a1", AllocationKind.ALLOCATE, 10_000, LocalDate.of(2026, 11, 10)))
    }

    private suspend fun outcome(price: String) = (check(price) as AffordabilityCheck.Checked).result.outcome

    @Test fun `all four outcomes on the worked example`() = runTest {
        assertEquals(AffordabilityOutcome.Comfortable(Money(30_000)), outcome("50"))
        assertEquals(AffordabilityOutcome.Comfortable(Money(10_000)), outcome("250")) // p = S
        assertEquals(AffordabilityOutcome.MoreThanFree(Money(1)), outcome("250.01")) // p > F
        assertEquals(AffordabilityOutcome.MoreThanFree(Money(10_000)), outcome("350")) // p = R but > F
    }

    @Test fun `tight and over-plan outcomes once more money is free than the plan allows`() = runTest {
        transactions.insert(transaction("big", INCOME, 100_000, today, categoryId = 2)) // F = 1,250
        assertEquals(AffordabilityOutcome.Tight(Money(2_000)), outcome("330")) // 350 − 330 = 20 < 50
        assertEquals(AffordabilityOutcome.Tight(Money.ZERO), outcome("350")) // p = R
        assertEquals(AffordabilityOutcome.OverPlan(Money(1)), outcome("350.01"))
    }

    @Test fun `R12_1 weekly effect uses this week's target and savings`() = runTest {
        targets.setTarget(weeklyTarget(LocalDate.of(2026, 11, 9), 15_000)) // 150; 100 saved on Tue 10 Nov
        val result = (check("200") as AffordabilityCheck.Checked).result
        assertEquals(Money(5_000), result.freeAfter)
        assertEquals(Money(5_000), result.weekly!!.remainingToTarget)
        assertTrue(result.weekly!!.stillCovered)
    }

    @Test fun `invalid prices are reported, not evaluated`() = runTest {
        assertEquals(AffordabilityCheck.InvalidPrice(AmountError.EMPTY), check(""))
        assertEquals(AffordabilityCheck.InvalidPrice(AmountError.NOT_POSITIVE), check("0"))
        assertEquals(AffordabilityCheck.InvalidPrice(AmountError.TOO_LARGE), check("1000000.01"))
    }

    @Test fun `R12_2 checking records nothing`() = runTest {
        val before = Triple(transactions.items.value, ledger.allocations.value, goals.items.value)
        listOf("1", "250", "999", "100000").forEach { check(it) }
        assertEquals(before, Triple(transactions.items.value, ledger.allocations.value, goals.items.value))
    }
}
