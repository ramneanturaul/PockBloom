package com.pockbloom.app.feature.rewards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pockbloom.app.domain.usecase.GamificationUseCase
import com.pockbloom.app.domain.usecase.ObserveRewardsUseCase
import com.pockbloom.app.domain.usecase.RewardsOverview
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface RewardsUiState {
    data object Loading : RewardsUiState
    data object Error : RewardsUiState
    data class Content(val overview: RewardsOverview) : RewardsUiState
}

/** Feedback for the "Daily check-in" button. */
data class CheckInUiState(
    val isSaving: Boolean = false,
    /** Coins earned by the check-in just made; null before any check-in on this screen. */
    val earnedCoins: Int? = null,
    val failed: Boolean = false,
)

/** Streak, coins and badges (R10), plus the daily check-in. Used by the Rewards tab and the dashboard's streak card. */
class RewardsViewModel(
    observeRewards: ObserveRewardsUseCase,
    private val gamification: GamificationUseCase,
) : ViewModel() {

    private val retries = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<RewardsUiState> = retries
        .flatMapLatest {
            observeRewards()
                .map<RewardsOverview, RewardsUiState> { RewardsUiState.Content(it) }
                .catch { emit(RewardsUiState.Error) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RewardsUiState.Loading)

    private val _checkIn = MutableStateFlow(CheckInUiState())
    val checkIn: StateFlow<CheckInUiState> = _checkIn.asStateFlow()

    fun retry() {
        retries.value++
    }

    /** R10.1–R10.2: a second check-in on the same day changes nothing. */
    fun checkIn() {
        if (_checkIn.value.isSaving) return
        _checkIn.update { it.copy(isSaving = true, failed = false) }
        viewModelScope.launch {
            try {
                val result = gamification.checkIn()
                _checkIn.update { it.copy(isSaving = false, earnedCoins = if (result.isNewDay) result.coinsEarned else it.earnedCoins) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _checkIn.update { it.copy(isSaving = false, failed = true) }
            }
        }
    }
}
