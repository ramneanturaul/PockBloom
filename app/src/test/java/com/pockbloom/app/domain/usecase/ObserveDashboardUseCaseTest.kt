package com.pockbloom.app.domain.usecase

import com.pockbloom.app.domain.model.MonthlyBudget
import com.pockbloom.app.domain.model.SystemCategories
import com.pockbloom.app.domain.model.TransactionType.EXPENSE
import com.pockbloom.app.domain.model.TransactionType.INCOME
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.testing.FakeBudgetRepository
import com.pockbloom.app.testing.FakeCategoryRepository
import com.pockbloom.app.testing.FakeGoalLedgerRepository
import com.pockbloom.app.testing.FakeGoalRepository
import com.pockbloom.app.testing.FakeTransactionRepository
import com.pockbloom.app.testing.FakeUserSettingsRepository
import com.pockbloom.app.testing.category
import com.pockbloom.app.testing.fixedClock
import com.pockbloom.app.testing.transaction
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** Core invariant: the dashboard is recalculated from records whenever they change (R4.5, R4.6, R6). */
class ObserveDashboardUseCaseTest {

    private val transactions = FakeTransactionRepository()
    private val useCase = ObserveDashboardUseCase(
        transactions,
        FakeCategoryRepository(listOf(category(1), category(9, INCOME, systemKey = SystemCategories.STARTING_BALANCE))),
        FakeBudgetRepository(listOf(MonthlyBudget(YearMonth.of(2026, 11), Money(50_000), "RON", 0))),
        FakeGoalLedgerRepository(),
        FakeGoalRepository(FakeGoalLedgerRepository(), FakeTransactionRepository()),
        FakeUserSettingsRepository(),
        fixedClock(),
    )
    private val day = LocalDate.of(2026, 11, 5)

    @Test fun `adding, editing and deleting transactions updates every total`() = runTest {
        assertEquals(Money(50_000), useCase().first().summary.remaining)

        transactions.insert(transaction("e", EXPENSE, 1_250, day))
        assertEquals(Money(48_750), useCase().first().summary.remaining)

        transactions.update(transactions.items.value.single().copy(amount = Money(2_000)))
        assertEquals(Money(2_000), useCase().first().summary.expensesThisMonth)

        // R4.5: moving it to last month removes it from this month
        transactions.update(transactions.items.value.single().copy(occurredDate = LocalDate.of(2026, 10, 30)))
        assertEquals(Money.ZERO, useCase().first().summary.expensesThisMonth)
        assertEquals(Money(-2_000), useCase().first().summary.trackedBalance)

        transactions.delete("e")
        val after = useCase().first()
        assertEquals(Money.ZERO, after.summary.trackedBalance)
        assertEquals(false, after.hasAnyTransaction)
    }

    @Test fun `recent list is newest first and limited`() = runTest {
        (1..7).forEach { transactions.insert(transaction("t$it", EXPENSE, 100, LocalDate.of(2026, 11, it))) }
        assertEquals(listOf("t7", "t6", "t5", "t4", "t3"), useCase(5).first().recent.map { it.transaction.id })
    }
}
