package com.pockbloom.app.domain.model

import com.pockbloom.app.domain.money.Money
import java.time.LocalDate

/**
 * A savings goal on the Vision Board (FINANCIAL_RULES R7.1).
 * The saved amount and the completed status are derived from the ledger, never stored (R7.2, R7.8).
 */
data class Goal(
    val id: String,
    val title: String,
    val target: Money,
    val currencyCode: String,
    /** Relative path inside app files, e.g. `goal_images/<uuid>.jpg`, or null. */
    val imagePath: String?,
    val targetDate: LocalDate?,
    /** Set once, the first time the goal reached its target (R7.8). */
    val firstCompletedAt: Long?,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long,
)
