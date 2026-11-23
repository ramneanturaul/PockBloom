package com.pockbloom.app.domain.model

import com.pockbloom.app.domain.money.Money
import java.time.LocalDate

/**
 * One row of the append-only goal ledger (FINANCIAL_RULES R7.3–R7.6).
 * [amount] is always positive; the direction comes from [kind] (R1.4).
 * Writing allocations arrives with goals in M4; M3 only reads them (R8.2, R9 "Saved").
 */
data class GoalAllocation(
    val id: String,
    val goalId: String,
    val kind: AllocationKind,
    val amount: Money,
    val currencyCode: String,
    val occurredAt: Long,
    val occurredDate: LocalDate,
    val reversesAllocationId: String?,
    val note: String?,
    val createdAt: Long,
) {
    /** + for an allocation, − for a withdrawal. */
    val signedAmount: Money get() = if (kind == AllocationKind.ALLOCATE) amount else -amount
}
