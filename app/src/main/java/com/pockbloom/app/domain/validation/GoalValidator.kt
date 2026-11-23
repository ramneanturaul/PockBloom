package com.pockbloom.app.domain.validation

import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.AmountParseResult
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.MoneyParser
import java.time.LocalDate

enum class GoalTitleError { EMPTY, TOO_LONG }

enum class GoalDateError { IN_PAST }

data class GoalInput(
    val title: String,
    val targetText: String,
    val targetDate: LocalDate?,
)

data class GoalValidation(
    val titleError: GoalTitleError?,
    val targetError: AmountError?,
    val dateError: GoalDateError?,
    val target: Money?,
) {
    val isValid: Boolean get() = titleError == null && targetError == null && dateError == null
}

/** FINANCIAL_RULES R7.1. */
object GoalValidator {

    const val MAX_TITLE_LENGTH = 40

    /**
     * @param previousDate the goal's stored target date when editing. It may already be in the past
     *   and is kept as it is; only a newly chosen date has to be today or later (R7.1).
     */
    fun validate(input: GoalInput, today: LocalDate, previousDate: LocalDate? = null): GoalValidation {
        val title = input.title.trim()
        val titleError = when {
            title.isEmpty() -> GoalTitleError.EMPTY
            title.length > MAX_TITLE_LENGTH -> GoalTitleError.TOO_LONG
            else -> null
        }
        val parsed = MoneyParser.parse(input.targetText)
        val date = input.targetDate
        val dateError = if (date != null && date != previousDate && date.isBefore(today)) GoalDateError.IN_PAST else null
        return GoalValidation(
            titleError = titleError,
            targetError = (parsed as? AmountParseResult.Invalid)?.error,
            dateError = dateError,
            target = (parsed as? AmountParseResult.Valid)?.money,
        )
    }
}
