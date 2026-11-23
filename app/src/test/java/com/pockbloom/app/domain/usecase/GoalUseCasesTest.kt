package com.pockbloom.app.domain.usecase

import com.pockbloom.app.domain.calculation.DayStatus
import com.pockbloom.app.domain.calculation.LedgerError
import com.pockbloom.app.domain.model.MonthlyBudget
import com.pockbloom.app.domain.model.SystemCategories
import com.pockbloom.app.domain.model.TransactionType.EXPENSE
import com.pockbloom.app.domain.model.TransactionType.INCOME
import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.validation.GoalInput
import com.pockbloom.app.domain.validation.GoalTitleError
import com.pockbloom.app.testing.FakeBudgetRepository
import com.pockbloom.app.testing.FakeCategoryRepository
import com.pockbloom.app.testing.FakeGoalImageStore
import com.pockbloom.app.testing.FakeGoalLedgerRepository
import com.pockbloom.app.testing.FakeGoalRepository
import com.pockbloom.app.testing.FakeTransactionRepository
import com.pockbloom.app.testing.FakeUserSettingsRepository
import com.pockbloom.app.testing.FakeWeeklyTargetRepository
import com.pockbloom.app.testing.category
import com.pockbloom.app.testing.fixedClock
import com.pockbloom.app.testing.transaction
import com.pockbloom.app.testing.weeklyTarget
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import kotlin.random.Random

/** Goal use cases against in-memory repositories. Today: Thu 12 Nov 2026. */
class GoalUseCasesTest {

    private val clock = fixedClock()
    private val today = LocalDate.of(2026, 11, 12)
    private val transactions = FakeTransactionRepository()
    private val ledger = FakeGoalLedgerRepository()
    private val goals = FakeGoalRepository(ledger, transactions)
    private val images = FakeGoalImageStore()
    private val settings = FakeUserSettingsRepository()
    private var ids = 0
    private val newId = { "id${ids++}" }
    private val saveGoal = SaveGoalUseCase(goals, ledger, images, settings, clock, newId)
    private val money = GoalMoneyUseCase(goals, settings, clock, newId)
    private val deleteGoal = DeleteGoalUseCase(goals, images)
    private val observe = ObserveGoalsUseCase(goals, ledger, transactions, settings)
    private val categories = FakeCategoryRepository(listOf(category(1), category(9, INCOME, systemKey = SystemCategories.STARTING_BALANCE)))
    private val dashboard = ObserveDashboardUseCase(
        transactions, categories, FakeBudgetRepository(listOf(MonthlyBudget(YearMonth.of(2026, 11), Money(50_000), "RON", 0))),
        ledger, goals, settings, clock,
    )

    private suspend fun income(minor: Long, id: String = "i${ids++}") = transactions.insert(transaction(id, INCOME, minor, today, categoryId = 9))
    private suspend fun expense(minor: Long, id: String = "e${ids++}") = transactions.insert(transaction(id, EXPENSE, minor, today))
    private suspend fun create(title: String = "Headphones", target: String = "200") =
        (saveGoal(null, GoalInput(title, target, null), imagePath = null) as SaveGoalResult.Saved).goalId

    // --- Create / edit (R7.1, R7.9) ---

    @Test fun `R7_1 a new goal gets the active currency, the next position and a trimmed title`() = runTest {
        val first = create("  Headphones  ")
        val second = create("Trip")
        val g = goals.getById(first)!!
        assertEquals("Headphones", g.title)
        assertEquals("RON", g.currencyCode)
        assertEquals(0, g.sortOrder)
        assertEquals(1, goals.getById(second)!!.sortOrder)
        assertNull(g.firstCompletedAt)
        assertEquals(clock.millis(), g.createdAt)
    }

    @Test fun `R7_1 an invalid goal is not saved`() = runTest {
        val result = saveGoal(null, GoalInput(" ", "0", null), null) as SaveGoalResult.Invalid
        assertEquals(GoalTitleError.EMPTY, result.validation.titleError)
        assertEquals(AmountError.NOT_POSITIVE, result.validation.targetError)
        assertTrue(goals.items.value.isEmpty())
    }

    @Test fun `editing keeps the id and creation time, and a replaced photo file is deleted`() = runTest {
        val id = (saveGoal(null, GoalInput("Trip", "500", null), "goal_images/old.jpg") as SaveGoalResult.Saved).goalId
        saveGoal(id, GoalInput("Trip to Paris", "600", today.plusMonths(6)), "goal_images/new.jpg")
        val g = goals.getById(id)!!
        assertEquals("Trip to Paris", g.title)
        assertEquals(Money(60_000), g.target)
        assertEquals("goal_images/new.jpg", g.imagePath)
        assertEquals(listOf("goal_images/old.jpg"), images.deleted)
        assertEquals(SaveGoalResult.NotFound, saveGoal("missing", GoalInput("x", "1", null), null))
    }

