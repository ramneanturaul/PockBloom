package com.pockbloom.app.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pockbloom.app.data.local.PockBloomDatabase
import com.pockbloom.app.data.local.entity.RewardLedgerEntity
import com.pockbloom.app.domain.calculation.RewardRules
import com.pockbloom.app.domain.model.ActivityDay
import com.pockbloom.app.domain.model.ActivityType
import com.pockbloom.app.domain.model.Badge
import com.pockbloom.app.domain.model.RewardGrant
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** R10 storage on a real (in-memory) Room database: insert-or-ignore days, unique reward keys, badges once. */
@RunWith(AndroidJUnit4::class)
class GamificationRepositoryTest {

    private lateinit var db: PockBloomDatabase
    private lateinit var repo: RoomGamificationRepository
    private val today = LocalDate.of(2026, 11, 12)

    @Before fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PockBloomDatabase::class.java).build()
        repo = RoomGamificationRepository(db)
    }

    @After fun tearDown() = db.close()

    @Test fun sameDayIsStoredOnceAndKeepsTheFirstActivityType() = runTest {
        val first = repo.record(ActivityDay(today, ActivityType.TRANSACTION), 1) { emptyList() }
        val second = repo.record(ActivityDay(today, ActivityType.CHECK_IN), 2) { emptyList() }
        assertTrue(first.isNewActivityDay)
        assertFalse(second.isNewActivityDay)
        assertEquals(listOf(today), repo.observeActivityDays().first())
        assertEquals(1, db.query("SELECT * FROM activity_days WHERE firstActivityType = 'TRANSACTION'", null).use { it.count })
    }

    @Test fun duplicateRewardKeyIsANoOp() = runTest {
        val grant = RewardRules.daily(today)
        val first = repo.record(null, 1) { listOf(grant) }
        val second = repo.record(null, 2) { listOf(grant) }
        assertEquals(listOf(grant), first.granted)
        assertTrue(second.granted.isEmpty())
        assertEquals(1, repo.observeRewards().first().size)

        // Even a direct insert of the same key is ignored by the unique index.
        assertEquals(-1L, db.gamificationDao().insertReward(RewardLedgerEntity(rewardKey = grant.key, coins = 999, earnedAt = 3)))
        assertEquals(listOf(5), db.gamificationDao().rewards().map { it.coins })
    }

    @Test fun badgeIsEarnedOnceAndKeepsItsFirstDate() = runTest {
        repo.record(null, 10) { listOf(RewardGrant("streak:3:2026-11-01", 20, Badge.STREAK_3)) }
        repo.record(null, 20) { listOf(RewardGrant("streak:3:2026-11-10", 20, Badge.STREAK_3)) }
        val badges = repo.observeBadges().first()
        assertEquals(listOf(Badge.STREAK_3), badges.map { it.badge })
        assertEquals(10L, badges.single().earnedAt)
        assertEquals(40, repo.observeRewards().first().sumOf { it.coins }) // a new streak earns its coins again
    }

    @Test fun grantsSeeTheDayJustRecorded() = runTest {
        repo.record(ActivityDay(today.minusDays(2), ActivityType.CHECK_IN), 1) { emptyList() }
        repo.record(ActivityDay(today.minusDays(1), ActivityType.CHECK_IN), 2) { emptyList() }
        val outcome = repo.record(ActivityDay(today, ActivityType.CHECK_IN), 3) { days -> RewardRules.forActivity(today, days) }
        assertEquals(listOf("daily:2026-11-12", "streak:3:2026-11-10"), outcome.granted.map { it.key })
    }

    @Test fun concurrentSameDayActionsGrantTheDailyRewardOnce() = runTest {
        val results = (1..10).map {
            async { repo.record(ActivityDay(today, ActivityType.TRANSACTION), it.toLong()) { days -> RewardRules.forActivity(today, days) } }
        }.awaitAll()
        assertEquals(1, results.count { it.isNewActivityDay })
        assertEquals(1, results.sumOf { it.granted.size })
        assertEquals(5, repo.observeRewards().first().sumOf { it.coins })
    }

    @Test fun rewardsArePersistedAcrossAFileDatabaseReopen() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "gamification_restart_test.db"
        context.deleteDatabase(name)
        val fileDb = PockBloomDatabase.build(context, name)
        RoomGamificationRepository(fileDb).record(ActivityDay(today, ActivityType.CHECK_IN), 1) { days -> RewardRules.forActivity(today, days) }
        fileDb.close()

        val reopened = PockBloomDatabase.build(context, name)
        val again = RoomGamificationRepository(reopened)
        assertEquals(listOf(today), again.observeActivityDays().first())
        assertTrue(again.record(ActivityDay(today, ActivityType.CHECK_IN), 2) { days -> RewardRules.forActivity(today, days) }.granted.isEmpty())
        reopened.close()
        context.deleteDatabase(name)
    }
}
