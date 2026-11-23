package com.pockbloom.app.feature.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pockbloom.app.domain.calculation.LedgerError
import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.usecase.GoalDetails
import com.pockbloom.app.domain.usecase.GoalMoneyResult
import com.pockbloom.app.domain.usecase.GoalMoneyUseCase
import com.pockbloom.app.domain.usecase.ObserveGoalsUseCase
import com.pockbloom.app.domain.calculation.GoalLedgerRules
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GoalMoneyUiState(
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val details: GoalDetails? = null,
    val amountText: String = "",
    val note: String = "",
    val amountError: AmountError? = null,
    val ledgerError: LedgerError? = null,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
    /** Set after a successful write: the success message replaces the form. */
    val doneAmount: Money? = null,
)

/** "Add to goal" (R7.3) or "Take out" (R7.4) for one goal. */
class GoalMoneyViewModel(
    private val goalId: String,
    val isWithdraw: Boolean,
    observeGoals: ObserveGoalsUseCase,
    private val goalMoney: GoalMoneyUseCase,
) : ViewModel() {

    private data class Form(
        val amountText: String = "",
        val note: String = "",
        val amountError: AmountError? = null,
        val ledgerError: LedgerError? = null,
        val isSaving: Boolean = false,
        val saveFailed: Boolean = false,
        val doneAmount: Money? = null,
    )

    private val form = MutableStateFlow(Form())

    val uiState: StateFlow<GoalMoneyUiState> = combine(observeGoals.details(goalId), form) { details, f ->
        GoalMoneyUiState(
            isLoading = false,
            notFound = details == null,
            details = details,
            amountText = f.amountText,
            note = f.note,
            amountError = f.amountError,
            ledgerError = f.ledgerError,
            isSaving = f.isSaving,
            saveFailed = f.saveFailed,
            doneAmount = f.doneAmount,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GoalMoneyUiState())

    fun onAmountChange(text: String) = form.update { it.copy(amountText = text.take(16), amountError = null, ledgerError = null) }
    fun onNoteChange(text: String) = form.update { it.copy(note = text.take(GoalLedgerRules.MAX_NOTE_LENGTH)) }

    fun save() {
        val f = form.value
        if (f.isSaving || f.doneAmount != null) return
        form.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                val result = if (isWithdraw) goalMoney.withdraw(goalId, f.amountText, f.note) else goalMoney.allocate(goalId, f.amountText, f.note)
                form.update {
                    when (result) {
                        is GoalMoneyResult.Done -> it.copy(isSaving = false, doneAmount = result.amount)
                        is GoalMoneyResult.InvalidAmount -> it.copy(isSaving = false, amountError = result.error)
                        is GoalMoneyResult.Refused -> it.copy(isSaving = false, ledgerError = result.error)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                form.update { it.copy(isSaving = false, saveFailed = true) }
            }
        }
    }
}
