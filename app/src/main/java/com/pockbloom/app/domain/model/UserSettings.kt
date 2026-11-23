package com.pockbloom.app.domain.model

import com.pockbloom.app.domain.money.SupportedCurrency

/** User settings from DataStore preferences (DATA_MODEL "Preferences"). */
data class UserSettings(
    val activeCurrency: SupportedCurrency = SupportedCurrency.DEFAULT,
    val lastExpenseCategoryId: Long? = null,
    val lastIncomeCategoryId: Long? = null,
    /** Optional, never a legal name. Empty when not set. */
    val nickname: String = "",
    val onboardingCompleted: Boolean = false,
    /** R13.3: the app is showing the separate demo database. */
    val demoModeEnabled: Boolean = false,
) {
    fun lastCategoryFor(type: TransactionType): Long? = when (type) {
        TransactionType.EXPENSE -> lastExpenseCategoryId
        TransactionType.INCOME -> lastIncomeCategoryId
    }
}
