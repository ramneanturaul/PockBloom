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
@Serializable data class AddTransactionRoute(
    val transactionId: String? = null,
    val startAsIncome: Boolean = false,
    /** R12.2: prefill from "Can I afford it?"; only for a new expense. */
    val prefillAmount: String = "",
    val prefillDescription: String = "",
) : NavKey
@Serializable data class TransactionDetailsRoute(val transactionId: String) : NavKey
@Serializable data object TransactionListRoute : NavKey
@Serializable data object CategoriesRoute : NavKey
@Serializable data object BudgetRoute : NavKey
@Serializable data object WeeklyTargetRoute : NavKey

/** Create a goal, or edit one when [goalId] is set. */
@Serializable data class GoalEditorRoute(val goalId: String? = null) : NavKey
@Serializable data class GoalDetailsRoute(val goalId: String) : NavKey
/** "Add to goal", or "Take out" when [withdraw]. */
@Serializable data class GoalMoneyRoute(val goalId: String, val withdraw: Boolean = false) : NavKey

/** "Can I afford it?" (R12). */
@Serializable data object AffordabilityRoute : NavKey

/** Settings (M6). */
@Serializable data object CurrencyRoute : NavKey
@Serializable data object PrivacyRoute : NavKey
