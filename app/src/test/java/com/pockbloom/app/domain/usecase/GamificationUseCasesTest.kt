package com.pockbloom.app.domain.usecase

import com.pockbloom.app.domain.model.ActivityType
import com.pockbloom.app.domain.model.Badge
import com.pockbloom.app.domain.model.TransactionType.EXPENSE
import com.pockbloom.app.domain.model.TransactionType.INCOME
import com.pockbloom.app.domain.validation.GoalInput
import com.pockbloom.app.domain.validation.TransactionInput
import com.pockbloom.app.testing.FakeCategoryRepository
import com.pockbloom.app.testing.FakeGamificationRepository
import com.pockbloom.app.testing.FakeGoalImageStore
import com.pockbloom.app.testing.FakeGoalLedgerRepository
import com.pockbloom.app.testing.FakeGoalRepository
import com.pockbloom.app.testing.FakeTransactionRepository
import com.pockbloom.app.testing.FakeUserSettingsRepository
import com.pockbloom.app.testing.FakeWeeklyTargetRepository
import com.pockbloom.app.testing.category
import com.pockbloom.app.testing.fixedClock
import com.pockbloom.app.testing.weeklyTarget
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.LocalDate

/**
 * FINANCIAL_RULES R10 through the real use cases, with in-memory repositories.
 * Today is Thu 12 Nov 2026 unless a test moves the clock.
 */
class GamificationUseCasesTest {

    private val today = LocalDate.of(2026, 11, 12)
    private val repo = FakeGamificationRepository()
    private val transactions = FakeTransactionRepository()
    private val categories = FakeCategoryRepository(listOf(category(1), category(2, INCOME)), transactions)
    private val ledger = FakeGoalLedgerRepository()
    private val goals = FakeGoalRepository(ledger, transactions)
    private val targets = FakeWeeklyTargetRepository()
    private val settings = FakeUserSettingsRepository()
    private var ids = 0
    private val newId = { "id${ids++}" }

    /** Every use case built on [clock], so a test can "travel" to another day. */
    private inner class App(val clock: Clock) {
        val gamification = GamificationUseCase(repo, targets, ledger, settings, clock)
        val saveTransaction = SaveTransactionUseCase(transactions, categories, settings, clock, newId, gamification)
        val saveGoal = SaveGoalUseCase(goals, ledger, FakeGoalImageStore(), settings, clock, newId, gamification)
        val money = GoalMoneyUseCase(goals, settings, clock, newId, gamification)
        val setTarget = SetWeeklyTargetUseCase(targets, settings, clock, gamification)
        val rewards = ObserveRewardsUseCase(repo, clock)
    }

    private val app = App(fixedClock(today))
    private fun on(date: LocalDate) = App(fixedClock(date))

    private suspend fun App.expense(amount: String, date: LocalDate = LocalDate.now(clock)) =
        saveTransaction(EXPENSE, TransactionInput(amount, 1, date, "")) as SaveTransactionResult.Saved

    private suspend fun App.income(amount: String) = saveTransaction(INCOME, TransactionInput(amount, 2, LocalDate.now(clock), ""))
    private suspend fun App.goal(target: String) = (saveGoal(null, GoalInput("Goal", target, null), null) as SaveGoalResult.Saved).goalId

    // --- Qualifying days (R10.1, R10.2, R10.5) ---

    @Test fun `R10_2 repeated actions on one day give one activity day and one daily reward`() = runTest {
        app.expense("5")
        app.expense("6")
        app.gamification.checkIn()
        app.gamification.checkIn()
        assertEquals(setOf(today), repo.days.value.keys)
        assertEquals(1, repo.keys().count { it.startsWith("daily:") })
        assertEquals(ActivityType.TRANSACTION, repo.days.value[today]) // first activity type is kept
    }

