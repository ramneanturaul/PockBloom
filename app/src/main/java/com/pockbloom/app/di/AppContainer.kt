package com.pockbloom.app.di

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.pockbloom.app.PockBloomApplication
import com.pockbloom.app.core.common.AppClock
import com.pockbloom.app.data.files.FileGoalImageStore
import com.pockbloom.app.data.local.PockBloomDatabase
import com.pockbloom.app.data.preferences.UserPreferencesDataSource
import com.pockbloom.app.data.repository.DataStoreUserSettingsRepository
import com.pockbloom.app.data.repository.RoomBudgetRepository
import com.pockbloom.app.data.repository.RoomCategoryRepository
import com.pockbloom.app.data.repository.RoomGamificationRepository
import com.pockbloom.app.data.repository.RoomGoalLedgerRepository
import com.pockbloom.app.data.repository.RoomGoalRepository
import com.pockbloom.app.data.repository.RoomTransactionRepository
import com.pockbloom.app.data.repository.RoomWeeklyTargetRepository
import com.pockbloom.app.domain.repository.BudgetRepository
import com.pockbloom.app.domain.repository.CategoryRepository
import com.pockbloom.app.domain.repository.GamificationRepository
import com.pockbloom.app.domain.repository.GoalLedgerRepository
import com.pockbloom.app.domain.repository.GoalRepository
import com.pockbloom.app.domain.repository.TransactionRepository
import com.pockbloom.app.domain.repository.UserSettingsRepository
import com.pockbloom.app.domain.repository.WeeklyTargetRepository
import com.pockbloom.app.domain.usecase.CheckAffordabilityUseCase
import com.pockbloom.app.domain.usecase.DeleteGoalUseCase
import com.pockbloom.app.domain.usecase.GamificationUseCase
import com.pockbloom.app.domain.usecase.ObserveRewardsUseCase
import com.pockbloom.app.domain.usecase.GoalMoneyUseCase
import com.pockbloom.app.domain.usecase.ObserveCalendarUseCase
import com.pockbloom.app.domain.usecase.ObserveGoalsUseCase
import com.pockbloom.app.domain.usecase.SaveGoalUseCase
import com.pockbloom.app.domain.usecase.ObserveDashboardUseCase
import com.pockbloom.app.domain.usecase.SaveCategoryUseCase
import com.pockbloom.app.domain.usecase.SaveTransactionUseCase
import com.pockbloom.app.domain.usecase.SetMonthlyBudgetUseCase
import com.pockbloom.app.domain.usecase.SetWeeklyTargetUseCase

/**
 * Manual dependency wiring (DECISIONS D5.2). Created once by [PockBloomApplication].
 */
class AppContainer(context: Context) {
    val clock: AppClock = AppClock()
    val database: PockBloomDatabase by lazy { PockBloomDatabase.build(context) }
    val userPreferences: UserPreferencesDataSource by lazy { UserPreferencesDataSource(context) }

    val transactionRepository: TransactionRepository by lazy { RoomTransactionRepository(database) }
    val categoryRepository: CategoryRepository by lazy { RoomCategoryRepository(database, clock.clock) }
    val budgetRepository: BudgetRepository by lazy { RoomBudgetRepository(database) }
    val goalLedgerRepository: GoalLedgerRepository by lazy { RoomGoalLedgerRepository(database) }
    val goalRepository: GoalRepository by lazy { RoomGoalRepository(database) }
    val goalImageStore: FileGoalImageStore by lazy { FileGoalImageStore(context) }
    val weeklyTargetRepository: WeeklyTargetRepository by lazy { RoomWeeklyTargetRepository(database) }
    val userSettingsRepository: UserSettingsRepository by lazy { DataStoreUserSettingsRepository(userPreferences) }
    val gamificationRepository: GamificationRepository by lazy { RoomGamificationRepository(database) }

    /** Streaks, coins and badges (R10); also the hook financial use cases call after a write. */
    val gamification by lazy {
        GamificationUseCase(gamificationRepository, weeklyTargetRepository, goalLedgerRepository, userSettingsRepository, clock.clock)
    }
    val observeRewards by lazy { ObserveRewardsUseCase(gamificationRepository, clock.clock) }

    val saveTransaction by lazy {
        SaveTransactionUseCase(transactionRepository, categoryRepository, userSettingsRepository, clock.clock, progress = gamification)
    }
    val saveCategory by lazy { SaveCategoryUseCase(categoryRepository, clock.clock) }
    val setMonthlyBudget by lazy { SetMonthlyBudgetUseCase(budgetRepository, userSettingsRepository, clock.clock) }
    val observeGoals by lazy { ObserveGoalsUseCase(goalRepository, goalLedgerRepository, transactionRepository, userSettingsRepository) }
    val saveGoal by lazy { SaveGoalUseCase(goalRepository, goalLedgerRepository, goalImageStore, userSettingsRepository, clock.clock, progress = gamification) }
    val goalMoney by lazy { GoalMoneyUseCase(goalRepository, userSettingsRepository, clock.clock, progress = gamification) }
    val deleteGoal by lazy { DeleteGoalUseCase(goalRepository, goalImageStore) }
    val setWeeklyTarget by lazy { SetWeeklyTargetUseCase(weeklyTargetRepository, userSettingsRepository, clock.clock, progress = gamification) }
    val observeCalendar by lazy {
        ObserveCalendarUseCase(
            transactionRepository, categoryRepository, budgetRepository,
            goalLedgerRepository, weeklyTargetRepository, userSettingsRepository, clock.clock,
        )
    }
    val observeDashboard by lazy {
        ObserveDashboardUseCase(
            transactionRepository, categoryRepository, budgetRepository,
            goalLedgerRepository, goalRepository, userSettingsRepository, clock.clock,
        )
    }
    val checkAffordability by lazy { CheckAffordabilityUseCase(observeDashboard, weeklyTargetRepository, goalLedgerRepository, clock.clock) }
}

/** The app-wide container, for creating ViewModels in navigation entries. */
@Composable
fun appContainer(): AppContainer = (LocalContext.current.applicationContext as PockBloomApplication).container
