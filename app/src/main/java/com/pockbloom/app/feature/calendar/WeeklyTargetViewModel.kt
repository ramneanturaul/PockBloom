package com.pockbloom.app.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pockbloom.app.domain.calculation.WeeklyTargetResolver
import com.pockbloom.app.domain.calculation.Weeks
import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.MoneyInput
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.repository.UserSettingsRepository
import com.pockbloom.app.domain.repository.WeeklyTargetRepository
import com.pockbloom.app.domain.usecase.SetWeeklyTargetResult
import com.pockbloom.app.domain.usecase.SetWeeklyTargetUseCase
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
import java.time.LocalDate

data class WeeklyTargetUiState(
    val isLoading: Boolean = true,
    val weekStart: LocalDate = LocalDate.of(2000, 1, 3),
    val currency: SupportedCurrency = SupportedCurrency.DEFAULT,
    /** The target in effect this week, after carry-forward (R8.1); null = no target. */
    val currentTarget: Money? = null,
    val amountText: String = "",
    val error: AmountError? = null,
    val saveFailed: Boolean = false,
    val saved: Boolean = false,
)

/** Sets or removes the current week's savings target (R8.1). */
class WeeklyTargetViewModel(
    targets: WeeklyTargetRepository,
    settings: UserSettingsRepository,
    private val setTarget: SetWeeklyTargetUseCase,
    private val clock: Clock,
) : ViewModel() {

    private data class Form(
        val amountText: String? = null,
        val error: AmountError? = null,
        val saveFailed: Boolean = false,
        val saved: Boolean = false,
    )

    private val form = MutableStateFlow(Form())

    val uiState: StateFlow<WeeklyTargetUiState> =
        combine(targets.observeAll(), settings.settings, form) { all, s, f ->
            val weekStart = Weeks.startOf(LocalDate.now(clock))
            val current = WeeklyTargetResolver.targetFor(weekStart, all, s.activeCurrency.code)
            WeeklyTargetUiState(
                isLoading = false,
                weekStart = weekStart,
                currency = s.activeCurrency,
                currentTarget = current,
                amountText = f.amountText ?: current?.let(MoneyInput::toInputText).orEmpty(),
                error = f.error,
                saveFailed = f.saveFailed,
                saved = f.saved,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WeeklyTargetUiState())

    fun onAmountChange(text: String) = form.update { it.copy(amountText = text.take(16), error = null) }

    fun save() = launchSafely {
        val text = uiState.first { !it.isLoading }.amountText
        when (val result = setTarget(text)) {
            SetWeeklyTargetResult.Saved -> form.update { it.copy(saved = true, saveFailed = false) }
            is SetWeeklyTargetResult.Invalid -> form.update { it.copy(error = result.error) }
        }
    }

    /** R8.1: 0 means "no target" from this week on. */
    fun remove() = launchSafely {
        setTarget.clear()
        form.update { it.copy(saved = true, saveFailed = false) }
    }

    private fun launchSafely(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                form.update { it.copy(saveFailed = true) }
            }
        }
    }
}
