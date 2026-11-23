package com.pockbloom.app.domain.usecase

import com.pockbloom.app.domain.calculation.BudgetCalculator
import com.pockbloom.app.domain.calculation.MonthSummary
import com.pockbloom.app.domain.model.SystemCategories
import com.pockbloom.app.domain.model.TransactionWithCategory
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.repository.BudgetRepository
import com.pockbloom.app.domain.repository.CategoryRepository
import com.pockbloom.app.domain.repository.GoalLedgerRepository
import com.pockbloom.app.domain.repository.TransactionRepository
import com.pockbloom.app.domain.repository.UserSettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import java.time.Clock
import java.time.LocalDate

data class Dashboard(
    val currency: SupportedCurrency,
    val summary: MonthSummary,
    val recent: List<TransactionWithCategory>,
    val hasAnyTransaction: Boolean,
)

/** Everything the dashboard shows, recalculated from persisted records on every change (core invariant). */
class ObserveDashboardUseCase(
    private val transactions: TransactionRepository,
    private val categories: CategoryRepository,
    private val budgets: BudgetRepository,
    private val goalLedger: GoalLedgerRepository,
    private val settings: UserSettingsRepository,
    private val clock: Clock,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(recentCount: Int = 5): Flow<Dashboard> =
        settings.settings.flatMapLatest { userSettings ->
            val currency = userSettings.activeCurrency
            combine(
                transactions.observeAll(),
                categories.observeAll(),
                budgets.observeAll(),
                goalLedger.observeNetSetAside(currency.code),
            ) { allTransactions, allCategories, allBudgets, setAside ->
                val byId = allCategories.associateBy { it.id }
                Dashboard(
                    currency = currency,
                    summary = BudgetCalculator.summarize(
                        today = LocalDate.now(clock),
                        transactions = allTransactions,
                        budgets = allBudgets,
                        activeCurrency = currency.code,
                        netSetAside = setAside,
                        startingBalanceCategoryId = allCategories
                            .firstOrNull { it.systemKey == SystemCategories.STARTING_BALANCE }?.id,
                    ),
                    recent = allTransactions.take(recentCount).map { TransactionWithCategory(it, byId[it.categoryId]) },
                    hasAnyTransaction = allTransactions.isNotEmpty(),
                )
            }
        }
}