    @Test fun `U11 checking in twice increases the streak once`() = runTest {
        val first = app.gamification.checkIn()
        val second = app.gamification.checkIn()
        assertTrue(first.isNewDay)
        assertEquals(5, first.coinsEarned)
        assertFalse(second.isNewDay)
        assertEquals(0, second.coinsEarned)
        val overview = app.rewards().first()
        assertEquals(1, overview.streak.current)
        assertEquals(5L, overview.coins)
    }

    @Test fun `R10_5 a backdated transaction counts for today, never for its past date`() = runTest {
        app.expense("5", date = LocalDate.of(2026, 11, 1))
        assertEquals(setOf(today), repo.days.value.keys)
        assertEquals(1, app.rewards().first().streak.current)
    }

    @Test fun `R10_1 editing a transaction qualifies the day, deleting doesn't`() = runTest {
        val id = app.expense("5").id
        val tomorrow = on(today.plusDays(1))
        tomorrow.saveTransaction(EXPENSE, TransactionInput("7", 1, today, ""), editingId = id)
        assertTrue(today.plusDays(1) in repo.days.value.keys)

        transactions.delete(id)
        assertEquals(2, repo.days.value.size)
    }

    @Test fun `R10_1 setting aside and taking out money qualify the day`() = runTest {
        app.income("100")
        val goalId = app.goal("50")
        repo.days.value = emptyMap()
        app.money.allocate(goalId, "10", null)
        assertTrue(today in repo.days.value.keys)
        assertEquals(ActivityType.ALLOCATION, repo.days.value[today])

        val tomorrow = on(today.plusDays(1))
        tomorrow.money.withdraw(goalId, "5", null)
        assertTrue(today.plusDays(1) in repo.days.value.keys)
    }

    @Test fun `creating a goal or refused money moves don't qualify the day`() = runTest {
        val goalId = app.goal("50")
        app.money.allocate(goalId, "10", null) // refused: nothing free
        assertTrue(repo.days.value.isEmpty())
    }

    // --- Rewards (R10.9) ---

    @Test fun `R10_9 first transaction is rewarded once, edits and later ones don't repeat it`() = runTest {
        val id = app.expense("5").id
        app.saveTransaction(EXPENSE, TransactionInput("6", 1, today, ""), editingId = id)
        app.expense("7")
        transactions.delete(id)
        app.expense("8")
        assertEquals(1, repo.keys().count { it == "first_transaction" })
        assertEquals(listOf(Badge.FIRST_STEP), repo.badges.value.map { it.badge })
        assertEquals(15L, repo.coins) // 10 first transaction + 5 daily
    }

    @Test fun `R10_9 first goal and goal completion are rewarded once`() = runTest {
        app.income("200")
        val goalId = app.goal("100")
        app.goal("30")
        app.money.allocate(goalId, "100", null)
        app.money.withdraw(goalId, "40", null)
        app.money.allocate(goalId, "40", null) // completes again: no second reward
        assertEquals(1, repo.keys().count { it == "first_goal" })
        assertEquals(listOf("goal_completed:$goalId"), repo.keys().filter { it.startsWith("goal_completed") })
        val badges = repo.badges.value.map { it.badge }.toSet()
        assertTrue(Badge.DREAMER in badges && Badge.GOAL_GETTER in badges)
    }

    @Test fun `R7_9 lowering the target below the saved amount rewards the completion`() = runTest {
        app.income("200")
        val goalId = app.goal("100")
        app.money.allocate(goalId, "60", null)
        assertFalse(repo.keys().any { it.startsWith("goal_completed") })
        app.saveGoal(goalId, GoalInput("Goal", "50", null), null)
        assertTrue("goal_completed:$goalId" in repo.keys())
    }

