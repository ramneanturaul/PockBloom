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
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.pockbloom.app.R
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.feature.calendar.CalendarScreen
import com.pockbloom.app.feature.dashboard.HomeScreen
import com.pockbloom.app.feature.goals.GoalsScreen
import com.pockbloom.app.feature.rewards.RewardsScreen
import com.pockbloom.app.feature.settings.ProfileScreen
import com.pockbloom.app.feature.transactions.AddTransactionScreen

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
                    onClick = { backStack.add(AddTransactionRoute) },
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
            entryProvider = entryProvider {
                entry<HomeRoute> { HomeScreen() }
                entry<CalendarRoute> { CalendarScreen() }
                entry<GoalsRoute> { GoalsScreen() }
                entry<RewardsRoute> { RewardsScreen() }
                entry<ProfileRoute> { ProfileScreen() }
                entry<AddTransactionRoute> { AddTransactionScreen(onClose = { backStack.removeLastOrNull() }) }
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
