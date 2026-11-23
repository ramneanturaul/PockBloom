package com.pockbloom.app.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pockbloom.app.data.local.PockBloomDatabase
import com.pockbloom.app.domain.calculation.WeeklyTargetResolver
import com.pockbloom.app.domain.model.AllocationKind
import com.pockbloom.app.domain.model.WeeklySavingsTarget
import com.pockbloom.app.domain.money.Money
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** M3 storage on a real (in-memory) Room database: weekly targets (R8.1) and reading the goal ledger (R8.2, R9). */
@RunWith(AndroidJUnit4::class)
class CalendarRepositoriesTest {

    private lateinit var db: PockBloomDatabase
    private lateinit var targets: RoomWeeklyTargetRepository
    private lateinit var ledger: RoomGoalLedgerRepository

    @Before fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PockBloomDatabase::class.java).build()
        targets = RoomWeeklyTargetRepository(db)
        ledger = RoomGoalLedgerRepository(db)
    }

    @After fun tearDown() = db.close()

    private val week1 = LocalDate.of(2026, 11, 2)
    private val week2 = LocalDate.of(2026, 11, 9)

    @Test fun weeklyTargetIsStoredPerWeekAndReplacedInPlace() = runTest {
        targets.setTarget(WeeklySavingsTarget(week1, Money(5_000), "RON", 1))
        targets.setTarget(WeeklySavingsTarget(week2, Money(7_000), "RON", 2))
        targets.setTarget(WeeklySavingsTarget(week2, Money(8_000), "RON", 3)) // same week: replaced

        val all = targets.observeAll().first()
        assertEquals(listOf(week1, week2), all.map { it.weekStart })
        assertEquals(Money(8_000), all.last().amount)
        assertEquals(Money(5_000), WeeklyTargetResolver.targetFor(week1, all, "RON"))
        assertEquals(Money(8_000), WeeklyTargetResolver.targetFor(LocalDate.of(2027, 1, 4), all, "RON"))
    }

    @Test fun weeklyTargetOfZeroIsStoredAndMeansNoTarget() = runTest {
        targets.setTarget(WeeklySavingsTarget(week1, Money(5_000), "RON", 1))
        targets.setTarget(WeeklySavingsTarget(week2, Money.ZERO, "RON", 2))
        val all = targets.observeAll().first()
        assertEquals(Money.ZERO, all.last().amount)
        assertNull(WeeklyTargetResolver.targetFor(week2, all, "RON"))
    }

    @Test fun allocationsAreReadWithTheirLocalDate() = runTest {
        val sql = db.openHelper.writableDatabase
        sql.execSQL(
            "INSERT INTO goals (id, title, targetMinor, currencyCode, imagePath, targetDate, firstCompletedAt, sortOrder, createdAt, updatedAt) " +
                "VALUES ('g1', 'Headphones', 20000, 'RON', NULL, NULL, NULL, 0, 0, 0)",
        )
        sql.execSQL(
            "INSERT INTO goal_allocations (id, goalId, kind, amountMinor, currencyCode, occurredAt, occurredDate, reversesAllocationId, note, createdAt) " +
                "VALUES ('a1', 'g1', 'ALLOCATE', 3000, 'RON', 0, '2026-11-10', NULL, NULL, 0)",
        )
        sql.execSQL(
            "INSERT INTO goal_allocations (id, goalId, kind, amountMinor, currencyCode, occurredAt, occurredDate, reversesAllocationId, note, createdAt) " +
                "VALUES ('w1', 'g1', 'WITHDRAW', 500, 'RON', 1, '2026-11-11', NULL, NULL, 0)",
        )

        val rows = ledger.observeAllocations().first()
        assertEquals(listOf("a1", "w1"), rows.map { it.id })
        assertEquals(LocalDate.of(2026, 11, 10), rows.first().occurredDate)
        assertEquals(AllocationKind.WITHDRAW, rows.last().kind)
        assertEquals(Money(-500), rows.last().signedAmount)
        assertEquals(Money(2_500), ledger.observeNetSetAside("RON").first())
    }
}
