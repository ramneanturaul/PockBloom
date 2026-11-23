package com.pockbloom.app.feature.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pockbloom.app.domain.calculation.AffordabilityResult
import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.MoneyInput
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.usecase.AffordabilityCheck
import com.pockbloom.app.domain.usecase.CheckAffordabilityUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AffordabilityUiState(
    val name: String = "",
    val priceText: String = "",
    val priceError: AmountError? = null,
    val isChecking: Boolean = false,
    val failed: Boolean = false,
    val currency: SupportedCurrency? = null,
    /** The latest check; cleared when the price changes so an old answer is never shown for a new price. */
    val result: AffordabilityResult? = null,
) {
    /** What "Record this expense" prefills (R12.2). */
    val prefillAmount: String get() = result?.let { MoneyInput.toInputText(it.price) }.orEmpty()
    val prefillDescription: String get() = name.trim()
}

/** "Can I afford it?" (R12). Only reads data; recording the expense is the user's explicit choice. */
class AffordabilityViewModel(
    private val checkAffordability: CheckAffordabilityUseCase,
    /** The active currency, shown next to the price before the first check. */
    activeCurrency: Flow<SupportedCurrency>,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AffordabilityUiState())
    val uiState: StateFlow<AffordabilityUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { activeCurrency.collect { c -> _uiState.update { it.copy(currency = c) } } }
    }

    fun onNameChange(text: String) = _uiState.update { it.copy(name = text.take(MAX_NAME_LENGTH)) }

    fun onPriceChange(text: String) =
        _uiState.update { it.copy(priceText = text.take(MAX_PRICE_INPUT), priceError = null, result = null, failed = false) }

    fun check() {
        val s = _uiState.value
        if (s.isChecking) return
        _uiState.update { it.copy(isChecking = true, failed = false) }
        viewModelScope.launch {
            try {
                val check = checkAffordability(s.priceText)
                _uiState.update {
                    when (check) {
                        is AffordabilityCheck.Checked -> it.copy(isChecking = false, currency = check.currency, result = check.result)
                        is AffordabilityCheck.InvalidPrice -> it.copy(isChecking = false, priceError = check.error, result = null)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isChecking = false, failed = true) }
            }
        }
    }

    companion object {
        const val MAX_NAME_LENGTH = 40
        private const val MAX_PRICE_INPUT = 16
    }
}
