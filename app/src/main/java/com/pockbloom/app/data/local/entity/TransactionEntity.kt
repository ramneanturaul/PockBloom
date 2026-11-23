package com.pockbloom.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.pockbloom.app.domain.model.TransactionType
import java.time.LocalDate

/** DATA_MODEL: `transactions`. Rules: FINANCIAL_RULES R1, R4. */
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index("occurredDate"),
        Index("categoryId"),
        Index("type", "occurredDate"),
    ],
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: TransactionType,
    val amountMinor: Long,
    val currencyCode: String,
    val categoryId: Long,
    val occurredAt: Long,
    val occurredDate: LocalDate,
    val description: String?,
    val createdAt: Long,
    val updatedAt: Long,
)
