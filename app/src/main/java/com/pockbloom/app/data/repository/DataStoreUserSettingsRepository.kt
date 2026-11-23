package com.pockbloom.app.data.repository

import com.pockbloom.app.data.preferences.UserPreferencesDataSource
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.model.UserSettings
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.repository.UserSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class DataStoreUserSettingsRepository(private val source: UserPreferencesDataSource) : UserSettingsRepository {

    override val settings: Flow<UserSettings> = source.preferences
        .map {
            UserSettings(
                activeCurrency = it.activeCurrency,
                lastExpenseCategoryId = it.lastExpenseCategoryId,
                lastIncomeCategoryId = it.lastIncomeCategoryId,
                nickname = it.nickname,
                onboardingCompleted = it.onboardingCompleted,
                demoModeEnabled = it.demoModeEnabled,
            )
        }
        .distinctUntilChanged()

    override suspend fun setLastCategory(type: TransactionType, categoryId: Long) {
        when (type) {
            TransactionType.EXPENSE -> source.setLastExpenseCategory(categoryId)
            TransactionType.INCOME -> source.setLastIncomeCategory(categoryId)
        }
    }

    override suspend fun setNickname(nickname: String) {
        source.setNickname(nickname)
    }

    override suspend fun setActiveCurrency(currency: SupportedCurrency) {
        source.setActiveCurrency(currency)
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        source.setOnboardingCompleted(completed)
    }
}
