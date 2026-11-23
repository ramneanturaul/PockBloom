package com.pockbloom.app.domain.calculation

import com.pockbloom.app.domain.model.Badge
import com.pockbloom.app.domain.model.RewardGrant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** FINANCIAL_RULES R10.9–R10.10: deterministic keys and amounts. */
class RewardRulesTest {

    private val today = LocalDate.of(2026, 11, 12)
    private fun run(length: Int) = (0 until length).map { today.minusDays(it.toLong()) }.toSet()

    @Test fun `R10_9 keys and coins match the table`() {
        assertEquals(RewardGrant("daily:2026-11-12", 5), RewardRules.daily(today))
        assertEquals(RewardGrant("first_transaction", 10, Badge.FIRST_STEP), RewardRules.firstTransaction())
        assertEquals(RewardGrant("first_goal", 10, Badge.DREAMER), RewardRules.firstGoal())
        assertEquals(RewardGrant("goal_completed:g1", 50, Badge.GOAL_GETTER), RewardRules.goalCompleted("g1"))
        assertEquals(RewardGrant("weekly_target:2026-11-09", 15, Badge.WEEKLY_SAVER), RewardRules.weeklyTarget(LocalDate.of(2026, 11, 9)))
    }

    @Test fun `streaks below 3 days earn only the daily reward`() {
        assertEquals(listOf(RewardRules.daily(today)), RewardRules.forActivity(today, run(2)))
    }

    @Test fun `R10_9 streak milestones 3, 7 and 30 are keyed by the run's start date`() {
        assertEquals(listOf(RewardGrant("streak:3:2026-11-10", 20, Badge.STREAK_3)), RewardRules.streak(today, run(3)))
        assertEquals(
            listOf("streak:3:2026-11-06", "streak:7:2026-11-06"),
            RewardRules.streak(today, run(7)).map { it.key },
        )
        val thirty = RewardRules.streak(today, run(30))
        assertEquals(listOf(20, 50, 150), thirty.map { it.coins })
        assertEquals(listOf(Badge.STREAK_3, Badge.STREAK_7, Badge.STREAK_30), thirty.map { it.badge })
    }

    @Test fun `the same streak gives the same keys every day, so its coins are granted once`() {
        val dayThree = RewardRules.streak(today, run(3)).map { it.key }
        val dayFour = RewardRules.streak(today.plusDays(1), run(3) + today.plusDays(1)).map { it.key }
        assertEquals(dayThree, dayFour)
    }

    @Test fun `a new streak after a break gets new keys`() {
        val first = RewardRules.streak(LocalDate.of(2026, 11, 3), (1..3).map { LocalDate.of(2026, 11, it) }.toSet()).single().key
        val second = RewardRules.streak(today, run(3)).single().key
        assertTrue(first != second)
    }

    @Test fun `no streak reward when today doesn't qualify`() {
        assertTrue(RewardRules.streak(today, run(5).map { it.minusDays(1) }.toSet()).isEmpty())
    }
}
