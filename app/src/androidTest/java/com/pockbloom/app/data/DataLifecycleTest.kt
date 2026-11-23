package com.pockbloom.app.data

import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pockbloom.app.PockBloomApplication
import com.pockbloom.app.data.export.JsonExporter
import com.pockbloom.app.data.local.PockBloomDatabase
import com.pockbloom.app.domain.calculation.BudgetCalculator
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.usecase.SaveGoalResult
import com.pockbloom.app.domain.validation.GoalInput
import com.pockbloom.app.domain.validation.TransactionInput
import com.pockbloom.app.testing.ResetAppDataRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** R13 on the real app container and real database files: export, demo mode and delete all data. */
@RunWith(AndroidJUnit4::class)
class DataLifecycleTest {

    @get:Rule val reset = ResetAppDataRule()
    private val container get() = reset.container
    private val context get() = ApplicationProvider.getApplicationContext<PockBloomApplication>()

    @After fun tearDown() = runBlocking<Unit> {
        if (container.awaitGraph().isDemo) container.setDemoMode(false)
    }

    private suspend fun addRealData(): String {
        val income = container.categoryRepository.getAll().first { it.name == "Allowance" }.id
        container.saveTransaction(TransactionType.INCOME, TransactionInput("200", income, container.clock.today(), "Real allowance"))
        val goalId = (container.saveGoal(null, GoalInput("Real goal", "100", null), null) as SaveGoalResult.Saved).goalId
        container.goalMoney.allocate(goalId, "40", null)
        container.setMonthlyBudget("300")
        container.userPreferences.setNickname("Ana")
        return goalId
    }

    @Test fun exportContainsExactlyThePersistedRecords() = runBlocking<Unit> {
        val goalId = addRealData()
        val file = File(context.cacheDir, "export-test.json").apply { delete() }
        assertTrue(container.exportTo(Uri.fromFile(file).toString()))

        val export = JsonExporter.decode(file.readText())
        assertFalse(export.isDemoData)
        assertEquals("Ana", export.settings.nickname)
        assertEquals("RON", export.settings.activeCurrency)
        assertEquals(12, export.categories.size)
        assertEquals(listOf(20_000L), export.transactions.map { it.amountMinor })
        assertEquals("Real allowance", export.transactions.single().description)
        assertEquals(listOf(goalId), export.goals.map { it.id })
        assertEquals(listOf(4_000L), export.goalAllocations.map { it.amountMinor })
        assertEquals(listOf(30_000L), export.monthlyBudgets.map { it.amountMinor })
        assertEquals(1, export.activityDays.size)
        assertTrue(export.rewardLedger.any { it.rewardKey == "first_transaction" })
        assertTrue(export.achievements.any { it.badgeId == "DREAMER" })
        file.delete()
    }

    @Test fun demoModeUsesASeparateDatabaseAndLeavesRealDataUntouched() = runBlocking<Unit> {
        addRealData()
        val realTransactions = container.transactionRepository.observeAll().first()
        val realGeneration = container.graph.generation

        container.setDemoMode(true)
        assertTrue(container.graph.isDemo)
        assertNotEquals(realGeneration, container.graph.generation)
        assertTrue(container.userPreferences.preferences.first().demoModeEnabled)
        assertTrue(context.getDatabasePath(PockBloomDatabase.DEMO_FILE_NAME).exists())

        val demoTransactions = container.transactionRepository.observeAll().first()
        assertTrue(demoTransactions.none { it.description == "Real allowance" })
        assertEquals(9, demoTransactions.size)
        val goals = container.observeGoals.board().first()
        assertEquals(3, goals.goals.size)
        // Money is conserved in the sample data too: F + Σ saved = T, and nothing is negative.
        val tracked = BudgetCalculator.trackedBalance(demoTransactions, "RON")
        assertEquals(tracked, goals.freeBalance + goals.totalSaved)
        assertFalse(goals.freeBalance.isNegative)
        assertEquals(4, container.observeRewards().first().streak.current)

        container.setDemoMode(false)
        assertFalse(container.graph.isDemo)
        assertFalse(container.userPreferences.preferences.first().demoModeEnabled)
        assertEquals(realTransactions, container.transactionRepository.observeAll().first())
    }

    @Test fun demoDataIsFreshEachTimeItIsTurnedOn() = runBlocking<Unit> {
        container.setDemoMode(true)
        val income = container.categoryRepository.getAll().first { it.name == "Gifts" }.id
        container.saveTransaction(TransactionType.INCOME, TransactionInput("5", income, container.clock.today(), "demo edit"))
        container.setDemoMode(false)
        container.setDemoMode(true)
        assertTrue(container.transactionRepository.observeAll().first().none { it.description == "demo edit" })
    }

    @Test fun deleteAllDataRemovesDatabasesPreferencesAndPhotos() = runBlocking<Unit> {
        addRealData()
        container.userPreferences.setOnboardingCompleted(true)
        val photos = File(context.filesDir, "goal_images").apply { mkdirs() }
        File(photos, "test.jpg").writeText("x")
        container.setDemoMode(true)
        container.setDemoMode(false)

        container.deleteAllData()

        val prefs = container.userPreferences.preferences.first()
        assertFalse(prefs.onboardingCompleted)
        assertEquals("", prefs.nickname)
        assertFalse(prefs.demoModeEnabled)
        assertFalse(photos.exists())
        assertFalse(container.graph.isDemo)
        assertTrue(container.transactionRepository.observeAll().first().isEmpty())
        assertTrue(container.goalRepository.observeAll().first().isEmpty())
        assertTrue(container.observeRewards().first().rewards.isEmpty())
        assertEquals(Money.ZERO, container.observeDashboard().first().summary.trackedBalance)
        assertEquals(12, container.categoryRepository.getAll().size) // fresh default categories
    }

    /** Regression (found in M6): data saved right after a reset or demo switch must survive later database housekeeping. */
    @Test fun dataSavedRightAfterDeleteAllAndDemoSwitchStaysSaved() = runBlocking<Unit> {
        addRealData()
        container.deleteAllData()
        container.setDemoMode(true)
        container.setDemoMode(false)
        val income = container.categoryRepository.getAll().first { it.name == "Gifts" }.id
        container.saveTransaction(TransactionType.INCOME, TransactionInput("12", income, container.clock.today(), "after reset"))
        kotlinx.coroutines.delay(6_000) // longer than any delayed close in the earlier design
        container.setDemoMode(true)
        container.setDemoMode(false)
        assertEquals(listOf("after reset"), container.transactionRepository.observeAll().first().map { it.description })
    }
}
