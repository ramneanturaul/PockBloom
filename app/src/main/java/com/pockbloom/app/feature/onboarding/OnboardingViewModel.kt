package com.pockbloom.app.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.usecase.CompleteOnboardingUseCase
import com.pockbloom.app.domain.usecase.NicknameRules
import com.pockbloom.app.domain.usecase.OnboardingInput
import com.pockbloom.app.domain.usecase.OnboardingResult
import com.pockbloom.app.domain.usecase.OnboardingValidation
import com.pockbloom.app.domain.validation.GoalValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OnboardingStep { WELCOME, ABOUT_YOU, PLAN, GOAL }

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.WELCOME,
    val input: OnboardingInput = OnboardingInput(),
    /** Errors of the current step, shown after the user tried to continue. */
    val validation: OnboardingValidation = OnboardingValidation(),
    val isSaving: Boolean = false,
    val failed: Boolean = false,
) {
    val stepNumber: Int get() = step.ordinal + 1
    val stepCount: Int get() = OnboardingStep.entries.size
}

/** First-launch setup (MASTER_PROMPT feature A). Everything is kept in the ViewModel, so rotation keeps it. */
class OnboardingViewModel(private val complete: CompleteOnboardingUseCase) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    private fun edit(block: (OnboardingInput) -> OnboardingInput) =
        _uiState.update { it.copy(input = block(it.input), validation = OnboardingValidation(), failed = false) }

    fun onNickname(text: String) = edit { it.copy(nickname = text.take(NicknameRules.MAX_LENGTH + 10)) }
    fun onCurrency(currency: SupportedCurrency) = edit { it.copy(currency = currency) }
    fun onBudget(text: String) = edit { it.copy(budgetText = text.take(MAX_AMOUNT_INPUT)) }
    fun onStartingBalance(text: String) = edit { it.copy(startingBalanceText = text.take(MAX_AMOUNT_INPUT)) }
    fun onGoalTitle(text: String) = edit { it.copy(goalTitle = text.take(GoalValidator.MAX_TITLE_LENGTH + 10)) }
    fun onGoalTarget(text: String) = edit { it.copy(goalTargetText = text.take(MAX_AMOUNT_INPUT)) }

    /** Moves on only when the current step is valid. */
    fun next() {
        val s = _uiState.value
        val all = complete.validate(s.input)
        val stepValidation = when (s.step) {
            OnboardingStep.WELCOME -> OnboardingValidation()
            OnboardingStep.ABOUT_YOU -> OnboardingValidation(nicknameTooLong = all.nicknameTooLong)
            OnboardingStep.PLAN -> OnboardingValidation(budgetError = all.budgetError, startingBalanceError = all.startingBalanceError)
            OnboardingStep.GOAL -> all
        }
        if (!stepValidation.isValid) {
            _uiState.update { it.copy(validation = stepValidation) }
            return
        }
        if (s.step == OnboardingStep.GOAL) finish() else _uiState.update { it.copy(step = OnboardingStep.entries[s.step.ordinal + 1]) }
    }

    fun back() = _uiState.update {
        if (it.step == OnboardingStep.WELCOME) it else it.copy(step = OnboardingStep.entries[it.step.ordinal - 1], validation = OnboardingValidation())
    }

    /** "Skip for now" on the goal step: finish without a goal. */
    fun skipGoal() {
        edit { it.copy(goalTitle = "", goalTargetText = "") }
        finish()
    }

    private fun finish() {
        val s = _uiState.value
        if (s.isSaving) return
        _uiState.update { it.copy(isSaving = true, failed = false) }
        viewModelScope.launch {
            try {
                when (val result = complete(s.input)) {
                    // The root screen switches to the app as soon as the completion is stored.
                    OnboardingResult.Completed -> _uiState.update { it.copy(isSaving = false) }
                    is OnboardingResult.Invalid -> _uiState.update { it.copy(isSaving = false, validation = result.validation) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, failed = true) }
            }
        }
    }

    private companion object {
        const val MAX_AMOUNT_INPUT = 16
    }
}
