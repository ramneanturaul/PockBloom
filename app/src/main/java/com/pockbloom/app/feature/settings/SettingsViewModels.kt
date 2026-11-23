package com.pockbloom.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pockbloom.app.domain.model.UserSettings
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.repository.UserSettingsRepository
import com.pockbloom.app.domain.usecase.ChangeCurrencyUseCase
import com.pockbloom.app.domain.usecase.CurrencyChange
import com.pockbloom.app.domain.usecase.NicknameRules
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Whole-data operations (R13). Implemented by the app container; faked in tests. */
interface DataControls {
    /** R13.2: writes the JSON export to the document the user picked. @return false if it couldn't be written. */
    suspend fun export(uri: String): Boolean

    /** R13.3 */
    suspend fun setDemoMode(enabled: Boolean)

    /** R13.1 */
    suspend fun deleteAll()
}

enum class ExportStatus { IDLE, WORKING, DONE, FAILED }

data class ProfileUiState(
    val settings: UserSettings? = null,
    val export: ExportStatus = ExportStatus.IDLE,
    /** Demo switch or deletion in progress; the screen shows a spinner and blocks the buttons. */
    val isBusy: Boolean = false,
    val failed: Boolean = false,
    val nicknameTooLong: Boolean = false,
)

/** Profile and settings (MASTER_PROMPT feature H). */
class ProfileViewModel(
    private val settings: UserSettingsRepository,
    private val data: DataControls,
) : ViewModel() {

    private val local = MutableStateFlow(ProfileUiState())

    val uiState: StateFlow<ProfileUiState> = combine(settings.settings, local) { s, l -> l.copy(settings = s) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    /** @return true when saved, so the dialog can close. */
    fun saveNickname(text: String): Boolean {
        if (!NicknameRules.isValid(text)) {
            local.update { it.copy(nicknameTooLong = true) }
            return false
        }
        local.update { it.copy(nicknameTooLong = false) }
        viewModelScope.launch { run { settings.setNickname(NicknameRules.normalize(text)) } }
        return true
    }

    fun clearNicknameError() = local.update { it.copy(nicknameTooLong = false) }

    fun export(uri: String) {
        local.update { it.copy(export = ExportStatus.WORKING) }
        viewModelScope.launch {
            val ok = try {
                data.export(uri)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
            local.update { it.copy(export = if (ok) ExportStatus.DONE else ExportStatus.FAILED) }
        }
    }

    fun setDemoMode(enabled: Boolean) = busy { data.setDemoMode(enabled) }

    fun deleteAll() = busy { data.deleteAll() }

    private fun busy(block: suspend () -> Unit) {
        if (local.value.isBusy) return
        local.update { it.copy(isBusy = true, failed = false) }
        viewModelScope.launch {
            // On success the whole UI restarts with the new data, so this ViewModel is cleared.
            run(block)
            local.update { it.copy(isBusy = false) }
        }
    }

    private suspend fun run(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            local.update { it.copy(failed = true) }
        }
    }
}

data class CurrencyUiState(
    val active: SupportedCurrency? = null,
    /** R11.5: records exist; waiting for the user's confirmation. */
    val pending: CurrencyChange.NeedsConfirmation? = null,
    /** Set after a change, for the confirmation message. */
    val changedTo: SupportedCurrency? = null,
    val failed: Boolean = false,
)

/** R11.4–R11.5: choose the active currency. Nothing is ever converted. */
class CurrencyViewModel(
    settings: UserSettingsRepository,
    private val changeCurrency: ChangeCurrencyUseCase,
) : ViewModel() {

    private val local = MutableStateFlow(CurrencyUiState())

    val uiState: StateFlow<CurrencyUiState> = combine(settings.settings, local) { s, l -> l.copy(active = s.activeCurrency) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CurrencyUiState())

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun select(currency: SupportedCurrency) = launch {
        when (val change = changeCurrency.request(currency)) {
            CurrencyChange.Unchanged -> Unit
            CurrencyChange.Changed -> local.update { it.copy(changedTo = currency, pending = null) }
            is CurrencyChange.NeedsConfirmation -> local.update { it.copy(pending = change) }
        }
    }

    fun confirm() {
        val pending = local.value.pending ?: return
        launch {
            changeCurrency.confirm(pending.to)
            local.update { it.copy(pending = null, changedTo = pending.to) }
        }
    }

    fun dismiss() = local.update { it.copy(pending = null) }

    private fun launch(block: suspend () -> Unit) {
        if (_busy.value) return
        _busy.value = true
        local.update { it.copy(failed = false) }
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                local.update { it.copy(failed = true) }
            } finally {
                _busy.value = false
            }
        }
    }
}
