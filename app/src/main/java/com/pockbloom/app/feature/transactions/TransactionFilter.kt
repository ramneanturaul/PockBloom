package com.pockbloom.app.feature.transactions

import com.pockbloom.app.domain.model.Transaction
import com.pockbloom.app.domain.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth

enum class PeriodFilter { THIS_MONTH, LAST_MONTH, THIS_YEAR, ALL_TIME }

/** Transaction list filters (MASTER_PROMPT feature C: by category, type and date). */
data class TransactionFilter(
    val type: TransactionType? = null,
    val categoryId: Long? = null,
    val period: PeriodFilter = PeriodFilter.THIS_MONTH,
) {
    fun matches(t: Transaction, today: LocalDate): Boolean {
        if (type != null && t.type != type) return false
        if (categoryId != null && t.categoryId != categoryId) return false
        val month = YearMonth.from(t.occurredDate)
        val current = YearMonth.from(today)
        return when (period) {
            PeriodFilter.THIS_MONTH -> month == current
            PeriodFilter.LAST_MONTH -> month == current.minusMonths(1)
            PeriodFilter.THIS_YEAR -> t.occurredDate.year == today.year
            PeriodFilter.ALL_TIME -> true
        }
    }
}
