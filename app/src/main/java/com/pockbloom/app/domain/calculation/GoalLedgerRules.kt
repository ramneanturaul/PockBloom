package com.pockbloom.app.domain.calculation

import com.pockbloom.app.domain.model.AllocationKind
import com.pockbloom.app.domain.model.Goal
import com.pockbloom.app.domain.model.GoalAllocation
import com.pockbloom.app.domain.money.Money

/** Why a ledger write was refused. Each maps to a friendly message in the UI. */
enum class LedgerError {
    GOAL_NOT_FOUND,

    /** R11.6: a goal in another currency is read-only until the user switches back. */
    CURRENCY_MISMATCH,

    /** R6.10 / R7.3: nothing is free to set aside (F ≤ 0). */
    NO_FREE_BALANCE,

    /** R7.3: a > F. */
    MORE_THAN_FREE_BALANCE,

    /** R7.3: the goal is already complete, nothing more can go in. */
    GOAL_ALREADY_COMPLETE,

    /** R7.3: a > target − saved (no overfilling). */
    MORE_THAN_REMAINING,

    /** R7.4: saved = 0, nothing to take out. */
    NOTHING_SAVED,

    /** R7.4: w > saved. */
    MORE_THAN_SAVED,

    /** R7.5: only an allocation of this goal can be undone. */
    NOT_REVERSIBLE,

    /** R7.5: an allocation can be undone only once. */
    ALREADY_REVERSED,

    /** R7.5: undoing would take saved(G) below 0. */
    REVERSAL_EXCEEDS_SAVED,
}

/** Everything the rules need, read inside the same database transaction as the write (R7.3). */
data class LedgerState(
    val goal: Goal,
    /** All ledger rows of this goal. */
    val goalEntries: List<GoalAllocation>,
    /** T = I_all − E_all in the active currency (R6.3). */
    val trackedBalance: Money,
    /** A_all in the active currency, all goals (R6). */
    val netSetAside: Money,
    val activeCurrency: String,
) {
    /** F = T − A_all (R6.5). */
    val freeBalance: Money get() = trackedBalance - netSetAside
    val saved: Money get() = GoalCalculator.saved(goal.id, goalEntries)
}

sealed interface LedgerDecision {
    /**
     * Insert [entry]. When [completedAt] is set, the goal reached its target for the first time and
     * `firstCompletedAt` must be recorded in the same transaction (R7.8).
     */
    data class Accept(val entry: GoalAllocation, val completedAt: Long?) : LedgerDecision
    data class Reject(val error: LedgerError) : LedgerDecision
}

/** Data for a new ledger row that the rules don't decide: identity and time. */
data class LedgerRequest(
    val id: String,
    val now: Long,
    val today: java.time.LocalDate,
    val note: String?,
)

/**
 * FINANCIAL_RULES R7.3–R7.6 as pure functions. The repository runs them on fresh data inside a
 * database transaction and inserts only what they accept, so money is never created or destroyed.
 */
object GoalLedgerRules {

    const val MAX_NOTE_LENGTH = 80

    /** R7.3: `0 < a ≤ F` and `a ≤ target − saved`. */
    fun allocate(state: LedgerState, amount: Money, request: LedgerRequest): LedgerDecision {
        require(amount.isPositive) { "Amounts are validated as positive before reaching the rules (R1.4)" }
        currencyError(state)?.let { return LedgerDecision.Reject(it) }
        val free = state.freeBalance
        val progress = GoalProgress(state.goal, state.saved)
        val error = when {
            !free.isPositive -> LedgerError.NO_FREE_BALANCE
            progress.isCompleted -> LedgerError.GOAL_ALREADY_COMPLETE
            amount > free -> LedgerError.MORE_THAN_FREE_BALANCE
            amount > progress.remaining -> LedgerError.MORE_THAN_REMAINING
            else -> null
        }
        if (error != null) return LedgerDecision.Reject(error)
        val entry = entry(state, AllocationKind.ALLOCATE, amount, request, reverses = null)
        return LedgerDecision.Accept(entry, completedAt(state, state.saved + amount, request.now))
    }

    /** R7.4: `0 < w ≤ saved`. The money returns to the free balance. */
    fun withdraw(state: LedgerState, amount: Money, request: LedgerRequest): LedgerDecision {
        require(amount.isPositive) { "Amounts are validated as positive before reaching the rules (R1.4)" }
        currencyError(state)?.let { return LedgerDecision.Reject(it) }
        val saved = state.saved
        val error = when {
            !saved.isPositive -> LedgerError.NOTHING_SAVED
            amount > saved -> LedgerError.MORE_THAN_SAVED
            else -> null
        }
        if (error != null) return LedgerDecision.Reject(error)
        return LedgerDecision.Accept(entry(state, AllocationKind.WITHDRAW, amount, request, reverses = null), completedAt = null)
    }

    /** R7.5: a linked withdrawal of the same amount; the original row is never edited or deleted. */
    fun reverse(state: LedgerState, allocationId: String, request: LedgerRequest): LedgerDecision {
        currencyError(state)?.let { return LedgerDecision.Reject(it) }
        val original = state.goalEntries.firstOrNull { it.id == allocationId }
        val error = when {
            original == null || original.kind != AllocationKind.ALLOCATE -> LedgerError.NOT_REVERSIBLE
            state.goalEntries.any { it.reversesAllocationId == allocationId } -> LedgerError.ALREADY_REVERSED
            original.amount > state.saved -> LedgerError.REVERSAL_EXCEEDS_SAVED
            else -> null
        }
        if (error != null) return LedgerDecision.Reject(error)
        val entry = entry(state, AllocationKind.WITHDRAW, original!!.amount, request, reverses = allocationId)
        return LedgerDecision.Accept(entry, completedAt = null)
    }

    /** R7.8: the first time saved reaches the target. Also used when the target is lowered (R7.9). */
    fun completedAt(goal: Goal, savedAfter: Money, now: Long): Long? =
        if (goal.firstCompletedAt == null && savedAfter >= goal.target) now else null

    private fun completedAt(state: LedgerState, savedAfter: Money, now: Long) = completedAt(state.goal, savedAfter, now)

    private fun currencyError(state: LedgerState): LedgerError? =
        if (state.goal.currencyCode != state.activeCurrency) LedgerError.CURRENCY_MISMATCH else null

    private fun entry(state: LedgerState, kind: AllocationKind, amount: Money, request: LedgerRequest, reverses: String?) =
        GoalAllocation(
            id = request.id,
            goalId = state.goal.id,
            kind = kind,
            amount = amount,
            currencyCode = state.goal.currencyCode,
            occurredAt = request.now,
            occurredDate = request.today,
            reversesAllocationId = reverses,
            note = request.note?.trim()?.takeIf { it.isNotEmpty() }?.take(MAX_NOTE_LENGTH),
            createdAt = request.now,
        )
}
