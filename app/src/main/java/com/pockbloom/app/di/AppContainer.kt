package com.pockbloom.app.di

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.pockbloom.app.PockBloomApplication
import com.pockbloom.app.core.common.AppClock
import com.pockbloom.app.data.demo.DemoDataSeeder
import com.pockbloom.app.data.export.JsonExporter
import com.pockbloom.app.data.files.FileGoalImageStore
import com.pockbloom.app.data.local.DefaultCategories
import com.pockbloom.app.data.local.PockBloomDatabase
import com.pockbloom.app.data.preferences.UserPreferencesDataSource
import com.pockbloom.app.data.repository.DataStoreUserSettingsRepository
import com.pockbloom.app.data.repository.RoomBudgetRepository
import com.pockbloom.app.data.repository.RoomCategoryRepository
import com.pockbloom.app.data.repository.RoomGamificationRepository
import com.pockbloom.app.data.repository.RoomGoalLedgerRepository
import com.pockbloom.app.data.repository.RoomGoalRepository
import com.pockbloom.app.data.repository.RoomRecordsRepository
import com.pockbloom.app.data.repository.RoomTransactionRepository
import com.pockbloom.app.data.repository.RoomWeeklyTargetRepository
import com.pockbloom.app.domain.repository.BudgetRepository
import com.pockbloom.app.domain.repository.CategoryRepository
import com.pockbloom.app.domain.repository.GamificationRepository
import com.pockbloom.app.domain.repository.GoalLedgerRepository
import com.pockbloom.app.domain.repository.GoalRepository
import com.pockbloom.app.domain.repository.RecordsRepository
import com.pockbloom.app.domain.repository.TransactionRepository
import com.pockbloom.app.domain.repository.UserSettingsRepository
import com.pockbloom.app.domain.repository.WeeklyTargetRepository
import com.pockbloom.app.domain.usecase.ChangeCurrencyUseCase
import com.pockbloom.app.domain.usecase.CheckAffordabilityUseCase
import com.pockbloom.app.domain.usecase.CompleteOnboardingUseCase
import com.pockbloom.app.domain.usecase.DeleteGoalUseCase
import com.pockbloom.app.domain.usecase.GamificationUseCase
import com.pockbloom.app.domain.usecase.GoalMoneyUseCase
import com.pockbloom.app.domain.usecase.ObserveCalendarUseCase
import com.pockbloom.app.domain.usecase.ObserveDashboardUseCase
import com.pockbloom.app.domain.usecase.ObserveGoalsUseCase
import com.pockbloom.app.domain.usecase.ObserveRewardsUseCase
import com.pockbloom.app.domain.usecase.SaveCategoryUseCase
import com.pockbloom.app.domain.usecase.SaveGoalUseCase
import com.pockbloom.app.domain.usecase.SaveTransactionUseCase
import com.pockbloom.app.domain.usecase.SetMonthlyBudgetUseCase
import com.pockbloom.app.domain.usecase.SetWeeklyTargetUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Everything that reads or writes one database file. A new graph is built when the app switches between
 * the real and the demo database (R13.3) or after "Delete all data" (R13.1), so the two never mix.
 */