    @Test fun `R7_9 lowering the target below the saved amount completes the goal`() = runTest {
        income(50_000)
        val id = create(target = "200")
        money.allocate(id, "120", null)
        assertNull(goals.getById(id)!!.firstCompletedAt)
        saveGoal(id, GoalInput("Headphones", "100", null), null)
        assertNotNull(goals.getById(id)!!.firstCompletedAt)
        val progress = observe.details(id).first()!!.progress
        assertTrue(progress.isCompleted)
        assertEquals(100, progress.percent)
        // The excess can be taken out (R7.9).
        assertTrue(money.withdraw(id, "20", null) is GoalMoneyResult.Done)
    }

    // --- Money in and out (R7.3–R7.6) ---

    @Test fun `R7_3 allocating changes F and saved, never T, income or expenses`() = runTest {
        income(30_000)
        expense(5_000)
        val id = create()
        val before = dashboard().first().summary

        assertEquals(GoalMoneyResult.Done(Money(10_000)), money.allocate(id, "100", "first step"))

        val after = dashboard().first().summary
        assertEquals(before.trackedBalance, after.trackedBalance) // R7.6
        assertEquals(before.incomeThisMonth, after.incomeThisMonth)
        assertEquals(before.expensesThisMonth, after.expensesThisMonth)
        assertEquals(before.remaining, after.remaining)
        assertEquals(before.freeBalance - Money(10_000), after.freeBalance)
        assertEquals(Money(10_000), observe.details(id).first()!!.progress.saved)
        assertEquals("first step", ledger.allocations.value.single().note)
    }

    @Test fun `R7_3 the use case refuses what the rules refuse and stores nothing`() = runTest {
        val id = create()
        assertEquals(GoalMoneyResult.Refused(LedgerError.NO_FREE_BALANCE), money.allocate(id, "10", null))
        income(5_000)
        assertEquals(GoalMoneyResult.Refused(LedgerError.MORE_THAN_FREE_BALANCE), money.allocate(id, "50.01", null))
        assertEquals(GoalMoneyResult.InvalidAmount(AmountError.NOT_POSITIVE), money.allocate(id, "0", null))
        assertEquals(GoalMoneyResult.Refused(LedgerError.GOAL_NOT_FOUND), money.allocate("missing", "1", null))
        assertTrue(ledger.allocations.value.isEmpty())
    }

    @Test fun `R7_4 taking out returns money to the free balance`() = runTest {
        income(30_000)
        val id = create()
        money.allocate(id, "100", null)
        assertEquals(GoalMoneyResult.Done(Money(4_000)), money.withdraw(id, "40", null))
        val board = observe.board().first()
        assertEquals(Money(24_000), board.freeBalance)
        assertEquals(Money(6_000), board.totalSaved)
        assertEquals(GoalMoneyResult.Refused(LedgerError.MORE_THAN_SAVED), money.withdraw(id, "60.01", null))
    }

    @Test fun `R7_5 undo keeps the original row and adds a linked withdrawal`() = runTest {
        income(30_000)
        val id = create()
        money.allocate(id, "100", null)
        val original = ledger.allocations.value.single()
        assertTrue(money.reverse(id, original.id) is GoalMoneyResult.Done)
        assertEquals(2, ledger.allocations.value.size)
        assertEquals(original, ledger.allocations.value.first()) // never edited
        assertEquals(original.id, ledger.allocations.value.last().reversesAllocationId)
        assertEquals(Money.ZERO, observe.details(id).first()!!.progress.saved)
        assertEquals(GoalMoneyResult.Refused(LedgerError.ALREADY_REVERSED), money.reverse(id, original.id))
    }

    @Test fun `R7_8 completion is recorded once and stays after taking money out`() = runTest {
        income(30_000)
        val id = create(target = "100")
        money.allocate(id, "100", null)
        val completedAt = goals.getById(id)!!.firstCompletedAt
        assertNotNull(completedAt)
        money.withdraw(id, "10", null)
        assertFalse(observe.details(id).first()!!.progress.isCompleted) // active again
        money.allocate(id, "10", null)
        assertEquals(completedAt, goals.getById(id)!!.firstCompletedAt)
    }

