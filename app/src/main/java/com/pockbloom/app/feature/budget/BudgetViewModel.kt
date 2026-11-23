package com.pockbloom.app.feature.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pockbloom.app.domain.calculation.BudgetResolver
import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.MoneyInput
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.repository.BudgetRepository
import com.pockbloom.app.domain.repository.UserSettingsRepository
import com.pockbloom.app.domain.usecase.SetBudgetResult
import com.pockbloom.app.domain.usecase.SetMonthlyBudgetUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.YearMonth

data class BudgetUiState(
    val isLoading: Boolean = true,
    val month: YearMonth = YearMonth.of(2000, 1),
    val currency: SupportedCurrency = SupportedCurrency.DEFAULT,
    val currentBudget: Money? = null,
    val amountText: String = "",
    val error: AmountError? = null,
    val saveFailed: Boolean = false,
    val saved: Boolean = false,
)

class BudgetViewModel(
    budgets: BudgetRepository,
    settings: UserSettingsRepository,
    private val setBudget: SetMonthlyBudgetUseCase,
    private val clock: Clock,
) : ViewModel() {

    private data class Form(
        val amountText: String? = null,
        val error: AmountError? = null,
        val saveFailed: Boolean = false,
        val saved: Boolean = false,
    )

    private val form = MutableStateFlow(Form())

    val uiState: StateFlow<BudgetUiState> =
        combine(budgets.observeAll(), settings.settings, form) { all, s, f ->
            val month = YearMonth.now(clock)
            val current = BudgetResolver.budgetFor(month, all, s.activeCurrency.code)
            BudgetUiState(
                isLoading = false,
                month = month,
                currency = s.activeCurrency,
                currentBudget = current,
                amountText = f.amountText ?: current?.let(MoneyInput::toInputText).orEmpty(),
                error = f.error,
                saveFailed = f.saveFailed,
                saved = f.saved,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BudgetUiState())

    fun onAmountChange(text: String) = form.update { it.copy(amountText = text.take(16), error = null) }

    fun save() {
        viewModelScope.launch {
            val text = uiState.first { !it.isLoading }.amountText
            try {
                when (val result = setBudget(text)) {
                    SetBudgetResult.Saved -> form.update { it.copy(saved = true, saveFailed = false) }
                    is SetBudgetResult.Invalid -> form.update { it.copy(error = result.error) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                form.update { it.copy(saveFailed = true) }
            }
        }
    }
}
