package com.pockbloom.app.core.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.pockbloom.app.R
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.feature.calendar.CalendarScreen
import com.pockbloom.app.feature.calendar.WeeklyTargetScreen
import com.pockbloom.app.feature.dashboard.HomeScreen
import com.pockbloom.app.feature.goals.GoalDetailsScreen
import com.pockbloom.app.feature.goals.GoalEditorScreen
import com.pockbloom.app.feature.goals.GoalMoneyScreen
import com.pockbloom.app.feature.goals.GoalsScreen
import com.pockbloom.app.feature.rewards.RewardsScreen
import com.pockbloom.app.feature.settings.CurrencyScreen
import com.pockbloom.app.feature.settings.PrivacyScreen
import com.pockbloom.app.feature.settings.ProfileScreen
import com.pockbloom.app.feature.budget.AffordabilityScreen
import com.pockbloom.app.feature.budget.BudgetScreen
import com.pockbloom.app.feature.transactions.AddEditTransactionScreen
import com.pockbloom.app.feature.transactions.CategoriesScreen
import com.pockbloom.app.feature.transactions.TransactionDetailsScreen
import com.pockbloom.app.feature.transactions.TransactionListScreen

/** App shell: bottom bar, quick-add button and the Navigation 3 host. */
@Composable
fun PockBloomApp() {
    val backStack = rememberNavBackStack(HomeRoute)
    val current = backStack.lastOrNull()
    val selectedTab = TopLevelDestination.entries.firstOrNull { it.route == current }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (selectedTab != null) {
                PockBottomBar(selected = selectedTab, onSelect = { backStack.navigateToTab(it) })
            }
        },
        floatingActionButton = {
            if (selectedTab != null) {
                FloatingActionButton(
                    onClick = { backStack.add(AddTransactionRoute()) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.testTag(TestTags.QUICK_ADD),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.action_add_transaction))
                }
            }
        },
    ) { innerPadding ->
        NavDisplay(
            backStack = backStack,
            modifier = Modifier.padding(innerPadding),
            onBack = { backStack.removeLastOrNull() },
            // Each entry gets its own saved state and ViewModels, cleared when it leaves the back stack.
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                val back: () -> Unit = { backStack.removeLastOrNull() }
                entry<HomeRoute> {
                    HomeScreen(
                        onSetBudget = { backStack.add(BudgetRoute) },
                        onAddIncome = { backStack.add(AddTransactionRoute(startAsIncome = true)) },
                        onOpenTransaction = { backStack.add(TransactionDetailsRoute(it)) },
                        onSeeAll = { backStack.add(TransactionListRoute) },
                        onOpenGoal = { backStack.add(GoalDetailsRoute(it)) },
                        onCreateGoal = { backStack.add(GoalEditorRoute()) },
                        onSeeGoals = { backStack.navigateToTab(TopLevelDestination.GOALS) },
                        onCanIAffordIt = { backStack.add(AffordabilityRoute) },
                    )
                }
                entry<CalendarRoute> {
                    CalendarScreen(
                        onOpenTransaction = { backStack.add(TransactionDetailsRoute(it)) },
                        onEditWeeklyTarget = { backStack.add(WeeklyTargetRoute) },
                    )
                }
                entry<GoalsRoute> {
                    GoalsScreen(
                        onCreateGoal = { backStack.add(GoalEditorRoute()) },
                        onOpenGoal = { backStack.add(GoalDetailsRoute(it)) },
                    )
                }
                entry<RewardsRoute> { RewardsScreen() }
                entry<ProfileRoute> {
                    ProfileScreen(
                        onBudget = { backStack.add(BudgetRoute) },
                        onCategories = { backStack.add(CategoriesRoute) },
                        onTransactions = { backStack.add(TransactionListRoute) },
                        onCurrency = { backStack.add(CurrencyRoute) },
                        onPrivacy = { backStack.add(PrivacyRoute) },
                    )
                }
                entry<AddTransactionRoute> { key ->
                    AddEditTransactionScreen(
                        transactionId = key.transactionId,
                        startAsIncome = key.startAsIncome,
                        prefillAmount = key.prefillAmount,
                        prefillDescription = key.prefillDescription,
                        onClose = back,
                    )
                }
                entry<AffordabilityRoute> {
                    AffordabilityScreen(
                        onRecordExpense = { amount, description ->
                            // Replace the check with the form, so saving returns to Home.
                            backStack.removeLastOrNull()
                            backStack.add(AddTransactionRoute(prefillAmount = amount, prefillDescription = description))
                        },
                        onClose = back,
                    )
                }
                entry<TransactionDetailsRoute> { key ->
                    TransactionDetailsScreen(
                        transactionId = key.transactionId,
                        onEdit = { backStack.add(AddTransactionRoute(it)) },
                        onClose = back,
                    )
                }
                entry<TransactionListRoute> { TransactionListScreen(onOpen = { backStack.add(TransactionDetailsRoute(it)) }, onClose = back) }
                entry<CategoriesRoute> { CategoriesScreen(onClose = back) }
                entry<BudgetRoute> { BudgetScreen(onClose = back) }
                entry<CurrencyRoute> { CurrencyScreen(onClose = back) }
                entry<PrivacyRoute> { PrivacyScreen(onClose = back) }
                entry<WeeklyTargetRoute> { WeeklyTargetScreen(onClose = back) }
                entry<GoalEditorRoute> { key ->
                    GoalEditorScreen(
                        goalId = key.goalId,
                        onSaved = { id ->
                            backStack.removeLastOrNull()
                            // A new goal opens its details; an edited one returns to them.
                            if (key.goalId == null) backStack.add(GoalDetailsRoute(id))
                        },
                        onClose = back,
                    )
                }
                entry<GoalDetailsRoute> { key ->
                    GoalDetailsScreen(
                        goalId = key.goalId,
                        onAddMoney = { backStack.add(GoalMoneyRoute(key.goalId)) },
                        onTakeOut = { backStack.add(GoalMoneyRoute(key.goalId, withdraw = true)) },
                        onEdit = { backStack.add(GoalEditorRoute(key.goalId)) },
                        onClose = back,
                    )
                }
                entry<GoalMoneyRoute> { key -> GoalMoneyScreen(goalId = key.goalId, withdraw = key.withdraw, onClose = back) }
            },
        )
    }
}

/**
 * Tabs keep Home as the root: Home → Calendar → back returns to Home, and back on Home leaves the app.
 */
private fun NavBackStack<NavKey>.navigateToTab(destination: TopLevelDestination) {
    if (lastOrNull() == destination.route) return
    clear()
    add(HomeRoute)
    if (destination.route != HomeRoute) add(destination.route)
}
