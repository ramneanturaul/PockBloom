package com.pockbloom.app.domain.usecase

import com.pockbloom.app.domain.model.SystemCategories
import com.pockbloom.app.domain.model.Transaction
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.AmountParseResult
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.MoneyParser
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.repository.CategoryRepository
import com.pockbloom.app.domain.repository.RecordsRepository
import com.pockbloom.app.domain.repository.TransactionRepository
import com.pockbloom.app.domain.repository.UserSettingsRepository
import com.pockbloom.app.domain.validation.GoalInput
import com.pockbloom.app.domain.validation.GoalValidation
import com.pockbloom.app.domain.validation.GoalValidator
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate
import java.util.UUID

/** Nickname rules: optional, short, never required to be a legal name (product plan, privacy). */
object NicknameRules {
    const val MAX_LENGTH = 20
    fun normalize(text: String): String = text.trim()
    fun isValid(text: String): Boolean = normalize(text).length <= MAX_LENGTH
}

sealed interface CurrencyChange {
    /** The currency was already active. */
    data object Unchanged : CurrencyChange

    /** R11.4: no records existed, so it was changed right away. */
    data object Changed : CurrencyChange

    /** R11.5: records exist; the user must confirm that they stay in [from] and won't be converted. */
    data class NeedsConfirmation(val from: SupportedCurrency, val to: SupportedCurrency) : CurrencyChange
}

/** FINANCIAL_RULES R11.3–R11.5. Never changes or converts a stored amount. */
class ChangeCurrencyUseCase(
    private val records: RecordsRepository,
    private val settings: UserSettingsRepository,
) {
    suspend fun request(to: SupportedCurrency): CurrencyChange {
        val from = settings.settings.first().activeCurrency
        return when {
            from == to -> CurrencyChange.Unchanged
            !records.hasFinancialRecords() -> {
                settings.setActiveCurrency(to)
                CurrencyChange.Changed
            }
            else -> CurrencyChange.NeedsConfirmation(from, to)
        }
    }

    /** After the R11.5 confirmation. */
    suspend fun confirm(to: SupportedCurrency) = settings.setActiveCurrency(to)
}

/** What the user typed during onboarding. Every field except the currency is optional. */
data class OnboardingInput(
    val nickname: String = "",
    val currency: SupportedCurrency = SupportedCurrency.DEFAULT,
    val budgetText: String = "",
    val startingBalanceText: String = "",
    val goalTitle: String = "",
    val goalTargetText: String = "",
)

data class OnboardingValidation(
    val nicknameTooLong: Boolean = false,
    val budgetError: AmountError? = null,
    val startingBalanceError: AmountError? = null,
    /** Only set when a goal was started (title or amount typed). */
    val goal: GoalValidation? = null,
) {
    val isValid: Boolean
        get() = !nicknameTooLong && budgetError == null && startingBalanceError == null && (goal == null || goal.isValid)
}

sealed interface OnboardingResult {
    data object Completed : OnboardingResult
    data class Invalid(val validation: OnboardingValidation) : OnboardingResult
}

/**
 * Finishes onboarding (MASTER_PROMPT feature A). Validates everything first, then writes, in this order:
 * currency, nickname, budget for this month (R6.2), the optional starting balance as one income in the
 * "Starting balance" category dated today (R6.4), the optional first goal (R7.1), and only then marks
 * onboarding as completed, so it is shown again if anything before that failed.
 */
class CompleteOnboardingUseCase(
    private val settings: UserSettingsRepository,
    private val setBudget: SetMonthlyBudgetUseCase,
    private val transactions: TransactionRepository,
    private val categories: CategoryRepository,
    private val saveGoal: SaveGoalUseCase,
    private val clock: Clock,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    fun validate(input: OnboardingInput): OnboardingValidation {
        val today = LocalDate.now(clock)
        val goalStarted = input.goalTitle.isNotBlank() || input.goalTargetText.isNotBlank()
        return OnboardingValidation(
            nicknameTooLong = !NicknameRules.isValid(input.nickname),
            budgetError = optionalAmountError(input.budgetText),
            startingBalanceError = optionalAmountError(input.startingBalanceText),
            goal = if (goalStarted) GoalValidator.validate(GoalInput(input.goalTitle, input.goalTargetText, null), today, previousDate = null) else null,
        )
    }

    suspend operator fun invoke(input: OnboardingInput): OnboardingResult {
        val validation = validate(input)
        if (!validation.isValid) return OnboardingResult.Invalid(validation)

        settings.setActiveCurrency(input.currency)
        settings.setNickname(NicknameRules.normalize(input.nickname))
        if (input.budgetText.isNotBlank()) setBudget(input.budgetText)
        parse(input.startingBalanceText)?.let { recordStartingBalance(it, input.currency) }
        if (validation.goal != null) saveGoal(null, GoalInput(input.goalTitle, input.goalTargetText, null), imagePath = null)
        settings.setOnboardingCompleted(true)
        return OnboardingResult.Completed
    }

    /** R6.4: counts toward the tracked balance but not toward "income this month". Not a streak action. */
    private suspend fun recordStartingBalance(amount: Money, currency: SupportedCurrency) {
        val category = categories.getAll().first { it.systemKey == SystemCategories.STARTING_BALANCE }
        val now = clock.millis()
        transactions.insert(
            Transaction(
                id = newId(),
                type = TransactionType.INCOME,
                amount = amount,
                currencyCode = currency.code,
                categoryId = category.id,
                occurredAt = now,
                occurredDate = LocalDate.now(clock),
                description = null,
                createdAt = now,
                updatedAt = now,
            ),
        )
    }

    private fun optionalAmountError(text: String): AmountError? =
        if (text.isBlank()) null else (MoneyParser.parse(text) as? AmountParseResult.Invalid)?.error

    private fun parse(text: String): Money? =
        if (text.isBlank()) null else (MoneyParser.parse(text) as? AmountParseResult.Valid)?.money
}
