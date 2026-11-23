package com.pockbloom.app.domain.model

import com.pockbloom.app.domain.money.SupportedCurrency

/** The settings the money features need (subset of DataStore preferences). */
data class UserSettings(
    val activeCurrency: SupportedCurrency = SupportedCurrency.DEFAULT,
    val lastExpenseCategoryId: Long? = null,
    val lastIncomeCategoryId: Long? = null,
) {
    fun lastCategoryFor(type: TransactionType): Long? = when (type) {
        TransactionType.EXPENSE -> lastExpenseCategoryId
        TransactionType.INCOME -> lastIncomeCategoryId
    }
}
