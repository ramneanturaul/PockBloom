package com.pockbloom.app.feature.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pockbloom.app.domain.calculation.LedgerError
import com.pockbloom.app.domain.usecase.DeleteGoalUseCase
import com.pockbloom.app.domain.usecase.GoalDetails
import com.pockbloom.app.domain.usecase.GoalMoneyResult
import com.pockbloom.app.domain.usecase.GoalMoneyUseCase
import com.pockbloom.app.domain.usecase.ObserveGoalsUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface GoalDetailsUiState {
    data object Loading : GoalDetailsUiState
    data object Error : GoalDetailsUiState
    data object NotFound : GoalDetailsUiState
    data class Content(val details: GoalDetails) : GoalDetailsUiState
}

/** One-off things the screen shows on top of the content. */
data class GoalDetailsEvents(
    /** R7.8: the goal just reached its target for the first time while this screen was on the back stack. */
    val celebrate: Boolean = false,
    val undoError: LedgerError? = null,
    val actionFailed: Boolean = false,
    val deleted: Boolean = false,
)

class GoalDetailsViewModel(
    private val goalId: String,
    observeGoals: ObserveGoalsUseCase,
    private val goalMoney: GoalMoneyUseCase,
    private val deleteGoal: DeleteGoalUseCase,
) : ViewModel() {

    private val _events = MutableStateFlow(GoalDetailsEvents())
    val events: StateFlow<GoalDetailsEvents> = _events.asStateFlow()

    /** firstCompletedAt as first seen; a later change from null to a value means "just completed". */
    private var seenCompletion: Long? = null
    private var hasSeenGoal = false

    /**
     * Collected eagerly (not only while visible) so a completion that happens on the "Add to goal" or
     * "Edit goal" screen on top of this one is noticed, and celebrated once, when the user comes back.
     */
    val uiState: StateFlow<GoalDetailsUiState> = observeGoals.details(goalId)
        .onEach { details -> details?.let { detectCompletion(it.progress.goal.firstCompletedAt) } }
        .map { if (it == null) GoalDetailsUiState.NotFound else GoalDetailsUiState.Content(it) }
        .catch { emit(GoalDetailsUiState.Error) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, GoalDetailsUiState.Loading)

    private fun detectCompletion(firstCompletedAt: Long?) {
        if (hasSeenGoal && seenCompletion == null && firstCompletedAt != null) {
            _events.update { it.copy(celebrate = true) }
        }
        hasSeenGoal = true
        seenCompletion = firstCompletedAt
    }

    fun dismissCelebration() = _events.update { it.copy(celebrate = false) }
    fun dismissUndoError() = _events.update { it.copy(undoError = null, actionFailed = false) }

    /** R7.5 */
    fun undo(allocationId: String) = launchSafely {
        when (val result = goalMoney.reverse(goalId, allocationId)) {
            is GoalMoneyResult.Refused -> _events.update { it.copy(undoError = result.error) }
            else -> Unit
        }
    }

    /** R7.10 */
    fun delete() = launchSafely {
        if (deleteGoal(goalId)) _events.update { it.copy(deleted = true) }
    }

    private fun launchSafely(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.update { it.copy(actionFailed = true) }
            }
        }
    }
}
