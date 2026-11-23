package com.pockbloom.app.data.repository

import com.pockbloom.app.data.local.entity.CategoryEntity
import com.pockbloom.app.data.local.entity.GoalAllocationEntity
import com.pockbloom.app.data.local.entity.GoalEntity
import com.pockbloom.app.data.local.entity.MonthlyBudgetEntity
import com.pockbloom.app.data.local.entity.TransactionEntity
import com.pockbloom.app.data.local.entity.WeeklySavingsTargetEntity
import com.pockbloom.app.domain.model.Category
import com.pockbloom.app.domain.model.Goal
import com.pockbloom.app.domain.model.GoalAllocation
import com.pockbloom.app.domain.model.MonthlyBudget
import com.pockbloom.app.domain.model.Transaction
import com.pockbloom.app.domain.model.WeeklySavingsTarget
import com.pockbloom.app.domain.money.Money

/** Entity ↔ domain mapping. Keeps Room details out of the domain and UI (ARCHITECTURE §3). */
internal fun TransactionEntity.toDomain() = Transaction(
    id = id,
    type = type,
    amount = Money(amountMinor),
    currencyCode = currencyCode,
    categoryId = categoryId,
    occurredAt = occurredAt,
    occurredDate = occurredDate,
    description = description,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun Transaction.toEntity() = TransactionEntity(
    id = id,
    type = type,
    amountMinor = amount.minor,
    currencyCode = currencyCode,
    categoryId = categoryId,
    occurredAt = occurredAt,
    occurredDate = occurredDate,
    description = description,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun CategoryEntity.toDomain() = Category(
    id = id,
    type = type,
    name = name,
    emoji = emoji,
    systemKey = systemKey,
    isArchived = isArchived,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun Category.toEntity() = CategoryEntity(
    id = id,
    type = type,
    name = name,
    emoji = emoji,
    systemKey = systemKey,
    isArchived = isArchived,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun MonthlyBudgetEntity.toDomain() = MonthlyBudget(yearMonth, Money(amountMinor), currencyCode, updatedAt)

internal fun MonthlyBudget.toEntity() = MonthlyBudgetEntity(yearMonth, amount.minor, currencyCode, updatedAt)

internal fun WeeklySavingsTargetEntity.toDomain() = WeeklySavingsTarget(weekStart, Money(amountMinor), currencyCode, updatedAt)

internal fun WeeklySavingsTarget.toEntity() = WeeklySavingsTargetEntity(weekStart, amount.minor, currencyCode, updatedAt)

internal fun GoalAllocationEntity.toDomain() = GoalAllocation(
    id = id,
    goalId = goalId,
    kind = kind,
    amount = Money(amountMinor),
    currencyCode = currencyCode,
    occurredAt = occurredAt,
    occurredDate = occurredDate,
    reversesAllocationId = reversesAllocationId,
    note = note,
    createdAt = createdAt,
)

internal fun GoalAllocation.toEntity() = GoalAllocationEntity(
    id = id,
    goalId = goalId,
    kind = kind,
    amountMinor = amount.minor,
    currencyCode = currencyCode,
    occurredAt = occurredAt,
    occurredDate = occurredDate,
    reversesAllocationId = reversesAllocationId,
    note = note,
    createdAt = createdAt,
)

internal fun GoalEntity.toDomain() = Goal(
    id = id,
    title = title,
    target = Money(targetMinor),
    currencyCode = currencyCode,
    imagePath = imagePath,
    targetDate = targetDate,
    firstCompletedAt = firstCompletedAt,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun Goal.toEntity() = GoalEntity(
    id = id,
    title = title,
    targetMinor = target.minor,
    currencyCode = currencyCode,
    imagePath = imagePath,
    targetDate = targetDate,
    firstCompletedAt = firstCompletedAt,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
