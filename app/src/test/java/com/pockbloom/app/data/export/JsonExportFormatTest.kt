package com.pockbloom.app.data.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** R13.2: the export format itself (the database read is tested on the emulator). */
class JsonExportFormatTest {

    private val sample = PockBloomExport(
        exportedAt = 1_000,
        isDemoData = false,
        settings = ExportSettings("Ana", "RON"),
        categories = listOf(ExportCategory(1, "EXPENSE", "Food", "🍔", "food", false, 0, 1, 1)),
        transactions = listOf(ExportTransaction("t1", "EXPENSE", 1_250, "RON", 1, 5, "2026-11-12", "Lunch \"special\"", 5, 5)),
        monthlyBudgets = listOf(ExportMonthlyBudget("2026-11", 50_000, "RON", 1)),
        weeklySavingsTargets = listOf(ExportWeeklyTarget("2026-11-09", 7_000, "RON", 1)),
        goals = listOf(ExportGoal("g1", "Bike", 40_000, "RON", null, null, null, 0, 1, 1)),
        goalAllocations = listOf(ExportAllocation("a1", "g1", "ALLOCATE", 10_000, "RON", 6, "2026-11-12", null, null, 6)),
        activityDays = listOf(ExportActivityDay("2026-11-12", "TRANSACTION", 5)),
        rewardLedger = listOf(ExportReward("daily:2026-11-12", 5, 5)),
        achievements = listOf(ExportAchievement("FIRST_STEP", 5)),
    )

    @Test fun `encodes and decodes every record unchanged`() {
        assertEquals(sample, JsonExporter.decode(JsonExporter.encode(sample)))
    }

    @Test fun `amounts stay integer minor units and the format is labelled`() {
        val text = JsonExporter.encode(sample)
        assertTrue(text.contains("\"amountMinor\": 1250"))
        assertTrue(text.contains("\"format\": \"pockbloom-export\""))
        assertTrue(text.contains("\"formatVersion\": 1"))
        assertFalse(text.contains("12.5")) // no floating-point money
    }

    @Test fun `no derived totals are exported`() {
        val text = JsonExporter.encode(sample).lowercase()
        listOf("balance\"", "total", "streak\"", "saved\"", "coinsum", "available").forEach {
            assertFalse("unexpected derived field $it", text.contains(it))
        }
    }

    @Test fun `suggested file name contains the date`() {
        assertEquals("pockbloom-export-2026-11-23.json", JsonExporter.fileName(LocalDate.of(2026, 11, 23)))
    }
}
