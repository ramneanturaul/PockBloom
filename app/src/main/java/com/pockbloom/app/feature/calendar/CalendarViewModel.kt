package com.pockbloom.app.feature.calendar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pockbloom.app.domain.usecase.CalendarView
import com.pockbloom.app.domain.usecase.ObserveCalendarUseCase
import com.pockbloom.app.domain.validation.TransactionValidator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth

sealed interface CalendarUiState {
    data object Loading : CalendarUiState
    data object Error : CalendarUiState
    data class Content(
        val view: CalendarView,
        val canGoPrevious: Boolean,
        val canGoNext: Boolean,
        /** Today is already the visible, selected day, so the "Today" shortcut is hidden. */
        val isShowingToday: Boolean,
    ) : CalendarUiState
}

/**
 * Month navigation and day selection. The visible month and the selected day survive rotation
 * and process death through [SavedStateHandle].
 */
class CalendarViewModel(
    private val observeCalendar: ObserveCalendarUseCase,
    private val clock: Clock,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private data class Selection(val month: YearMonth, val date: LocalDate)

    private val today: LocalDate get() = LocalDate.now(clock)

    /** Records can't be dated before 2000-01-01 (R4.2) or in the future (R4.3), so there is nothing to see outside. */
    private val firstMonth: YearMonth = YearMonth.from(TransactionValidator.EARLIEST_DATE)
    private val lastMonth: YearMonth get() = YearMonth.from(today)

    private val selection = MutableStateFlow(
        Selection(
            month = savedState.get<String>(KEY_MONTH)?.let(YearMonth::parse) ?: YearMonth.from(today),
            date = savedState.get<String>(KEY_DATE)?.let(LocalDate::parse) ?: today,
        ),
    )
    private val retries = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<CalendarUiState> = combine(selection, retries) { s, _ -> s }
        .flatMapLatest { s ->
            observeCalendar(s.month, s.date)
                .map<CalendarView, CalendarUiState> { view ->
                    CalendarUiState.Content(
                        view = view,
                        canGoPrevious = s.month > firstMonth,
                        canGoNext = s.month < lastMonth,
                        isShowingToday = s.month == lastMonth && s.date == today,
                    )
                }
                .catch { emit(CalendarUiState.Error) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarUiState.Loading)

    fun previousMonth() = showMonth(selection.value.month.minusMonths(1))

    fun nextMonth() = showMonth(selection.value.month.plusMonths(1))

    /** Back to the current month with today selected. */
    fun goToToday() = update(Selection(YearMonth.from(today), today))

    fun selectDay(date: LocalDate) {
        if (YearMonth.from(date) != selection.value.month) return
        update(selection.value.copy(date = date))
    }

    fun retry() {
        retries.value++
    }

    /** The current month opens on today; any other month opens on its 1st. */
    private fun showMonth(month: YearMonth) {
        if (month < firstMonth || month > lastMonth) return
        update(Selection(month, if (month == YearMonth.from(today)) today else month.atDay(1)))
    }

    private fun update(new: Selection) {
        selection.value = new
        savedState[KEY_MONTH] = new.month.toString()
        savedState[KEY_DATE] = new.date.toString()
    }

    private companion object {
        const val KEY_MONTH = "calendar_month"
        const val KEY_DATE = "calendar_date"
    }
}
