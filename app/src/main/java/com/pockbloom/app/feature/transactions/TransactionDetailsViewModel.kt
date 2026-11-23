package com.pockbloom.app.feature.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pockbloom.app.domain.model.TransactionWithCategory
import com.pockbloom.app.domain.repository.CategoryRepository
import com.pockbloom.app.domain.repository.TransactionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface TransactionDetailsUiState {
    data object Loading : TransactionDetailsUiState
    data object NotFound : TransactionDetailsUiState
    data object Error : TransactionDetailsUiState
    data class Content(val item: TransactionWithCategory) : TransactionDetailsUiState
}

class TransactionDetailsViewModel(
    private val transactionId: String,
    private val transactions: TransactionRepository,
    categories: CategoryRepository,
) : ViewModel() {

    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted

    private val _deleteFailed = MutableStateFlow(false)
    val deleteFailed: StateFlow<Boolean> = _deleteFailed

    val uiState: StateFlow<TransactionDetailsUiState> =
        combine(transactions.observeById(transactionId), categories.observeAll()) { t, all ->
            if (t == null) TransactionDetailsUiState.NotFound
            else TransactionDetailsUiState.Content(TransactionWithCategory(t, all.firstOrNull { it.id == t.categoryId }))
        }
            .catch { emit(TransactionDetailsUiState.Error) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionDetailsUiState.Loading)

    /** R4.6: called only after the user confirmed. */
    fun delete() {
        viewModelScope.launch {
            try {
                transactions.delete(transactionId)
                _deleted.value = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _deleteFailed.update { true }
            }
        }
    }
}
