package com.pockbloom.app.domain.model

import com.pockbloom.app.domain.money.Money
import java.time.LocalDate

/**
 * An income or expense the user logged (FINANCIAL_RULES R4).
 * [amount] is always positive; the direction comes from [type] (R1.4).
 */
data class Transaction(
    val id: String,
    val type: TransactionType,
    val amount: Money,
    val currencyCode: String,
    val categoryId: Long,
    /** Exact instant, UTC epoch millis (R3.2). */
    val occurredAt: Long,
    /** Local calendar date used for all grouping (R3.2). */
    val occurredDate: LocalDate,
    val description: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

/** A transaction together with its category, for lists and details. */
data class TransactionWithCategory(
    val transaction: Transaction,
    val category: Category?,
)
