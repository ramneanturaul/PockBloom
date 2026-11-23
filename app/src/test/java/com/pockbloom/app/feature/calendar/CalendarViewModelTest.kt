package com.pockbloom.app.feature.calendar

import androidx.lifecycle.SavedStateHandle
import com.pockbloom.app.domain.model.TransactionType.EXPENSE
import com.pockbloom.app.domain.usecase.ObserveCalendarUseCase
import com.pockbloom.app.testing.FakeBudgetRepository
import com.pockbloom.app.testing.FakeCategoryRepository
import com.pockbloom.app.testing.FakeGoalLedgerRepository
import com.pockbloom.app.testing.FakeTransactionRepository
import com.pockbloom.app.testing.FakeUserSettingsRepository
import com.pockbloom.app.testing.FakeWeeklyTargetRepository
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** Month navigation and day selection, including Dec → Jan and the 2000-01 / current-month limits. */
@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModelTest {

    private val main = UnconfinedTestDispatcher()
    private val transactions = FakeTransactionRepository()

    @Before fun setUp() = Dispatchers.setMain(main)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(today: LocalDate, saved: SavedStateHandle = SavedStateHandle()): CalendarViewModel {
        val clock = fixedClock(today)
        val useCase = ObserveCalendarUseCase(
            transactions, FakeCategoryRepository(listOf(category(1))), FakeBudgetRepository(),
            FakeGoalLedgerRepository(), FakeWeeklyTargetRepository(), FakeUserSettingsRepository(), clock,
        )
        return CalendarViewModel(useCase, clock, saved)
    }

    private val CalendarViewModel.content get() = uiState.value as CalendarUiState.Content

    @Test fun `opens on the current month with today selected`() = runTest(main) {
        val vm = viewModel(LocalDate.of(2026, 11, 12))
        vm.uiState.launchIn(backgroundScope)
        assertEquals(YearMonth.of(2026, 11), vm.content.view.month.month)
        assertEquals(LocalDate.of(2026, 11, 12), vm.content.view.selectedDate)
        assertTrue(vm.content.canGoPrevious)
        assertFalse(vm.content.canGoNext) // nothing can be dated in the future (R4.3)
        assertTrue(vm.content.isShowingToday)
    }

    @Test fun `going back from January shows December of the previous year`() = runTest(main) {
        val vm = viewModel(LocalDate.of(2027, 1, 5))
        vm.uiState.launchIn(backgroundScope)
        vm.previousMonth()
        assertEquals(YearMonth.of(2026, 12), vm.content.view.month.month)
        assertEquals(LocalDate.of(2026, 12, 1), vm.content.view.selectedDate)
        assertEquals(31, vm.content.view.month.days.size)
        assertTrue(vm.content.canGoNext)
        assertFalse(vm.content.isShowingToday)

        vm.nextMonth()
        assertEquals(YearMonth.of(2027, 1), vm.content.view.month.month)
        assertEquals(LocalDate.of(2027, 1, 5), vm.content.view.selectedDate) // back on the current month → today
        vm.nextMonth() // already at the current month: ignored
        assertEquals(YearMonth.of(2027, 1), vm.content.view.month.month)
    }

    @Test fun `leap February shows 29 days`() = runTest(main) {
        val vm = viewModel(LocalDate.of(2028, 3, 10))
        vm.uiState.launchIn(backgroundScope)
        vm.previousMonth()
        assertEquals(29, vm.content.view.month.days.size)
        vm.selectDay(LocalDate.of(2028, 2, 29))
        assertEquals(LocalDate.of(2028, 2, 29), vm.content.view.selectedDate)
        assertEquals(LocalDate.of(2028, 2, 28), vm.content.view.week.weekStart)
    }

    @Test fun `cannot go before January 2000`() = runTest(main) {
        val vm = viewModel(LocalDate.of(2000, 2, 10))
        vm.uiState.launchIn(backgroundScope)
        vm.previousMonth()
        assertEquals(YearMonth.of(2000, 1), vm.content.view.month.month)
        assertFalse(vm.content.canGoPrevious)
        vm.previousMonth()
        assertEquals(YearMonth.of(2000, 1), vm.content.view.month.month)
    }

    @Test fun `selecting a day shows its transactions, days of other months are ignored`() = runTest(main) {
        transactions.insert(transaction("a", EXPENSE, 1_250, LocalDate.of(2026, 11, 3)))
        val vm = viewModel(LocalDate.of(2026, 11, 12))
        vm.uiState.launchIn(backgroundScope)
        vm.selectDay(LocalDate.of(2026, 11, 3))
        assertEquals(listOf("a"), vm.content.view.selectedTransactions.map { it.transaction.id })
        vm.selectDay(LocalDate.of(2026, 10, 3))
        assertEquals(LocalDate.of(2026, 11, 3), vm.content.view.selectedDate)
    }

    @Test fun `Today returns to the current month and today`() = runTest(main) {
        val vm = viewModel(LocalDate.of(2026, 11, 12))
        vm.uiState.launchIn(backgroundScope)
        repeat(14) { vm.previousMonth() }
        assertEquals(YearMonth.of(2025, 9), vm.content.view.month.month)
        vm.goToToday()
        assertEquals(LocalDate.of(2026, 11, 12), vm.content.view.selectedDate)
        assertTrue(vm.content.isShowingToday)
    }

    @Test fun `the visible month and the selected day survive recreation`() = runTest(main) {
        val saved = SavedStateHandle()
        val first = viewModel(LocalDate.of(2026, 11, 12), saved)
        first.uiState.launchIn(backgroundScope)
        first.previousMonth()
        first.selectDay(LocalDate.of(2026, 10, 20))

        val second = viewModel(LocalDate.of(2026, 11, 12), saved)
        second.uiState.launchIn(backgroundScope)
        assertEquals(YearMonth.of(2026, 10), second.content.view.month.month)
        assertEquals(LocalDate.of(2026, 10, 20), second.content.view.selectedDate)
    }
}
