package com.pockbloom.app.data.export

import android.content.ContentResolver
import androidx.core.net.toUri
import com.pockbloom.app.data.local.PockBloomDatabase
import com.pockbloom.app.data.preferences.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * R13.2: a JSON file with exactly the persisted records, no derived totals (no balances, no streak length,
 * no coin total). Amounts stay in integer minor units with their currency code, dates as ISO text.
 */
@Serializable
data class PockBloomExport(
    val format: String = FORMAT,
    val formatVersion: Int = FORMAT_VERSION,
    val exportedAt: Long,
    val isDemoData: Boolean,
    val settings: ExportSettings,
    val categories: List<ExportCategory>,
    val transactions: List<ExportTransaction>,
    val monthlyBudgets: List<ExportMonthlyBudget>,
    val weeklySavingsTargets: List<ExportWeeklyTarget>,
    val goals: List<ExportGoal>,
    val goalAllocations: List<ExportAllocation>,
    val activityDays: List<ExportActivityDay>,
    val rewardLedger: List<ExportReward>,
    val achievements: List<ExportAchievement>,
) {
    companion object {
        const val FORMAT = "pockbloom-export"
        const val FORMAT_VERSION = 1
    }
}

@Serializable data class ExportSettings(val nickname: String, val activeCurrency: String)

@Serializable
data class ExportCategory(
    val id: Long, val type: String, val name: String, val emoji: String, val systemKey: String?,
    val isArchived: Boolean, val sortOrder: Int, val createdAt: Long, val updatedAt: Long,
)

@Serializable
data class ExportTransaction(
    val id: String, val type: String, val amountMinor: Long, val currencyCode: String, val categoryId: Long,
    val occurredAt: Long, val occurredDate: String, val description: String?, val createdAt: Long, val updatedAt: Long,
)

@Serializable data class ExportMonthlyBudget(val yearMonth: String, val amountMinor: Long, val currencyCode: String, val updatedAt: Long)

@Serializable data class ExportWeeklyTarget(val weekStart: String, val amountMinor: Long, val currencyCode: String, val updatedAt: Long)

/** `imagePath` is the app-internal file name only; the photo itself is not included. */
@Serializable
data class ExportGoal(
    val id: String, val title: String, val targetMinor: Long, val currencyCode: String, val imagePath: String?,
    val targetDate: String?, val firstCompletedAt: Long?, val sortOrder: Int, val createdAt: Long, val updatedAt: Long,
)

@Serializable
data class ExportAllocation(
    val id: String, val goalId: String, val kind: String, val amountMinor: Long, val currencyCode: String,
    val occurredAt: Long, val occurredDate: String, val reversesAllocationId: String?, val note: String?, val createdAt: Long,
)

@Serializable data class ExportActivityDay(val date: String, val firstActivityType: String, val createdAt: Long)

@Serializable data class ExportReward(val rewardKey: String, val coins: Int, val earnedAt: Long)

@Serializable data class ExportAchievement(val badgeId: String, val earnedAt: Long)

class JsonExporter(private val contentResolver: ContentResolver) {

    /** Reads every table of [db] and builds the export. */
    suspend fun build(db: PockBloomDatabase, prefs: UserPreferences, isDemo: Boolean, now: Long): PockBloomExport {
        val dao = db.recordsDao()
        return PockBloomExport(
            exportedAt = now,
            isDemoData = isDemo,
            settings = ExportSettings(prefs.nickname, prefs.activeCurrency.code),
            categories = dao.categories().map {
                ExportCategory(it.id, it.type.name, it.name, it.emoji, it.systemKey, it.isArchived, it.sortOrder, it.createdAt, it.updatedAt)
            },
            transactions = dao.transactions().map {
                ExportTransaction(
                    it.id, it.type.name, it.amountMinor, it.currencyCode, it.categoryId,
                    it.occurredAt, it.occurredDate.toString(), it.description, it.createdAt, it.updatedAt,
                )
            },
            monthlyBudgets = dao.monthlyBudgets().map { ExportMonthlyBudget(it.yearMonth.toString(), it.amountMinor, it.currencyCode, it.updatedAt) },
            weeklySavingsTargets = dao.weeklyTargets().map { ExportWeeklyTarget(it.weekStart.toString(), it.amountMinor, it.currencyCode, it.updatedAt) },
            goals = dao.goals().map {
                ExportGoal(
                    it.id, it.title, it.targetMinor, it.currencyCode, it.imagePath, it.targetDate?.toString(),
                    it.firstCompletedAt, it.sortOrder, it.createdAt, it.updatedAt,
                )
            },
            goalAllocations = dao.allocations().map {
                ExportAllocation(
                    it.id, it.goalId, it.kind.name, it.amountMinor, it.currencyCode, it.occurredAt,
                    it.occurredDate.toString(), it.reversesAllocationId, it.note, it.createdAt,
                )
            },
            activityDays = dao.activityDays().map { ExportActivityDay(it.date.toString(), it.firstActivityType.name, it.createdAt) },
            rewardLedger = dao.rewards().map { ExportReward(it.rewardKey, it.coins, it.earnedAt) },
            achievements = dao.achievements().map { ExportAchievement(it.badgeId, it.earnedAt) },
        )
    }

    /** Writes the export to a document the user picked with Android's file picker (no storage permission). */
    suspend fun writeTo(uri: String, export: PockBloomExport): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            contentResolver.openOutputStream(uri.toUri(), "wt")?.use { it.write(encode(export).toByteArray(Charsets.UTF_8)) }
                ?: error("No output stream")
        }.isSuccess
    }

    companion object {
        private val json = Json { prettyPrint = true; encodeDefaults = true }

        fun encode(export: PockBloomExport): String = json.encodeToString(PockBloomExport.serializer(), export)
        fun decode(text: String): PockBloomExport = json.decodeFromString(PockBloomExport.serializer(), text)

        /** Suggested file name, e.g. `pockbloom-export-2026-11-23.json`. */
        fun fileName(date: java.time.LocalDate): String = "pockbloom-export-$date.json"
    }
}
