package com.pockbloom.app.domain.validation

import com.pockbloom.app.domain.model.SystemCategories
import com.pockbloom.app.domain.model.TransactionType.EXPENSE
import com.pockbloom.app.domain.model.TransactionType.INCOME
import com.pockbloom.app.testing.category
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** FINANCIAL_RULES R5.1 (validation), R5.6–R5.7 (removal). */
class CategoryValidatorTest {

    private val existing = listOf(
        category(1, EXPENSE, "Food"),
        category(2, INCOME, "Gifts"),
        category(3, EXPENSE, "Games", archived = true),
    )

    private fun validate(name: String, emoji: String = "🎮", type: com.pockbloom.app.domain.model.TransactionType = EXPENSE, editingId: Long? = null) =
        CategoryValidator.validate(name, emoji, type, existing, editingId)

    @Test fun `valid new category`() = assertTrue(validate("Snacks").isValid)

    @Test fun `R5_1 duplicate name in the same type is rejected, ignoring case and spaces`() {
        assertEquals(CategoryNameError.DUPLICATE, validate("food").nameError)
        assertEquals(CategoryNameError.DUPLICATE, validate("  FOOD ").nameError)
    }

    @Test fun `R5_1 the same name in the other type is allowed`() = assertNull(validate("Gifts", type = EXPENSE).nameError)

    @Test fun `R5_1 an archived category doesn't block its name`() = assertNull(validate("Games").nameError)

    @Test fun `R5_1 editing a category doesn't clash with itself`() = assertNull(validate("Food", editingId = 1).nameError)

    @Test fun `R5_1 name must be 1 to 30 characters`() {
        assertEquals(CategoryNameError.EMPTY, validate("   ").nameError)
        assertNull(validate("a".repeat(30)).nameError)
        assertEquals(CategoryNameError.TOO_LONG, validate("a".repeat(31)).nameError)
    }

    @Test fun `R5_1 emoji is required and must be a single emoji`() {
        assertEquals(CategoryEmojiError.EMPTY, validate("Snacks", emoji = " ").emojiError)
        assertEquals(CategoryEmojiError.INVALID, validate("Snacks", emoji = "ab").emojiError)
        assertEquals(CategoryEmojiError.INVALID, validate("Snacks", emoji = "🍔 🍟").emojiError)
        assertNull(validate("Snacks", emoji = "👩‍💻").emojiError)   // ZWJ sequence
        assertNull(validate("Snacks", emoji = "🇷🇴").emojiError)   // flag
        assertNull(validate("Snacks", emoji = "🛍️").emojiError)   // with variation selector
    }

    @Test fun `R5_6 an unused category is deleted`() =
        assertEquals(CategoryRemovalDecision.DELETE, CategoryRemovalPolicy.decide(category(5), transactionCount = 0))

    @Test fun `R5_6 a used category is archived`() =
        assertEquals(CategoryRemovalDecision.ARCHIVE, CategoryRemovalPolicy.decide(category(5), transactionCount = 3))

    @Test fun `R5_7 protected categories are never removed, used or not`() {
        SystemCategories.PROTECTED_KEYS.forEach { key ->
            assertEquals(CategoryRemovalDecision.REFUSE_PROTECTED, CategoryRemovalPolicy.decide(category(7, systemKey = key), 0))
            assertEquals(CategoryRemovalDecision.REFUSE_PROTECTED, CategoryRemovalPolicy.decide(category(7, systemKey = key), 4))
        }
    }

    @Test fun `R5_4 starting balance is hidden from the picker, archived categories too`() {
        assertTrue(!category(8, INCOME, systemKey = SystemCategories.STARTING_BALANCE).isPickable)
        assertTrue(!category(9, archived = true).isPickable)
        assertTrue(category(10).isPickable)
    }
}
