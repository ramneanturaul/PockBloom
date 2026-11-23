package com.pockbloom.app.domain.usecase

import com.pockbloom.app.domain.model.Category
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.repository.CategoryRepository
import com.pockbloom.app.domain.validation.CategoryValidation
import com.pockbloom.app.domain.validation.CategoryValidator
import java.time.Clock

sealed interface SaveCategoryResult {
    data class Saved(val id: Long) : SaveCategoryResult
    data class Invalid(val validation: CategoryValidation) : SaveCategoryResult
    data object NotFound : SaveCategoryResult
}

/** Creates or renames a category (FINANCIAL_RULES R5.1, R5.5). The type of an existing category never changes. */
class SaveCategoryUseCase(
    private val categories: CategoryRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(
        type: TransactionType,
        name: String,
        emoji: String,
        editingId: Long? = null,
    ): SaveCategoryResult {
        val all = categories.getAll()
        val existing = editingId?.let { id -> all.firstOrNull { it.id == id } ?: return SaveCategoryResult.NotFound }
        val effectiveType = existing?.type ?: type
        val validation = CategoryValidator.validate(name, emoji, effectiveType, all, editingId)
        if (!validation.isValid) return SaveCategoryResult.Invalid(validation)

        val now = clock.millis()
        return if (existing == null) {
            val id = categories.insert(
                Category(
                    id = 0,
                    type = type,
                    name = name.trim(),
                    emoji = emoji.trim(),
                    systemKey = null,
                    isArchived = false,
                    sortOrder = (all.filter { it.type == type }.maxOfOrNull { it.sortOrder } ?: 0) + 1,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            SaveCategoryResult.Saved(id)
        } else {
            categories.update(existing.copy(name = name.trim(), emoji = emoji.trim(), updatedAt = now))
            SaveCategoryResult.Saved(existing.id)
        }
    }
}
