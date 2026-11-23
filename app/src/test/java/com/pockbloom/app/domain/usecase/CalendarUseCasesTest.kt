package com.pockbloom.app.domain.usecase

import com.pockbloom.app.domain.calculation.DayStatus
import com.pockbloom.app.domain.calculation.WeeklyTargetResolver
import com.pockbloom.app.domain.model.AllocationKind.ALLOCATE
import com.pockbloom.app.domain.model.MonthlyBudget
import com.pockbloom.app.domain.model.TransactionType.EXPENSE
import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.testing.FakeBudgetRepository
import com.pockbloom.app.testing.FakeCategoryRepository
import com.pockbloom.app.testing.FakeGoalLedgerRepository
import com.pockbloom.app.testing.FakeTransactionRepository
import com.pockbloom.app.testing.FakeUserSettingsRepository
import com.pockbloom.app.testing.FakeWeeklyTargetRepository
import com.pockbloom.app.testing.allocation
import com.pockbloom.app.testing.category
import com.pockbloom.app.testing.fixedClock
import com.pockbloom.app.testing.transaction
import com.pockbloom.app.testing.weeklyTarget
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** ObserveCalendarUseCase (R8.6, R9, core invariant) and SetWeeklyTargetUseCase (R8.1). Today: Thu 12 Nov 2026. */
class CalendarUseCasesTest {

    private val clock = fixedClock()
    private val today = LocalDate.of(2026, 11, 12)
    private val monday = LocalDate.of(2026, 11, 9)
    private val transactions = FakeTransactionRepository()
    private val ledger = FakeGoalLedgerRepository()
    private val targets = FakeWeeklyTargetRepository()
    private val settings = FakeUserSettingsRepository()
    private val observe = ObserveCalendarUseCase(
        transactions,
        FakeCategoryRepository(listOf(category(1, name = "Food"))),
        FakeBudgetRepository(listOf(MonthlyBudget(YearMonth.of(2026, 11), Money(30_000), "RON", 0))),
        ledger,
        targets,
        settings,
        clock,
    )
    private val setTarget = SetWeeklyTargetUseCase(targets, settings, clock)

    @Test fun `R9 the selected day lists only its own transactions with their category`() = runTest {
        transactions.insert(transaction("a", EXPENSE, 1_250, today))
        transactions.insert(transaction("b", EXPENSE, 500, today.minusDays(1)))
        val view = observe(YearMonth.of(2026, 11), today).first()
        assertEquals(listOf("a"), view.selectedTransactions.map { it.transaction.id })
        assertEquals("Food", view.selectedTransactions.single().category?.name)
        assertEquals(Money(1_250), view.selectedDay!!.expenses)
        assertEquals(today, view.today)
    }

    @Test fun `core invariant - the calendar recalculates when records change`() = runTest {
        val month = YearMonth.of(2026, 11)
        assertEquals(DayStatus.NO_ACTIVITY, observe(month, today).first().selectedDay!!.status)
        transactions.insert(transaction("a", EXPENSE, 20_000, today)) // 200.00 > prorated 120.00 on day 12
        assertEquals(DayStatus.OVER_PLAN, observe(month, today).first().selectedDay!!.status)
        transactions.update(transaction("a", EXPENSE, 1_000, today))
        assertEquals(DayStatus.ON_TRACK, observe(month, today).first().selectedDay!!.status)
        transactions.delete("a")
        assertEquals(DayStatus.NO_ACTIVITY, observe(month, today).first().selectedDay!!.status)
    }

    @Test fun `R8_6 the weekly card shows the week of the selected day`() = runTest {
        targets.setTarget(weeklyTarget(LocalDate.of(2026, 11, 2), 5_000))
        ledger.allocations.value = listOf(allocation("a", ALLOCATE, 2_000, LocalDate.of(2026, 11, 3)))

        val past = observe(YearMonth.of(2026, 11), LocalDate.of(2026, 11, 4)).first()
        assertEquals(LocalDate.of(2026, 11, 2), past.week.weekStart)
        assertEquals(Money(2_000), past.week.actual)
        assertEquals(40, past.week.progressPercent)
        assertFalse(past.isCurrentWeek)
        assertEquals(DayStatus.SAVED, past.month.day(LocalDate.of(2026, 11, 3))!!.status)

        val current = observe(YearMonth.of(2026, 11), today).first()
        assertEquals(monday, current.week.weekStart)
        assertEquals(Money.ZERO, current.week.actual)
        assertTrue(current.isCurrentWeek)
    }

    @Test fun `R8_6 the week of the 1st can start in the previous month`() = runTest {
        val view = observe(YearMonth.of(2026, 12), LocalDate.of(2026, 12, 1)).first()
        assertEquals(LocalDate.of(2026, 11, 30), view.week.weekStart)
        assertEquals(LocalDate.of(2026, 12, 6), view.week.weekEnd)
    }

    @Test fun `R8_1 setting a target writes it for this week's Monday`() = runTest {
        assertEquals(SetWeeklyTargetResult.Saved, setTarget("70"))
        val stored = targets.items.value.single()
        assertEquals(monday, stored.weekStart)
        assertEquals(Money(7_000), stored.amount)
        assertEquals("RON", stored.currencyCode)
        assertEquals(Money(7_000), observe(YearMonth.of(2026, 11), today).first().week.target)
    }

    @Test fun `R8_1 a new target leaves past weeks unchanged`() = runTest {
        targets.setTarget(weeklyTarget(LocalDate.of(2026, 11, 2), 5_000))
        setTarget("70")
        val all = targets.items.value
        assertEquals(Money(5_000), WeeklyTargetResolver.targetFor(LocalDate.of(2026, 11, 2), all, "RON"))
        assertEquals(Money(7_000), WeeklyTargetResolver.targetFor(monday, all, "RON"))
        assertEquals(Money(7_000), WeeklyTargetResolver.targetFor(LocalDate.of(2026, 11, 16), all, "RON"))
    }

    @Test fun `R8_1 removing the target stores 0, meaning no target`() = runTest {
        setTarget("70")
        setTarget.clear()
        assertEquals(Money.ZERO, targets.items.value.single().amount)
        assertNull(observe(YearMonth.of(2026, 11), today).first().week.target)
    }

    @Test fun `R1 an invalid target is rejected and nothing is stored`() = runTest {
        assertEquals(SetWeeklyTargetResult.Invalid(AmountError.NOT_POSITIVE), setTarget("0"))
        assertEquals(SetWeeklyTargetResult.Invalid(AmountError.EMPTY), setTarget(""))
        assertEquals(SetWeeklyTargetResult.Invalid(AmountError.TOO_MANY_DECIMALS), setTarget("1.234"))
        assertTrue(targets.items.value.isEmpty())
    }
}
