package com.pockbloom.app.feature.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pockbloom.app.domain.model.Category
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.model.TransactionWithCategory
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.sum
import com.pockbloom.app.domain.repository.CategoryRepository
import com.pockbloom.app.domain.repository.TransactionRepository
import com.pockbloom.app.domain.repository.UserSettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.Clock
import java.time.LocalDate

data class DayGroup(val date: LocalDate, val items: List<TransactionWithCategory>)

sealed interface TransactionListUiState {
    data object Loading : TransactionListUiState
    data object Error : TransactionListUiState
    data class Content(
        val filter: TransactionFilter,
        val categories: List<Category>,
        val groups: List<DayGroup>,
        val activeCurrency: String,
        /** Totals of the filtered records in the active currency only (R11). */
        val income: Money,
        val expenses: Money,
    ) : TransactionListUiState
}

class TransactionListViewModel(
    transactions: TransactionRepository,
    categories: CategoryRepository,
    settings: UserSettingsRepository,
    private val clock: Clock,
) : ViewModel() {

    private val filter = MutableStateFlow(TransactionFilter())

    val uiState: StateFlow<TransactionListUiState> =
        combine(transactions.observeAll(), categories.observeAll(), settings.settings, filter) { all, cats, s, f ->
            val today = LocalDate.now(clock)
            val byId = cats.associateBy { it.id }
            val filtered = all.filter { f.matches(it, today) }
            val counted = filtered.filter { it.currencyCode == s.activeCurrency.code }
            TransactionListUiState.Content(
                filter = f,
                // Archived categories stay filterable while past transactions still use them (R5.6).
                categories = cats.filter { c ->
                    (f.type == null || c.type == f.type) && (c.isPickable || all.any { it.categoryId == c.id })
                },
                groups = filtered.groupBy { it.occurredDate }
                    .map { (date, items) -> DayGroup(date, items.map { TransactionWithCategory(it, byId[it.categoryId]) }) },
                activeCurrency = s.activeCurrency.code,
                income = counted.filter { it.type == TransactionType.INCOME }.map { it.amount }.sum(),
                expenses = counted.filter { it.type == TransactionType.EXPENSE }.map { it.amount }.sum(),
            ) as TransactionListUiState
        }
            .catch { emit(TransactionListUiState.Error) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionListUiState.Loading)

    fun setType(type: TransactionType?) = filter.update {
        // A category of the other type would hide everything, so the category filter resets.
        it.copy(type = type, categoryId = null)
    }

    fun setCategory(categoryId: Long?) = filter.update { it.copy(categoryId = categoryId) }
    fun setPeriod(period: PeriodFilter) = filter.update { it.copy(period = period) }
}
