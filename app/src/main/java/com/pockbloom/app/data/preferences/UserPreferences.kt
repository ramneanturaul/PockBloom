package com.pockbloom.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pockbloom.app.domain.money.SupportedCurrency
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Simple settings stored in Preferences DataStore (DATA_MODEL "Preferences"). */
data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val nickname: String = "",
    val activeCurrency: SupportedCurrency = SupportedCurrency.DEFAULT,
    val lastExpenseCategoryId: Long? = null,
    val lastIncomeCategoryId: Long? = null,
    val demoModeEnabled: Boolean = false,
)

private val Context.userPreferencesStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

class UserPreferencesDataSource(private val dataStore: DataStore<Preferences>) {

    constructor(context: Context) : this(context.applicationContext.userPreferencesStore)

    val preferences: Flow<UserPreferences> = dataStore.data.map { prefs ->
        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            nickname = prefs[Keys.NICKNAME] ?: "",
            activeCurrency = prefs[Keys.ACTIVE_CURRENCY]?.let(SupportedCurrency::fromCode)
                ?: SupportedCurrency.DEFAULT,
            lastExpenseCategoryId = prefs[Keys.LAST_EXPENSE_CATEGORY],
            lastIncomeCategoryId = prefs[Keys.LAST_INCOME_CATEGORY],
            demoModeEnabled = prefs[Keys.DEMO_MODE] ?: false,
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) = dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }

    suspend fun setNickname(nickname: String) = dataStore.edit { it[Keys.NICKNAME] = nickname.trim() }

    suspend fun setActiveCurrency(currency: SupportedCurrency) = dataStore.edit { it[Keys.ACTIVE_CURRENCY] = currency.code }

    suspend fun setLastExpenseCategory(id: Long) = dataStore.edit { it[Keys.LAST_EXPENSE_CATEGORY] = id }

    suspend fun setLastIncomeCategory(id: Long) = dataStore.edit { it[Keys.LAST_INCOME_CATEGORY] = id }

    suspend fun setDemoModeEnabled(enabled: Boolean) = dataStore.edit { it[Keys.DEMO_MODE] = enabled }

    suspend fun clear() = dataStore.edit { it.clear() }

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val NICKNAME = stringPreferencesKey("nickname")
        val ACTIVE_CURRENCY = stringPreferencesKey("active_currency")
        val LAST_EXPENSE_CATEGORY = longPreferencesKey("last_expense_category_id")
        val LAST_INCOME_CATEGORY = longPreferencesKey("last_income_category_id")
        val DEMO_MODE = booleanPreferencesKey("demo_mode_enabled")
    }
}
