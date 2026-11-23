package com.pockbloom.app.domain.usecase

import com.pockbloom.app.domain.calculation.AffordabilityCalculator
import com.pockbloom.app.domain.calculation.AffordabilityResult
import com.pockbloom.app.domain.calculation.WeeklySavingsCalculator
import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.AmountParseResult
import com.pockbloom.app.domain.money.MoneyParser
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.repository.GoalLedgerRepository
import com.pockbloom.app.domain.repository.WeeklyTargetRepository
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate

sealed interface AffordabilityCheck {
    data class Checked(val currency: SupportedCurrency, val result: AffordabilityResult) : AffordabilityCheck
    data class InvalidPrice(val error: AmountError) : AffordabilityCheck
}

/**
 * "Can I afford it?" (FINANCIAL_RULES R12). Only **reads**: it never records a transaction, an
 * allocation or an activity day (R12.2). Recording the expense is a separate, explicit user action.
 */
class CheckAffordabilityUseCase(
    private val observeDashboard: ObserveDashboardUseCase,
    private val weeklyTargets: WeeklyTargetRepository,
    private val ledger: GoalLedgerRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(priceText: String): AffordabilityCheck {
        val price = when (val parsed = MoneyParser.parse(priceText)) {
            is AmountParseResult.Invalid -> return AffordabilityCheck.InvalidPrice(parsed.error)
            is AmountParseResult.Valid -> parsed.money
        }
        val dashboard = observeDashboard().first()
        val week = WeeklySavingsCalculator.summarize(
            date = LocalDate.now(clock),
            targets = weeklyTargets.observeAll().first(),
            allocations = ledger.observeAllocations().first(),
            activeCurrency = dashboard.currency.code,
        )
        return AffordabilityCheck.Checked(dashboard.currency, AffordabilityCalculator.evaluate(price, dashboard.summary, week))
    }
}
