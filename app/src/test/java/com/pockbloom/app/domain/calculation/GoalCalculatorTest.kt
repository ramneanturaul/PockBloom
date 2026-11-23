package com.pockbloom.app.domain.calculation

import com.pockbloom.app.domain.model.AllocationKind.ALLOCATE
import com.pockbloom.app.domain.model.AllocationKind.WITHDRAW
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.testing.allocation
import com.pockbloom.app.testing.goal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** FINANCIAL_RULES R7.2, R7.5, R7.7, R7.8. */
class GoalCalculatorTest {

    private val d = LocalDate.of(2026, 11, 12)

    @Test fun `R7_2 saved is allocations minus withdrawals of that goal only`() {
        val rows = listOf(
            allocation("a", ALLOCATE, 10_000, d),
            allocation("b", WITHDRAW, 2_500, d),
            allocation("c", ALLOCATE, 9_999, d, goalId = "other"),
        )
        assertEquals(Money(7_500), GoalCalculator.saved("g1", rows))
    }

    @Test fun `R7_7 progress rounds down and is capped at 100`() {
        val g = goal("g1", 120_000)
        assertEquals(60, GoalProgress(g, Money(72_000)).percent) // "720 of 1,200 RON · 60%"
        assertEquals(0, GoalProgress(g, Money(1_199)).percent) // 0.999% → 0
        assertEquals(99, GoalProgress(g, Money(119_999)).percent)
        assertEquals(100, GoalProgress(g, Money(120_000)).percent)
        assertEquals(100, GoalProgress(goal("g1", 5_000), Money(10_000)).percent) // R7.9: target lowered below saved
    }

    @Test fun `R7_8 completed while saved reaches the target, active again below it`() {
        val g = goal("g1", 20_000)
        assertTrue(GoalProgress(g, Money(20_000)).isCompleted)
        assertEquals(Money.ZERO, GoalProgress(g, Money(25_000)).remaining)
        assertFalse(GoalProgress(g, Money(19_999)).isCompleted)
        assertEquals(Money(1), GoalProgress(g, Money(19_999)).remaining)
    }

    @Test fun `the board shows active goals first, in their order`() {
        val goals = listOf(goal("done", 1_000, sortOrder = 0), goal("b", 1_000, sortOrder = 2), goal("a", 1_000, sortOrder = 1))
        val rows = listOf(allocation("x", ALLOCATE, 1_000, d, goalId = "done"))
        assertEquals(listOf("a", "b", "done"), GoalCalculator.board(goals, rows).map { it.goal.id })
    }

    @Test fun `R7_5 history marks undone rows and offers undo only where it is allowed`() {
        val rows = listOf(
            allocation("a1", ALLOCATE, 5_000, d).copy(occurredAt = 1),
            allocation("a2", ALLOCATE, 3_000, d).copy(occurredAt = 2),
            allocation("r1", WITHDRAW, 5_000, d).copy(occurredAt = 3, reversesAllocationId = "a1"),
            allocation("w1", WITHDRAW, 1_000, d).copy(occurredAt = 4),
        )
        val history = GoalCalculator.history("g1", rows)
        assertEquals(listOf("w1", "r1", "a2", "a1"), history.map { it.allocation.id }) // newest first
        val byId = history.associateBy { it.allocation.id }
        assertTrue(byId.getValue("a1").isReversed)
        assertFalse(byId.getValue("a1").canReverse)
        assertFalse(byId.getValue("a2").canReverse) // saved is 2,000 < 3,000
        assertFalse(byId.getValue("w1").canReverse)
        assertFalse(byId.getValue("r1").canReverse)
    }
}
