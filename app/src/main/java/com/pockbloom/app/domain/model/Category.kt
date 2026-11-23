package com.pockbloom.app.domain.model

/** A transaction category (FINANCIAL_RULES R5). */
data class Category(
    val id: Long,
    val type: TransactionType,
    val name: String,
    val emoji: String,
    val systemKey: String?,
    val isArchived: Boolean,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long,
) {
    /** R5.7: the two "Other" categories and "Starting balance" can never be deleted or archived. */
    val isProtected: Boolean get() = systemKey in SystemCategories.PROTECTED_KEYS

    /** R5.4, R5.6: archived categories and the system "Starting balance" are hidden from the picker. */
    val isPickable: Boolean get() = !isArchived && systemKey != SystemCategories.STARTING_BALANCE
}

/** Stable keys of the seeded categories that the rules refer to. */
object SystemCategories {
    const val OTHER_EXPENSE = "other_expense"
    const val OTHER_INCOME = "other_income"
    const val STARTING_BALANCE = "starting_balance"

    val PROTECTED_KEYS = setOf(OTHER_EXPENSE, OTHER_INCOME, STARTING_BALANCE)
}