    @Test fun `R7_10 deleting a goal returns its money and deletes its history and photo`() = runTest {
        income(30_000)
        val id = (saveGoal(null, GoalInput("Trip", "500", null), "goal_images/trip.jpg") as SaveGoalResult.Saved).goalId
        money.allocate(id, "120", null)
        assertEquals(Money(18_000), observe.board().first().freeBalance)

        assertTrue(deleteGoal(id))
        val board = observe.board().first()
        assertEquals(Money(30_000), board.freeBalance)
        assertEquals(Money.ZERO, board.totalSaved)
        assertTrue(ledger.allocations.value.isEmpty())
        assertEquals(listOf("goal_images/trip.jpg"), images.deleted)
        assertFalse(deleteGoal(id))
    }

    @Test fun `R11_6 a goal in another currency is read-only`() = runTest {
        goals.insert(com.pockbloom.app.testing.goal("eur", 10_000, currency = "EUR"))
        assertTrue(observe.details("eur").first()!!.isReadOnly)
        income(10_000)
        assertEquals(GoalMoneyResult.Refused(LedgerError.CURRENCY_MISMATCH), money.allocate("eur", "1", null))
    }

    // --- M3 features now fed by allocations ---

    @Test fun `R8_2 and R9 setting money aside counts for the week and marks the day as Saved`() = runTest {
        income(30_000)
        val id = create()
        val targets = FakeWeeklyTargetRepository(listOf(weeklyTarget(LocalDate.of(2026, 11, 9), 5_000)))
        val calendar = ObserveCalendarUseCase(transactions, categories, FakeBudgetRepository(), ledger, targets, settings, clock)
        money.allocate(id, "30", null)
        val view = calendar(YearMonth.of(2026, 11), today).first()
        assertEquals(Money(3_000), view.week.actual)
        assertEquals(60, view.week.progressPercent)
        assertEquals(DayStatus.SAVED, view.selectedDay!!.status)
    }

    @Test fun `the dashboard highlights the first active goal and the total saved`() = runTest {
        income(50_000)
        val done = create("Done", "10")
        val active = create("Trip", "500")
        money.allocate(done, "10", null)
        money.allocate(active, "50", null)
        val d = dashboard().first()
        assertEquals(active, d.highlightedGoal!!.goal.id)
        assertEquals(Money(6_000), d.totalSaved)
        assertEquals(Money(44_000), d.summary.freeBalance)
    }

    // --- R7.6 conservation, property-style with a fixed seed ---

    @Test fun `R7_6 money is conserved - F plus all saved equals T after 500 random operations`() = runTest {
        val random = Random(20261112)
        val goalIds = mutableListOf<String>()
        var accepted = 0
        fun count(r: GoalMoneyResult?) { if (r is GoalMoneyResult.Done) accepted++ }
        repeat(500) { step ->
            // Creating is twice as likely as deleting, so there are usually goals to move money into.
            when (random.nextInt(12)) {
                0 -> income(random.nextLong(1, 50_000))
                1 -> expense(random.nextLong(1, 30_000))
                2, 9 -> goalIds += create("G$step", (random.nextLong(1, 100_000) / 100.0).let { "%.2f".format(java.util.Locale.ROOT, it.coerceAtLeast(0.01)) })
                3, 4, 10, 11 -> goalIds.randomOrNull(random)?.let { count(money.allocate(it, amount(random), null)) }
                5 -> goalIds.randomOrNull(random)?.let { count(money.withdraw(it, amount(random), null)) }
                6 -> goalIds.randomOrNull(random)?.let { g ->
                    ledger.allocations.value.filter { it.goalId == g }.randomOrNull(random)?.let { count(money.reverse(g, it.id)) }
                }
                7 -> goalIds.randomOrNull(random)?.let { g ->
                    goalIds -= g
                    deleteGoal(g)
                }
                8 -> goalIds.randomOrNull(random)?.let { g ->
                    saveGoal(g, GoalInput("G", amount(random), null), null)
                }
            }
            assertConserved(step)
        }
        assertTrue("the sequence must actually move money (accepted: $accepted)", accepted > 50)
    }

    private fun amount(random: Random): String = "${random.nextInt(1, 300)}.${random.nextInt(0, 100).toString().padStart(2, '0')}"

    private suspend fun assertConserved(step: Int) {
        val board = observe.board().first()
        val summary = dashboard().first().summary
        val sumSaved = board.goals.fold(Money.ZERO) { acc, g -> acc + g.saved }
        assertEquals("step $step: F + Σ saved = T", summary.trackedBalance, board.freeBalance + sumSaved)
        assertEquals("step $step: board and dashboard agree on F", summary.freeBalance, board.freeBalance)
        board.goals.forEach { assertFalse("step $step: saved(${it.goal.id}) ≥ 0", it.saved.isNegative) }
    }
}
