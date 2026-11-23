package com.pockbloom.app.domain.usecase

import com.pockbloom.app.domain.calculation.CalendarCalculator
import com.pockbloom.app.domain.calculation.CalendarDay
import com.pockbloom.app.domain.calculation.CalendarMonth
import com.pockbloom.app.domain.calculation.WeekSummary
import com.pockbloom.app.domain.calculation.WeeklySavingsCalculator
import com.pockbloom.app.domain.calculation.Weeks
import com.pockbloom.app.domain.model.TransactionWithCategory
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.repository.BudgetRepository
import com.pockbloom.app.domain.repository.CategoryRepository
import com.pockbloom.app.domain.repository.GoalLedgerRepository
import com.pockbloom.app.domain.repository.TransactionRepository
import com.pockbloom.app.domain.repository.UserSettingsRepository
import com.pockbloom.app.domain.repository.WeeklyTargetRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth

/** Everything the Calendar tab shows for one month and one selected day (FINANCIAL_RULES R8, R9). */
data class CalendarView(
    val currency: SupportedCurrency,
    val today: LocalDate,
    val month: CalendarMonth,
    val selectedDate: LocalDate,
    val selectedDay: CalendarDay?,
    /** Transactions dated on the selected day, newest first, in every currency (R9). */
    val selectedTransactions: List<TransactionWithCategory>,
    /** The week that contains the selected day (R8.6). */
    val week: WeekSummary,
    /** Only the current week's target can be edited (R8.1). */
    val isCurrentWeek: Boolean,
)

/** Recalculated from persisted records on every change (core invariant). */
class ObserveCalendarUseCase(
    private val transactions: TransactionRepository,
    private val categories: CategoryRepository,
    private val budgets: BudgetRepository,
    private val goalLedger: GoalLedgerRepository,
    private val weeklyTargets: WeeklyTargetRepository,
    private val settings: UserSettingsRepository,
    private val clock: Clock,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(month: YearMonth, selectedDate: LocalDate): Flow<CalendarView> =
        settings.settings.flatMapLatest { userSettings ->
            val currency = userSettings.activeCurrency
            combine(
                transactions.observeAll(),
                categories.observeAll(),
                budgets.observeAll(),
                goalLedger.observeAllocations(),
                weeklyTargets.observeAll(),
            ) { allTransactions, allCategories, allBudgets, allocations, targets ->
                val today = LocalDate.now(clock)
                val byId = allCategories.associateBy { it.id }
                val calendarMonth = CalendarCalculator.month(
                    month = month,
                    today = today,
                    transactions = allTransactions,
                    allocations = allocations,
                    budgets = allBudgets,
                    activeCurrency = currency.code,
                )
                CalendarView(
                    currency = currency,
                    today = today,
                    month = calendarMonth,
                    selectedDate = selectedDate,
                    selectedDay = calendarMonth.day(selectedDate),
                    selectedTransactions = allTransactions
                        .filter { it.occurredDate == selectedDate }
                        .map { TransactionWithCategory(it, byId[it.categoryId]) },
                    week = WeeklySavingsCalculator.summarize(selectedDate, targets, allocations, currency.code),
                    isCurrentWeek = Weeks.startOf(selectedDate) == Weeks.startOf(today),
                )
            }
        }
}
