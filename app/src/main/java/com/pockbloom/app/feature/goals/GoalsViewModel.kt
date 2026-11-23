package com.pockbloom.app.feature.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pockbloom.app.domain.usecase.GoalBoard
import com.pockbloom.app.domain.usecase.ObserveGoalsUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface GoalsUiState {
    data object Loading : GoalsUiState
    data object Error : GoalsUiState
    data class Content(val board: GoalBoard) : GoalsUiState
}

class GoalsViewModel(observeGoals: ObserveGoalsUseCase) : ViewModel() {
    private val retries = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<GoalsUiState> = retries
        .flatMapLatest {
            observeGoals.board()
                .map<GoalBoard, GoalsUiState> { GoalsUiState.Content(it) }
                .catch { emit(GoalsUiState.Error) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GoalsUiState.Loading)

    fun retry() {
        retries.value++
    }
}
