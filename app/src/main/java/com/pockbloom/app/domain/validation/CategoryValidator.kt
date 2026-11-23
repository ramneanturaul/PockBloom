package com.pockbloom.app.domain.validation

import com.pockbloom.app.domain.model.Category
import com.pockbloom.app.domain.model.TransactionType

enum class CategoryNameError { EMPTY, TOO_LONG, DUPLICATE }

enum class CategoryEmojiError { EMPTY, INVALID }

data class CategoryValidation(
    val nameError: CategoryNameError?,
    val emojiError: CategoryEmojiError?,
) {
    val isValid: Boolean get() = nameError == null && emojiError == null
}

/** FINANCIAL_RULES R5.1. */
object CategoryValidator {

    const val MAX_NAME_LENGTH = 30

    /** One emoji can be several code points (skin tones, flags, ZWJ sequences such as 👩‍💻). */
    private const val MAX_EMOJI_CODE_POINTS = 8

    /**
     * @param existing all categories; archived ones don't block a name (R5.1).
     * @param editingId the category being edited, so it doesn't clash with itself.
     */
    fun validate(
        name: String,
        emoji: String,
        type: TransactionType,
        existing: List<Category>,
        editingId: Long? = null,
    ): CategoryValidation {
        val trimmedName = name.trim()
        val nameError = when {
            trimmedName.isEmpty() -> CategoryNameError.EMPTY
            trimmedName.length > MAX_NAME_LENGTH -> CategoryNameError.TOO_LONG
            existing.any {
                it.type == type && !it.isArchived && it.id != editingId &&
                    it.name.trim().equals(trimmedName, ignoreCase = true)
            } -> CategoryNameError.DUPLICATE
            else -> null
        }
        return CategoryValidation(nameError = nameError, emojiError = emojiError(emoji.trim()))
    }

    private fun emojiError(emoji: String): CategoryEmojiError? {
        if (emoji.isEmpty()) return CategoryEmojiError.EMPTY
        val codePoints = emoji.codePoints().toArray()
        val looksLikeText = codePoints.any { Character.isLetterOrDigit(it) || Character.isWhitespace(it) }
        return if (looksLikeText || codePoints.size > MAX_EMOJI_CODE_POINTS) CategoryEmojiError.INVALID else null
    }
}

/** R5.6, R5.7: what removing a category should do. */
enum class CategoryRemovalDecision { DELETE, ARCHIVE, REFUSE_PROTECTED }

object CategoryRemovalPolicy {
    fun decide(category: Category, transactionCount: Int): CategoryRemovalDecision = when {
        category.isProtected -> CategoryRemovalDecision.REFUSE_PROTECTED
        transactionCount > 0 -> CategoryRemovalDecision.ARCHIVE
        else -> CategoryRemovalDecision.DELETE
    }
}
