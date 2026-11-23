package com.pockbloom.app.domain.usecase

import com.pockbloom.app.domain.model.MonthlyBudget
import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.AmountParseResult
import com.pockbloom.app.domain.money.MoneyParser
import com.pockbloom.app.domain.repository.BudgetRepository
import com.pockbloom.app.domain.repository.UserSettingsRepository
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.YearMonth

sealed interface SetBudgetResult {
    data object Saved : SetBudgetResult
    data class Invalid(val error: AmountError) : SetBudgetResult
}

/** R6.2: setting the budget writes the value for the current month only; past months keep theirs. */
class SetMonthlyBudgetUseCase(
    private val budgets: BudgetRepository,
    private val settings: UserSettingsRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(amountText: String): SetBudgetResult =
        when (val parsed = MoneyParser.parse(amountText)) {
            is AmountParseResult.Invalid -> SetBudgetResult.Invalid(parsed.error)
            is AmountParseResult.Valid -> {
                budgets.setBudget(
                    MonthlyBudget(
                        yearMonth = YearMonth.now(clock),
                        amount = parsed.money,
                        currencyCode = settings.settings.first().activeCurrency.code,
                        updatedAt = clock.millis(),
                    ),
                )
                SetBudgetResult.Saved
            }
        }
}
