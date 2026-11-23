package com.pockbloom.app.core.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import com.pockbloom.app.R

/** The five bottom-bar tabs (product plan §4). */
enum class TopLevelDestination(
    val route: NavKey,
    val tag: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME(HomeRoute, "home", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    CALENDAR(CalendarRoute, "calendar", R.string.nav_calendar, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    GOALS(GoalsRoute, "goals", R.string.nav_goals, Icons.Filled.TrackChanges, Icons.Outlined.TrackChanges),
    REWARDS(RewardsRoute, "rewards", R.string.nav_rewards, Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
    PROFILE(ProfileRoute, "profile", R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person),
}
