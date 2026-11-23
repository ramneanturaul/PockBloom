package com.pockbloom.app.domain.calculation

import com.pockbloom.app.domain.model.AllocationKind.ALLOCATE
import com.pockbloom.app.domain.model.AllocationKind.WITHDRAW
import com.pockbloom.app.domain.model.GoalAllocation
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.testing.allocation
import com.pockbloom.app.testing.goal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** FINANCIAL_RULES R7.2–R7.9: the rules every ledger write must pass. */
class GoalLedgerRulesTest {

    private val today = LocalDate.of(2026, 11, 12)
    private val request = LedgerRequest(id = "new", now = 1_000, today = today, note = null)
    private val headphones = goal("g1", targetMinor = 20_000)

    /** T = 350.00, A_all = 100.00 → F = 250.00 (FINANCIAL_RULES worked example). */
    private fun state(
        entries: List<GoalAllocation> = listOf(allocation("a1", ALLOCATE, 10_000, today)),
        tracked: Long = 35_000,
        netSetAside: Long = entries.fold(0L) { acc, r -> acc + r.signedAmount.minor },
        goal: com.pockbloom.app.domain.model.Goal = headphones,
        currency: String = "RON",
    ) = LedgerState(goal, entries, Money(tracked), Money(netSetAside), currency)

    private fun accepted(d: LedgerDecision) = d as LedgerDecision.Accept
    private fun rejected(d: LedgerDecision) = (d as LedgerDecision.Reject).error

    // --- R7.3 allocate ---

    @Test fun `R7_3 the worked example - free balance 250, saved 100 of 200`() {
        val s = state()
        assertEquals(Money(25_000), s.freeBalance)
        assertEquals(Money(10_000), s.saved)
    }

    @Test fun `R7_3 an allocation within F and within the remaining target is accepted`() {
        val d = accepted(GoalLedgerRules.allocate(state(), Money(5_000), request))
        assertEquals(ALLOCATE, d.entry.kind)
        assertEquals(Money(5_000), d.entry.amount)
        assertEquals("g1", d.entry.goalId)
        assertEquals("RON", d.entry.currencyCode)
        assertEquals(today, d.entry.occurredDate)
        assertNull(d.entry.reversesAllocationId)
        assertNull(d.completedAt)
    }

    @Test fun `R7_3 exactly the remaining target is accepted and completes the goal`() {
        val d = accepted(GoalLedgerRules.allocate(state(), Money(10_000), request))
        assertEquals(1_000L, d.completedAt)
    }

    @Test fun `R7_3 one bani more than the remaining target is refused`() {
        assertEquals(LedgerError.MORE_THAN_REMAINING, rejected(GoalLedgerRules.allocate(state(), Money(10_001), request)))
    }

    @Test fun `R7_3 exactly F is accepted, one bani more is refused`() {
        val big = goal("g1", targetMinor = 100_000)
        assertTrue(GoalLedgerRules.allocate(state(goal = big), Money(25_000), request) is LedgerDecision.Accept)
        assertEquals(LedgerError.MORE_THAN_FREE_BALANCE, rejected(GoalLedgerRules.allocate(state(goal = big), Money(25_001), request)))
    }

    @Test fun `R7_3 nothing can be allocated while F is 0 or negative`() {
        assertEquals(LedgerError.NO_FREE_BALANCE, rejected(GoalLedgerRules.allocate(state(tracked = 10_000), Money(1), request)))
        assertEquals(LedgerError.NO_FREE_BALANCE, rejected(GoalLedgerRules.allocate(state(tracked = -500), Money(1), request)))
    }

    @Test fun `R7_3 F counts money set aside for other goals too`() {
        // T 350, this goal 100, another goal 240 → F = 10
        val s = state(netSetAside = 34_000)
        assertEquals(Money(1_000), s.freeBalance)
        assertEquals(LedgerError.MORE_THAN_FREE_BALANCE, rejected(GoalLedgerRules.allocate(s, Money(1_001), request)))
    }

    @Test fun `R7_3 a completed goal takes no more money`() {
        val full = state(entries = listOf(allocation("a1", ALLOCATE, 20_000, today)))
        assertEquals(LedgerError.GOAL_ALREADY_COMPLETE, rejected(GoalLedgerRules.allocate(full, Money(1), request)))
    }

