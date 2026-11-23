package com.pockbloom.app.domain.model

import com.pockbloom.app.domain.money.Money
import java.time.LocalDate

/**
 * Planned savings for one week (FINANCIAL_RULES R2, R8.1). A plan, not money.
 * [weekStart] is always a Monday (R3.4). An [amount] of 0 means "no target".
 */
data class WeeklySavingsTarget(
    val weekStart: LocalDate,
    val amount: Money,
    val currencyCode: String,
    val updatedAt: Long,
)
