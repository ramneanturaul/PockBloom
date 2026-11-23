package com.pockbloom.app.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Navigation 3 keys. Each screen is identified by a serializable key on the back stack. */
@Serializable data object HomeRoute : NavKey
@Serializable data object CalendarRoute : NavKey
@Serializable data object GoalsRoute : NavKey
@Serializable data object RewardsRoute : NavKey
@Serializable data object ProfileRoute : NavKey
@Serializable data object AddTransactionRoute : NavKey
