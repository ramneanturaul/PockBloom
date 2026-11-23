package com.pockbloom.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.pockbloom.app.domain.model.AllocationKind
import java.time.LocalDate

/**
 * DATA_MODEL: `goals`. The saved amount and status are derived from allocations,
 * never stored (FINANCIAL_RULES R7.2, R7.8).
 */
@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val targetMinor: Long,
    val currencyCode: String,
    /** Relative path inside app files, e.g. `goal_images/<uuid>.jpg`. */
    val imagePath: String?,
    val targetDate: LocalDate?,
    val firstCompletedAt: Long?,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long,
)

/** DATA_MODEL: `goal_allocations`. Append-only ledger (FINANCIAL_RULES R7.3–R7.6). */
@Entity(
    tableName = "goal_allocations",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("goalId"),
        Index("occurredDate"),
        Index(value = ["reversesAllocationId"], unique = true),
    ],
)
data class GoalAllocationEntity(
    @PrimaryKey val id: String,
    val goalId: String,
    val kind: AllocationKind,
    val amountMinor: Long,
    val currencyCode: String,
    val occurredAt: Long,
    val occurredDate: LocalDate,
    val reversesAllocationId: String?,
    val note: String?,
    val createdAt: Long,
)