    @Test fun `R10_9 reaching the weekly target is rewarded once per week`() = runTest {
        app.income("500")
        val goalId = app.goal("400")
        app.setTarget("30")
        app.money.allocate(goalId, "20", null)
        assertFalse(repo.keys().any { it.startsWith("weekly_target") })
        app.money.allocate(goalId, "10", null)
        app.money.allocate(goalId, "10", null)
        assertEquals(listOf("weekly_target:2026-11-09"), repo.keys().filter { it.startsWith("weekly_target") })

        // Next week: a new key.
        val nextWeek = on(LocalDate.of(2026, 11, 16))
        nextWeek.money.allocate(goalId, "30", null)
        assertTrue("weekly_target:2026-11-16" in repo.keys())
        assertTrue(Badge.WEEKLY_SAVER in repo.badges.value.map { it.badge })
    }

    @Test fun `R8_4 lowering the weekly target to what was saved counts as reached`() = runTest {
        targets.setTarget(weeklyTarget(LocalDate.of(2026, 11, 9), 10_000))
        app.income("500")
        val goalId = app.goal("400")
        app.money.allocate(goalId, "40", null)
        assertFalse(repo.keys().any { it.startsWith("weekly_target") })
        app.setTarget("40")
        assertTrue("weekly_target:2026-11-09" in repo.keys())
    }

    @Test fun `R10_9 streak milestones are granted when the streak reaches 3 and 7 days`() = runTest {
        for (offset in 6 downTo 0) {
            on(today.minusDays(offset.toLong())).gamification.checkIn()
            val keys = repo.keys().filter { it.startsWith("streak") }
            when (6 - offset + 1) {
                1, 2 -> assertTrue(keys.isEmpty())
                in 3..6 -> assertEquals(listOf("streak:3:2026-11-06"), keys)
                7 -> assertEquals(listOf("streak:3:2026-11-06", "streak:7:2026-11-06"), keys)
            }
        }
        val overview = app.rewards().first()
        assertEquals(7, overview.streak.current)
        assertEquals(7 * 5L + 20 + 50, overview.coins)
        assertTrue(overview.badges.first { it.badge == Badge.STREAK_7 }.isEarned)
        assertFalse(overview.badges.first { it.badge == Badge.STREAK_30 }.isEarned)
    }

    @Test fun `R10_7 a broken streak keeps coins, badges and the longest streak`() = runTest {
        for (offset in 2 downTo 0) on(today.minusDays(offset.toLong())).gamification.checkIn()
        val later = on(today.plusDays(5))
        val overview = later.rewards().first()
        assertEquals(0, overview.streak.current)
        assertTrue(overview.streak.isBroken)
        assertEquals(3, overview.streak.longest)
        assertEquals(35L, overview.coins)
        assertTrue(overview.badges.first { it.badge == Badge.STREAK_3 }.isEarned)
    }

    @Test fun `R10_6 days without income are never penalized`() = runTest {
        // Only expenses and check-ins, no income at all: the streak still grows normally.
        on(today.minusDays(2)).expense("3")
        on(today.minusDays(1)).gamification.checkIn()
        app.gamification.checkIn()
        assertEquals(3, app.rewards().first().streak.current)
    }

    @Test fun `ARCHITECTURE 5 a failing reward never breaks the financial write`() = runTest {
        repo.failing = true
        val result = app.expense("5")
        assertEquals(1, transactions.items.value.size)
        assertEquals(result.id, transactions.items.value.single().id)
        app.income("100")
        val goalId = app.goal("50")
        assertTrue(app.money.allocate(goalId, "10", null) is GoalMoneyResult.Done)
        assertTrue(app.setTarget("20") is SetWeeklyTargetResult.Saved)
    }

    @Test(expected = IllegalStateException::class)
    fun `a failing check-in is reported to the screen`() = runTest {
        repo.failing = true
        app.gamification.checkIn()
    }

    @Test fun `ObserveRewards lists every badge in a fixed order`() = runTest {
        val overview = app.rewards().first()
        assertEquals(Badge.entries.toList(), overview.badges.map { it.badge })
        assertTrue(overview.badges.none { it.isEarned })
        assertEquals(0L, overview.coins)
        assertFalse(overview.streak.hasHistory)
    }
}
