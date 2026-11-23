package com.pockbloom.app.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Navigation 3 keys. Each screen is identified by a serializable key on the back stack. */
@Serializable data object HomeRoute : NavKey
@Serializable data object CalendarRoute : NavKey
@Serializable data object GoalsRoute : NavKey
@Serializable data object RewardsRoute : NavKey
@Serializable data object ProfileRoute : NavKey

/** Add a new transaction (as income when [startAsIncome]), or edit one when [transactionId] is set. */
@Serializable data class AddTransactionRoute(val transactionId: String? = null, val startAsIncome: Boolean = false) : NavKey
@Serializable data class TransactionDetailsRoute(val transactionId: String) : NavKey
@Serializable data object TransactionListRoute : NavKey
@Serializable data object CategoriesRoute : NavKey
@Serializable data object BudgetRoute : NavKey
@Serializable data object WeeklyTargetRoute : NavKey
