package com.pockbloom.app.data.local

import com.pockbloom.app.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** FINANCIAL_RULES R5.2–R5.4, R5.7. */
class DefaultCategoriesTest {

    private val seeds = DefaultCategories.entities(nowMillis = 0)

    @Test fun `six expense categories in the documented order`() =
        assertEquals(
            listOf("Music & subscriptions", "Beauty", "Food", "Outings", "Shopping", "Other"),
            seeds.filter { it.type == TransactionType.EXPENSE }.map { it.name },
        )

    @Test fun `income categories include the hidden starting balance`() =
        assertEquals(
            listOf("Allowance", "Pocket money", "Gifts", "Part-time job", "Other", "Starting balance"),
            seeds.filter { it.type == TransactionType.INCOME }.map { it.name },
        )

    @Test fun `every seed has a unique system key and an emoji`() {
        assertEquals(seeds.size, seeds.mapNotNull { it.systemKey }.toSet().size)
        assertTrue(seeds.all { it.emoji.isNotBlank() })
    }

    @Test fun `protected keys exist among seeds`() =
        assertTrue(seeds.mapNotNull { it.systemKey }.containsAll(DefaultCategories.PROTECTED_KEYS))
}
