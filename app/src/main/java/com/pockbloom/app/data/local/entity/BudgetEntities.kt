package com.pockbloom.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.YearMonth

/** DATA_MODEL: `monthly_budgets`. Carry-forward lookup, FINANCIAL_RULES R6.2. */
@Entity(tableName = "monthly_budgets")
data class MonthlyBudgetEntity(
    @PrimaryKey val yearMonth: YearMonth,
    val amountMinor: Long,
    val currencyCode: String,
    val updatedAt: Long,
)

/** DATA_MODEL: `weekly_savings_targets`. `weekStart` is a Monday, FINANCIAL_RULES R8. */
@Entity(tableName = "weekly_savings_targets")
data class WeeklySavingsTargetEntity(
    @PrimaryKey val weekStart: LocalDate,
    val amountMinor: Long,
    val currencyCode: String,
    val updatedAt: Long,
)