    @Test fun `R11_6 a goal in another currency is read-only`() {
        val eur = state(goal = goal("g1", 20_000, currency = "EUR"))
        assertEquals(LedgerError.CURRENCY_MISMATCH, rejected(GoalLedgerRules.allocate(eur, Money(1), request)))
        assertEquals(LedgerError.CURRENCY_MISMATCH, rejected(GoalLedgerRules.withdraw(eur, Money(1), request)))
        assertEquals(LedgerError.CURRENCY_MISMATCH, rejected(GoalLedgerRules.reverse(eur, "a1", request)))
    }

    @Test fun `the note is trimmed, emptied to null and cut to 80 characters`() {
        assertNull(accepted(GoalLedgerRules.allocate(state(), Money(1), request.copy(note = "   "))).entry.note)
        assertEquals("Birthday", accepted(GoalLedgerRules.allocate(state(), Money(1), request.copy(note = " Birthday "))).entry.note)
        assertEquals(80, accepted(GoalLedgerRules.allocate(state(), Money(1), request.copy(note = "x".repeat(200)))).entry.note!!.length)
    }

    // --- R7.4 withdraw ---

    @Test fun `R7_4 up to the saved amount can be taken out`() {
        val d = accepted(GoalLedgerRules.withdraw(state(), Money(10_000), request))
        assertEquals(WITHDRAW, d.entry.kind)
        assertNull(d.completedAt)
    }

    @Test fun `R7_4 more than saved, or from an empty goal, is refused`() {
        assertEquals(LedgerError.MORE_THAN_SAVED, rejected(GoalLedgerRules.withdraw(state(), Money(10_001), request)))
        assertEquals(LedgerError.NOTHING_SAVED, rejected(GoalLedgerRules.withdraw(state(entries = emptyList()), Money(1), request)))
    }

    @Test fun `R7_4 taking out works even when F is negative`() {
        val s = state(tracked = -5_000)
        assertTrue(GoalLedgerRules.withdraw(s, Money(1_000), request) is LedgerDecision.Accept)
    }

    // --- R7.5 reverse ---

    @Test fun `R7_5 undo creates a linked withdrawal of the same amount`() {
        val d = accepted(GoalLedgerRules.reverse(state(), "a1", request))
        assertEquals(WITHDRAW, d.entry.kind)
        assertEquals(Money(10_000), d.entry.amount)
        assertEquals("a1", d.entry.reversesAllocationId)
    }

    @Test fun `R7_5 an allocation can be undone only once`() {
        val entries = listOf(
            allocation("a1", ALLOCATE, 10_000, today),
            allocation("a2", ALLOCATE, 5_000, today),
            allocation("r1", WITHDRAW, 10_000, today).copy(reversesAllocationId = "a1"),
        )
        assertEquals(LedgerError.ALREADY_REVERSED, rejected(GoalLedgerRules.reverse(state(entries), "a1", request)))
    }

    @Test fun `R7_5 withdrawals and unknown rows can't be undone`() {
        val entries = listOf(allocation("a1", ALLOCATE, 10_000, today), allocation("w1", WITHDRAW, 1_000, today))
        assertEquals(LedgerError.NOT_REVERSIBLE, rejected(GoalLedgerRules.reverse(state(entries), "w1", request)))
        assertEquals(LedgerError.NOT_REVERSIBLE, rejected(GoalLedgerRules.reverse(state(entries), "nope", request)))
    }

    @Test fun `R7_5 undo is refused when it would make saved negative`() {
        val entries = listOf(allocation("a1", ALLOCATE, 10_000, today), allocation("w1", WITHDRAW, 6_000, today))
        assertEquals(LedgerError.REVERSAL_EXCEEDS_SAVED, rejected(GoalLedgerRules.reverse(state(entries), "a1", request)))
    }

    // --- R7.8 / R7.9 completion ---

    @Test fun `R7_8 completion is recorded only the first time`() {
        val once = headphones.copy(firstCompletedAt = 500)
        val d = accepted(GoalLedgerRules.allocate(state(goal = once), Money(10_000), request))
        assertNull(d.completedAt)
    }

    @Test fun `R7_9 lowering the target below saved completes the goal`() {
        assertEquals(7L, GoalLedgerRules.completedAt(headphones.copy(target = Money(5_000)), Money(10_000), 7))
        assertNull(GoalLedgerRules.completedAt(headphones, Money(10_000), 7))
    }
}
