package com.pockbloom.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.pockbloom.app.domain.model.TransactionType

/** DATA_MODEL: `categories`. Rules: FINANCIAL_RULES R5. */
@Entity(
    tableName = "categories",
    indices = [Index(value = ["systemKey"], unique = true)],
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: TransactionType,
    val name: String,
    val emoji: String,
    /** Stable key for seeded categories; protected keys can't be deleted (R5.7). */
    val systemKey: String? = null,
    @ColumnInfo(defaultValue = "0") val isArchived: Boolean = false,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long,
)
