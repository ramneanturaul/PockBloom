package com.pockbloom.app.domain.model

import com.pockbloom.app.domain.money.Money
import java.time.YearMonth

/** A planned spending limit for one month (FINANCIAL_RULES R2, R6.2). Not money. */
data class MonthlyBudget(
    val yearMonth: YearMonth,
    val amount: Money,
    val currencyCode: String,
    val updatedAt: Long,
)
