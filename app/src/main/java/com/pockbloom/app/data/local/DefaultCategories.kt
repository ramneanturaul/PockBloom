package com.pockbloom.app.data.local

import com.pockbloom.app.data.local.dao.CategoryDao
import com.pockbloom.app.data.local.entity.CategoryEntity
import com.pockbloom.app.domain.model.SystemCategories
import com.pockbloom.app.domain.model.TransactionType

/**
 * Seeds the default categories from FINANCIAL_RULES R5.2–R5.4.
 *
 * Seeding runs only when the table is empty, so a default category the user deleted
 * is not added back on the next launch. Unique `systemKey` values make a repeated run harmless.
 */
object DefaultCategories {

    const val KEY_OTHER_EXPENSE = SystemCategories.OTHER_EXPENSE
    const val KEY_OTHER_INCOME = SystemCategories.OTHER_INCOME
    const val KEY_STARTING_BALANCE = SystemCategories.STARTING_BALANCE

    /** Categories that can never be deleted or archived (R5.7). */
    val PROTECTED_KEYS = SystemCategories.PROTECTED_KEYS

    private data class Seed(val key: String, val type: TransactionType, val name: String, val emoji: String)

    private val seeds = listOf(
        Seed("music_subscriptions", TransactionType.EXPENSE, "Music & subscriptions", "🎵"),
        Seed("beauty", TransactionType.EXPENSE, "Beauty", "💅"),
        Seed("food", TransactionType.EXPENSE, "Food", "🍔"),
        Seed("outings", TransactionType.EXPENSE, "Outings", "🥂"),
        Seed("shopping", TransactionType.EXPENSE, "Shopping", "🛍️"),
        Seed(KEY_OTHER_EXPENSE, TransactionType.EXPENSE, "Other", "📦"),
        Seed("allowance", TransactionType.INCOME, "Allowance", "💵"),
        Seed("pocket_money", TransactionType.INCOME, "Pocket money", "🪙"),
        Seed("gifts", TransactionType.INCOME, "Gifts", "🎁"),
        Seed("part_time_job", TransactionType.INCOME, "Part-time job", "💼"),
        Seed(KEY_OTHER_INCOME, TransactionType.INCOME, "Other", "✨"),
        // System category for the optional onboarding balance (R5.4, R6.4); hidden from the picker.
        Seed(KEY_STARTING_BALANCE, TransactionType.INCOME, "Starting balance", "🌱"),
    )

    fun entities(nowMillis: Long): List<CategoryEntity> = seeds.mapIndexed { index, seed ->
        CategoryEntity(
            type = seed.type,
            name = seed.name,
            emoji = seed.emoji,
            systemKey = seed.key,
            sortOrder = index,
            createdAt = nowMillis,
            updatedAt = nowMillis,
        )
    }

    /** @return true if categories were inserted. */
    suspend fun seedIfEmpty(dao: CategoryDao, nowMillis: Long): Boolean {
        if (dao.count() > 0) return false
        dao.insertAll(entities(nowMillis))
        return true
    }
}