class DataGraph(
    val database: PockBloomDatabase,
    val isDemo: Boolean,
    /** Increases with every new graph; the UI starts fresh (new screens and ViewModels) when it changes. */
    val generation: Int,
    clock: AppClock,
    userSettingsRepository: UserSettingsRepository,
    goalImageStore: FileGoalImageStore,
) {
    val transactionRepository: TransactionRepository = RoomTransactionRepository(database)
    val categoryRepository: CategoryRepository = RoomCategoryRepository(database, clock.clock)
    val budgetRepository: BudgetRepository = RoomBudgetRepository(database)
    val goalLedgerRepository: GoalLedgerRepository = RoomGoalLedgerRepository(database)
    val goalRepository: GoalRepository = RoomGoalRepository(database)
    val weeklyTargetRepository: WeeklyTargetRepository = RoomWeeklyTargetRepository(database)
    val gamificationRepository: GamificationRepository = RoomGamificationRepository(database)
    val recordsRepository: RecordsRepository = RoomRecordsRepository(database)

    /** Streaks, coins and badges (R10); also the hook financial use cases call after a write. */
    val gamification = GamificationUseCase(gamificationRepository, weeklyTargetRepository, goalLedgerRepository, userSettingsRepository, clock.clock)
    val observeRewards = ObserveRewardsUseCase(gamificationRepository, clock.clock)
    val saveTransaction = SaveTransactionUseCase(transactionRepository, categoryRepository, userSettingsRepository, clock.clock, progress = gamification)
    val saveCategory = SaveCategoryUseCase(categoryRepository, clock.clock)
    val setMonthlyBudget = SetMonthlyBudgetUseCase(budgetRepository, userSettingsRepository, clock.clock)
    val observeGoals = ObserveGoalsUseCase(goalRepository, goalLedgerRepository, transactionRepository, userSettingsRepository)
    val saveGoal = SaveGoalUseCase(goalRepository, goalLedgerRepository, goalImageStore, userSettingsRepository, clock.clock, progress = gamification)
    val goalMoney = GoalMoneyUseCase(goalRepository, userSettingsRepository, clock.clock, progress = gamification)
    val deleteGoal = DeleteGoalUseCase(goalRepository, goalImageStore)
    val setWeeklyTarget = SetWeeklyTargetUseCase(weeklyTargetRepository, userSettingsRepository, clock.clock, progress = gamification)
    val observeCalendar = ObserveCalendarUseCase(
        transactionRepository, categoryRepository, budgetRepository,
        goalLedgerRepository, weeklyTargetRepository, userSettingsRepository, clock.clock,
    )
    val observeDashboard = ObserveDashboardUseCase(
        transactionRepository, categoryRepository, budgetRepository,
        goalLedgerRepository, goalRepository, userSettingsRepository, clock.clock,
    )
    val checkAffordability = CheckAffordabilityUseCase(observeDashboard, weeklyTargetRepository, goalLedgerRepository, clock.clock)
    val changeCurrency = ChangeCurrencyUseCase(recordsRepository, userSettingsRepository)
    val completeOnboarding = CompleteOnboardingUseCase(
        userSettingsRepository, setMonthlyBudget, transactionRepository, categoryRepository, saveGoal, clock.clock,
    )
}

/**
 * Manual dependency wiring (DECISIONS D5.2). Created once by [PockBloomApplication].
 *
 * Preferences, the clock and goal images live as long as the app. The database-backed [DataGraph] is chosen
 * by [start] (real or demo file, depending on the saved demo switch) and replaced by [setDemoMode] and
 * [deleteAllData]. The property getters below always point to the current graph.
 */
class AppContainer(private val context: Context) {
    val clock: AppClock = AppClock()
    val userPreferences: UserPreferencesDataSource by lazy { UserPreferencesDataSource(context) }
    val userSettingsRepository: UserSettingsRepository by lazy { DataStoreUserSettingsRepository(userPreferences) }
    val goalImageStore: FileGoalImageStore by lazy { FileGoalImageStore(context) }
    val exporter: JsonExporter by lazy { JsonExporter(context.contentResolver) }

    private val switchLock = Mutex()
    private val _session = MutableStateFlow<DataGraph?>(null)

    /**
     * Each database file is opened once and stays open for the life of the process (DECISIONS D12.2). Closing or
     * deleting a file while another connection still uses it could make SQLite remove the newer file's journal.
     */
    private val realDatabase by lazy { PockBloomDatabase.build(context, PockBloomDatabase.FILE_NAME) }
    private val demoDatabase by lazy { PockBloomDatabase.build(context, PockBloomDatabase.DEMO_FILE_NAME) }
    private var demoOpened = false

    /** The open database graph; null until [start] has finished. */
    val session: StateFlow<DataGraph?> = _session.asStateFlow()

    /** The current graph. Only call after start-up (the UI waits for [session]). */
    val graph: DataGraph get() = checkNotNull(_session.value) { "AppContainer.start() has not finished yet" }

    suspend fun awaitGraph(): DataGraph = _session.filterNotNull().first()

