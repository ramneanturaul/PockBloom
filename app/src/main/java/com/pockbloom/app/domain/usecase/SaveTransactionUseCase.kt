package com.pockbloom.app.domain.usecase

import com.pockbloom.app.domain.model.Transaction
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.repository.CategoryRepository
import com.pockbloom.app.domain.repository.TransactionRepository
import com.pockbloom.app.domain.repository.UserSettingsRepository
import com.pockbloom.app.domain.validation.TransactionInput
import com.pockbloom.app.domain.validation.TransactionValidation
import com.pockbloom.app.domain.validation.TransactionValidator
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.UUID

sealed interface SaveTransactionResult {
    data class Saved(val id: String) : SaveTransactionResult
    data class Invalid(val validation: TransactionValidation) : SaveTransactionResult

    /** The transaction being edited was deleted meanwhile. */
    data object NotFound : SaveTransactionResult
}

/**
 * Adds a new transaction or edits an existing one (FINANCIAL_RULES R4).
 *
 * - The category must exist and match the type. A new entry can't use an archived category;
 *   an edit may keep the archived category it already had (R5.6).
 * - Currency is the active currency at creation; editing keeps the original currency (R4.1, R11.2).
 * - The time of day is "now" for new entries and kept on edits; the user picks the date (R4.4).
 */
class SaveTransactionUseCase(
    private val transactions: TransactionRepository,
    private val categories: CategoryRepository,
    private val settings: UserSettingsRepository,
    private val clock: Clock,
    private val newId: () -> String = { UUID.randomUUID().toString() },
    /** R10.1: called after a successful save; never fails the save. */
    private val progress: ProgressRecorder = ProgressRecorder.None,
) {
    suspend operator fun invoke(
        type: TransactionType,
        input: TransactionInput,
        editingId: String? = null,
    ): SaveTransactionResult {
        val today = LocalDate.now(clock)
        val existing = editingId?.let { transactions.getById(it) ?: return SaveTransactionResult.NotFound }

        val category = input.categoryId?.let { categories.getById(it) }
        val categoryUsable = category != null && category.type == type &&
            (category.isPickable || category.id == existing?.categoryId)
        val validation = TransactionValidator.validate(input, today)
            .let { if (!categoryUsable) it.copy(categoryMissing = true) else it }
        if (!validation.isValid) return SaveTransactionResult.Invalid(validation)

        val now = clock.millis()
        val description = input.description.trim().ifEmpty { null }
        val amount = checkNotNull(validation.amount)
        val categoryId = checkNotNull(category).id

        val id = if (existing == null) {
            val transaction = Transaction(
                id = newId(),
                type = type,
                amount = amount,
                currencyCode = settings.settings.first().activeCurrency.code,
                categoryId = categoryId,
                occurredAt = instantOn(input.date, LocalTime.now(clock)),
                occurredDate = input.date,
                description = description,
                createdAt = now,
                updatedAt = now,
            )
            transactions.insert(transaction)
            transaction.id
        } else {
            val keptTime = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(existing.occurredAt), clock.zone).toLocalTime()
            transactions.update(
                existing.copy(
                    type = type,
                    amount = amount,
                    categoryId = categoryId,
                    occurredAt = if (input.date == existing.occurredDate) existing.occurredAt else instantOn(input.date, keptTime),
                    occurredDate = input.date,
                    description = description,
                    updatedAt = now,
                ),
            )
            existing.id
        }
        settings.setLastCategory(type, categoryId)
        progress.transactionSaved(isNew = existing == null)
        return SaveTransactionResult.Saved(id)
    }

    private fun instantOn(date: LocalDate, time: LocalTime): Long =
        ZonedDateTime.of(date, time, clock.zone).toInstant().toEpochMilli()
}
