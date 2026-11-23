package com.pockbloom.app.feature.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.MoneyInput
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.repository.GoalImageStore
import com.pockbloom.app.domain.repository.GoalRepository
import com.pockbloom.app.domain.repository.UserSettingsRepository
import com.pockbloom.app.domain.usecase.SaveGoalResult
import com.pockbloom.app.domain.usecase.SaveGoalUseCase
import com.pockbloom.app.domain.validation.GoalDateError
import com.pockbloom.app.domain.validation.GoalInput
import com.pockbloom.app.domain.validation.GoalTitleError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

data class GoalEditorUiState(
    val isLoading: Boolean = true,
    val isEditing: Boolean = false,
    val notFound: Boolean = false,
    val currencyCode: String = SupportedCurrency.DEFAULT.code,
    val today: LocalDate = LocalDate.of(2000, 1, 1),
    val title: String = "",
    val targetText: String = "",
    val targetDate: LocalDate? = null,
    val imagePath: String? = null,
    val isImageLoading: Boolean = false,
    val imageFailed: Boolean = false,
    val titleError: GoalTitleError? = null,
    val targetError: AmountError? = null,
    val dateError: GoalDateError? = null,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
    val savedGoalId: String? = null,
)

/**
 * Create or edit a goal (R7.1, R7.9). A picked photo is copied into app storage right away so it can be
 * previewed; if the user leaves without saving, that copy is deleted again.
 */
class GoalEditorViewModel(
    private val goalId: String?,
    private val goals: GoalRepository,
    private val images: GoalImageStore,
    private val saveGoal: SaveGoalUseCase,
    settings: UserSettingsRepository,
    private val clock: Clock,
) : ViewModel() {

    private val _uiState = MutableStateFlow(GoalEditorUiState())
    val uiState: StateFlow<GoalEditorUiState> = _uiState.asStateFlow()

    /** A copied photo that no saved goal points to yet. */
    private var pendingImage: String? = null

    init {
        viewModelScope.launch {
            val currency = settings.settings.first().activeCurrency.code
            val today = LocalDate.now(clock)
            if (goalId == null) {
                _uiState.update { it.copy(isLoading = false, currencyCode = currency, today = today) }
                return@launch
            }
            val goal = goals.getById(goalId)
            _uiState.update {
                if (goal == null) {
                    it.copy(isLoading = false, notFound = true, isEditing = true)
                } else {
                    it.copy(
                        isLoading = false,
                        isEditing = true,
                        currencyCode = goal.currencyCode,
                        today = today,
                        title = goal.title,
                        targetText = MoneyInput.toInputText(goal.target),
                        targetDate = goal.targetDate,
                        imagePath = goal.imagePath,
                    )
                }
            }
        }
    }

    fun onTitleChange(text: String) = _uiState.update { it.copy(title = text.take(60), titleError = null) }
    fun onTargetChange(text: String) = _uiState.update { it.copy(targetText = text.take(16), targetError = null) }
    fun onDateChange(date: LocalDate?) = _uiState.update { it.copy(targetDate = date, dateError = null) }

    fun onPhotoPicked(uri: String) {
        _uiState.update { it.copy(isImageLoading = true, imageFailed = false) }
        viewModelScope.launch {
            val path = images.import(uri)
            if (path == null) {
                _uiState.update { it.copy(isImageLoading = false, imageFailed = true) }
            } else {
                discardPending()
                pendingImage = path
                _uiState.update { it.copy(isImageLoading = false, imagePath = path) }
            }
        }
    }

    fun removePhoto() {
        discardPending()
        _uiState.update { it.copy(imagePath = null, imageFailed = false) }
    }

    fun save() {
        val s = _uiState.value
        if (s.isSaving || s.isImageLoading) return
        _uiState.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                when (val result = saveGoal(goalId, GoalInput(s.title, s.targetText, s.targetDate), s.imagePath)) {
                    is SaveGoalResult.Saved -> {
                        pendingImage = null // now owned by the goal
                        _uiState.update { it.copy(isSaving = false, savedGoalId = result.goalId) }
                    }
                    is SaveGoalResult.Invalid -> _uiState.update {
                        val v = result.validation
                        it.copy(isSaving = false, titleError = v.titleError, targetError = v.targetError, dateError = v.dateError)
                    }
                    SaveGoalResult.NotFound -> _uiState.update { it.copy(isSaving = false, notFound = true) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, saveFailed = true) }
            }
        }
    }

    private fun discardPending() {
        pendingImage?.let(images::delete)
        pendingImage = null
    }

    override fun onCleared() {
        discardPending()
    }
}