    /** Opens the database chosen by the saved demo switch and seeds the default categories. Safe to call twice. */
    suspend fun start() = switchLock.withLock {
        if (_session.value != null) return@withLock
        val demo = userPreferences.preferences.first().demoModeEnabled
        _session.value = graphFor(demo, generation = 1)
    }

    /**
     * R13.3: switches to the separate demo database, refilled with fresh sample data every time it is turned on,
     * or back to the real one, which demo mode never touches. Turning it off empties the demo database.
     */
    suspend fun setDemoMode(enabled: Boolean) = switchLock.withLock {
        val generation = (_session.value?.generation ?: 0) + 1
        val next = if (enabled) {
            emptyDemo()
            graphFor(demo = true, generation).also { DemoDataSeeder(it, clock, userSettingsRepository).seed() }
        } else {
            graphFor(demo = false, generation)
        }
        userPreferences.setDemoModeEnabled(enabled)
        _session.value = next
        if (!enabled) emptyDemo()
    }

    /**
     * R13.1: empties both databases (Room also compacts the file, so deleted rows don't linger), removes every
     * stored goal image and all preferences. The app then starts again at onboarding.
     */
    suspend fun deleteAllData() = switchLock.withLock {
        withContext(Dispatchers.IO) {
            realDatabase.clearAllTables()
            emptyDemo()
            goalImageStore.deleteAll()
        }
        val next = graphFor(demo = false, generation = (_session.value?.generation ?: 0) + 1)
        userPreferences.clear()
        _session.value = next
    }

    /** R13.2: writes every record of the current database to the document at [uri]. */
    suspend fun exportTo(uri: String): Boolean {
        val g = awaitGraph()
        val export = exporter.build(g.database, userPreferences.preferences.first(), g.isDemo, clock.nowMillis())
        return exporter.writeTo(uri, export)
    }

    private suspend fun emptyDemo() = withContext(Dispatchers.IO) {
        if (demoOpened) demoDatabase.clearAllTables() else context.deleteDatabase(PockBloomDatabase.DEMO_FILE_NAME)
    }

    /** A new graph (and generation) over the real or demo database, with the default categories present. */
    private suspend fun graphFor(demo: Boolean, generation: Int): DataGraph = withContext(Dispatchers.IO) {
        val db = if (demo) demoDatabase.also { demoOpened = true } else realDatabase
        DefaultCategories.seedIfEmpty(db.categoryDao(), clock.nowMillis())
        DataGraph(db, demo, generation, clock, userSettingsRepository, goalImageStore)
    }

    // Shortcuts to the current graph, so screens and tests keep using `container.xyz`.
    val database get() = graph.database
    val transactionRepository get() = graph.transactionRepository
    val categoryRepository get() = graph.categoryRepository
    val budgetRepository get() = graph.budgetRepository
    val goalLedgerRepository get() = graph.goalLedgerRepository
    val goalRepository get() = graph.goalRepository
    val weeklyTargetRepository get() = graph.weeklyTargetRepository
    val gamificationRepository get() = graph.gamificationRepository
    val recordsRepository get() = graph.recordsRepository
    val gamification get() = graph.gamification
    val observeRewards get() = graph.observeRewards
    val saveTransaction get() = graph.saveTransaction
    val saveCategory get() = graph.saveCategory
    val setMonthlyBudget get() = graph.setMonthlyBudget
    val observeGoals get() = graph.observeGoals
    val saveGoal get() = graph.saveGoal
    val goalMoney get() = graph.goalMoney
    val deleteGoal get() = graph.deleteGoal
    val setWeeklyTarget get() = graph.setWeeklyTarget
    val observeCalendar get() = graph.observeCalendar
    val observeDashboard get() = graph.observeDashboard
    val checkAffordability get() = graph.checkAffordability
    val changeCurrency get() = graph.changeCurrency
    val completeOnboarding get() = graph.completeOnboarding

}

/** The app-wide container, for creating ViewModels in navigation entries. */
@Composable
fun appContainer(): AppContainer = (LocalContext.current.applicationContext as PockBloomApplication).container
