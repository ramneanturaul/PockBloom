package com.pockbloom.app.domain.calculation

import com.pockbloom.app.domain.model.AllocationKind
import com.pockbloom.app.domain.model.Goal
import com.pockbloom.app.domain.model.GoalAllocation
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.sum

/** A goal with its derived figures (FINANCIAL_RULES R7.2, R7.7, R7.8). */
data class GoalProgress(
    val goal: Goal,
    /** Allocations − withdrawals of this goal. Never negative (R7.2). */
    val saved: Money,
) {
    /** R7.7: floor(saved × 100 / target), capped at 100. */
    val percent: Int = minOf(Math.multiplyExact(saved.minor, 100L) / goal.target.minor, 100L).toInt()

    /** R7.8: completed while saved ≥ target. Withdrawing below the target makes it active again. */
    val isCompleted: Boolean get() = saved >= goal.target

    /** What is still missing; 0 when completed. This is also the most that can be allocated (R7.3). */
    val remaining: Money get() = if (isCompleted) Money.ZERO else goal.target - saved
}

/** One row of a goal's savings history, with what happened to it later (R7.5). */
data class LedgerEntry(
    val allocation: GoalAllocation,
    /** This allocation was undone by a later withdrawal. */
    val isReversed: Boolean,
    /** Undo is offered only for allocations that are not reversed yet and can still be taken out (R7.5). */
    val canReverse: Boolean,
)

object GoalCalculator {

    fun saved(goalId: String, allocations: List<GoalAllocation>): Money =
        allocations.filter { it.goalId == goalId }.map { it.signedAmount }.sum()

    fun progress(goal: Goal, allocations: List<GoalAllocation>): GoalProgress = GoalProgress(goal, saved(goal.id, allocations))

    /** Active goals first (in board order), then completed ones. */
    fun board(goals: List<Goal>, allocations: List<GoalAllocation>): List<GoalProgress> {
        val savedByGoal = allocations.groupBy { it.goalId }.mapValues { (_, rows) -> rows.map { it.signedAmount }.sum() }
        return goals
            .map { GoalProgress(it, savedByGoal[it.id] ?: Money.ZERO) }
            .sortedWith(compareBy<GoalProgress> { it.isCompleted }.thenBy { it.goal.sortOrder }.thenBy { it.goal.createdAt })
    }

    /** History of one goal, newest first. */
    fun history(goalId: String, allocations: List<GoalAllocation>): List<LedgerEntry> {
        val rows = allocations.filter { it.goalId == goalId }
        val reversedIds = rows.mapNotNull { it.reversesAllocationId }.toSet()
        val saved = rows.map { it.signedAmount }.sum()
        return rows
            .sortedWith(compareByDescending<GoalAllocation> { it.occurredAt }.thenByDescending { it.createdAt })
            .map { row ->
                val reversed = row.id in reversedIds
                LedgerEntry(
                    allocation = row,
                    isReversed = reversed,
                    canReverse = row.kind == AllocationKind.ALLOCATE && !reversed && row.amount <= saved,
                )
            }
    }
}
