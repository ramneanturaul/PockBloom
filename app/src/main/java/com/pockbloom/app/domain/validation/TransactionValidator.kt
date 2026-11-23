package com.pockbloom.app.domain.validation

import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.AmountParseResult
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.MoneyParser
import java.time.LocalDate

/** What the user typed in the add/edit transaction form. */
data class TransactionInput(
    val amountText: String,
    val categoryId: Long?,
    val date: LocalDate,
    val description: String,
)

enum class DateError { IN_FUTURE, TOO_EARLY }

/** Result of validating a [TransactionInput]. Each field has its own error, shown inline. */
data class TransactionValidation(
    val amount: Money?,
    val amountError: AmountError?,
    val categoryMissing: Boolean,
    val dateError: DateError?,
    val descriptionTooLong: Boolean,
) {
    val isValid: Boolean
        get() = amount != null && amountError == null && !categoryMissing && dateError == null && !descriptionTooLong
}

/** FINANCIAL_RULES R1.4–R1.6, R4.1–R4.3. */
object TransactionValidator {

    /** R4.2: the earliest date a transaction may have. */
    val EARLIEST_DATE: LocalDate = LocalDate.of(2000, 1, 1)

    /** R4.1 */
    const val MAX_DESCRIPTION_LENGTH = 120

    fun validate(input: TransactionInput, today: LocalDate): TransactionValidation {
        val parsed = MoneyParser.parse(input.amountText)
        return TransactionValidation(
            amount = (parsed as? AmountParseResult.Valid)?.money,
            amountError = (parsed as? AmountParseResult.Invalid)?.error,
            categoryMissing = input.categoryId == null,
            dateError = when {
                input.date.isAfter(today) -> DateError.IN_FUTURE
                input.date.isBefore(EARLIEST_DATE) -> DateError.TOO_EARLY
                else -> null
            },
            descriptionTooLong = input.description.trim().length > MAX_DESCRIPTION_LENGTH,
        )
    }
}
