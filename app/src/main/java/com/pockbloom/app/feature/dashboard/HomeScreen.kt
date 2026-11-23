package com.pockbloom.app.feature.dashboard

import com.pockbloom.app.core.designsystem.component.PockTextButton
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pockbloom.app.R
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.core.designsystem.PockColors
import com.pockbloom.app.core.designsystem.PockSpacing
import com.pockbloom.app.core.designsystem.component.DemoModeBanner
import com.pockbloom.app.core.designsystem.component.EmptyState
import com.pockbloom.app.core.designsystem.component.ErrorState
import com.pockbloom.app.core.designsystem.component.LoadingState
import com.pockbloom.app.core.designsystem.component.PockCard
import com.pockbloom.app.core.designsystem.component.PockPrimaryButton
import com.pockbloom.app.core.designsystem.component.PockProgressBar
import com.pockbloom.app.core.designsystem.component.PockSaveButton
import com.pockbloom.app.core.designsystem.component.PockSecondaryButton
import com.pockbloom.app.core.util.MoneyFormatter
import com.pockbloom.app.di.appContainer
import com.pockbloom.app.domain.calculation.MonthSummary
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.usecase.Dashboard
import com.pockbloom.app.feature.goals.GoalImage
import com.pockbloom.app.feature.rewards.RewardsUiState
import com.pockbloom.app.feature.rewards.RewardsViewModel
import com.pockbloom.app.feature.rewards.StreakCard
import com.pockbloom.app.feature.goals.goalProgressText
import com.pockbloom.app.feature.transactions.TransactionRow

/** Dashboard (FINANCIAL_RULES R6). Every number comes from [MonthSummary], derived from persisted records. */
@Composable
fun HomeScreen(
    onSetBudget: () -> Unit,
    onAddIncome: () -> Unit,
    onOpenTransaction: (String) -> Unit,
    onSeeAll: () -> Unit,
    onOpenGoal: (String) -> Unit,
    onCreateGoal: () -> Unit,
    onSeeGoals: () -> Unit,
    onCanIAffordIt: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container = appContainer()
    val viewModel: HomeViewModel = viewModel { HomeViewModel(container.observeDashboard) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // The streak card shares the Rewards logic (R10): current streak plus the daily check-in.
    val rewardsViewModel: RewardsViewModel = viewModel { RewardsViewModel(container.observeRewards, container.gamification) }
    val rewards by rewardsViewModel.uiState.collectAsStateWithLifecycle()
    val checkIn by rewardsViewModel.checkIn.collectAsStateWithLifecycle()
    val settings by container.userSettingsRepository.settings.collectAsStateWithLifecycle(initialValue = null)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PockSpacing.screenHorizontal, vertical = PockSpacing.md)
            .testTag(TestTags.screen("home")),
        verticalArrangement = Arrangement.spacedBy(PockSpacing.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            val nickname = settings?.nickname.orEmpty()
            Text(
                if (nickname.isEmpty()) stringResource(R.string.home_greeting) else stringResource(R.string.home_greeting_name, nickname),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Image(
                painter = painterResource(R.drawable.pockbloom_logo),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.widthIn(max = 130.dp),
            )
        }
        if (settings?.demoModeEnabled == true) DemoModeBanner()
        when (val s = state) {
            HomeUiState.Loading -> LoadingState(Modifier.height(240.dp))
            HomeUiState.Error -> ErrorState(stringResource(R.string.state_error_message), onRetry = viewModel::retry)
            is HomeUiState.Content -> DashboardContent(
                dashboard = s.dashboard,
                onSetBudget = onSetBudget,
                onAddIncome = onAddIncome,
                onOpenTransaction = onOpenTransaction,
                onSeeAll = onSeeAll,
                onOpenGoal = onOpenGoal,
                onCreateGoal = onCreateGoal,
                onSeeGoals = onSeeGoals,
                onCanIAffordIt = onCanIAffordIt,
                streakCard = {
                    // Gamification is optional on Home: if it can't load, the money figures still show.
                    (rewards as? RewardsUiState.Content)?.let { StreakCard(it.overview.streak, checkIn, rewardsViewModel::checkIn) }
                },
            )
        }
    }
}

@Composable
private fun DashboardContent(
    dashboard: Dashboard,
    onSetBudget: () -> Unit,
    onAddIncome: () -> Unit,
    onOpenTransaction: (String) -> Unit,
    onSeeAll: () -> Unit,
    onOpenGoal: (String) -> Unit,
    onCreateGoal: () -> Unit,
    onSeeGoals: () -> Unit,
    onCanIAffordIt: () -> Unit,
    streakCard: @Composable () -> Unit,
) {
    val summary = dashboard.summary
    val currency = dashboard.currency
    if (summary.hasBudget) BudgetCard(summary, currency, onAddIncome) else SetBudgetCard(onSetBudget)

    Row(horizontalArrangement = Arrangement.spacedBy(PockSpacing.md), modifier = Modifier.fillMaxWidth()) {
        StatCard(stringResource(R.string.home_income_month), money(summary.incomeThisMonth, currency), "income_month", Modifier.weight(1f))
        StatCard(stringResource(R.string.home_expenses_month), money(summary.expensesThisMonth, currency), "expenses_month", Modifier.weight(1f))
    }

    streakCard()

    PockCard(Modifier.fillMaxWidth().testTag("afford_card")) {
        Text(stringResource(R.string.afford_title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
        Text(stringResource(R.string.afford_entry_message), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(PockSpacing.sm))
        PockSecondaryButton(
            text = stringResource(R.string.afford_title),
            onClick = onCanIAffordIt,
            modifier = Modifier.fillMaxWidth().testTag("afford_open"),
        )
    }

    PockCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.home_tracked_balance), style = MaterialTheme.typography.titleSmall)
        Text(
            money(summary.trackedBalance, currency),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.testTag("tracked_balance"),
        )
        Text(
            stringResource(R.string.home_tracked_balance_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            stringResource(R.string.home_free_balance, money(summary.freeBalance, currency)),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.testTag("free_balance"),
        )
        if (summary.isFreeBalanceNegative) {
            Spacer(Modifier.height(PockSpacing.sm))
            IconLine(Icons.Outlined.Info, stringResource(R.string.home_negative_balance_hint), tag = "negative_balance_hint")
        }
    }

    GoalsCard(dashboard, onOpenGoal, onCreateGoal, onSeeGoals)

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.home_recent),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (dashboard.hasAnyTransaction) {
            PockTextButton(onClick = onSeeAll, modifier = Modifier.testTag("see_all_transactions")) {
                Text(stringResource(R.string.action_see_all))
            }
        }
    }
    if (dashboard.recent.isEmpty()) {
        PockCard(Modifier.fillMaxWidth(), containerColor = PockColors.MintSoft) {
            EmptyState(
                emoji = "🌱",
                title = stringResource(R.string.home_no_transactions_title),
                message = stringResource(R.string.home_no_transactions_message),
            )
        }
    } else {
        PockCard(Modifier.fillMaxWidth()) {
            dashboard.recent.forEach { item ->
                TransactionRow(item, currency.code, onClick = { onOpenTransaction(item.transaction.id) })
            }
        }
    }
    Spacer(Modifier.height(72.dp)) // room for the + button
}

@Composable
private fun BudgetCard(summary: MonthSummary, currency: SupportedCurrency, onAddIncome: () -> Unit) {
    val budget = checkNotNull(summary.budget)
    PockCard(Modifier.fillMaxWidth().testTag("budget_card"), containerColor = PockColors.LilacSoft) {
        Text(stringResource(R.string.home_available_to_spend), style = MaterialTheme.typography.titleSmall)
        Text(
            money(summary.availableToSpend ?: Money.ZERO, currency),
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier.testTag("available_to_spend"),
        )
        summary.dailyGuide?.takeIf { it.isPositive }?.let {
            Text(
                stringResource(R.string.home_daily_guide, money(it, currency)),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("daily_guide"),
            )
        }
        if (summary.isLimitedByLoggedMoney) {
            // R6.11: explain why S is 0 while the plan still has room.
            Spacer(Modifier.height(PockSpacing.sm))
            IconLine(Icons.Outlined.Info, stringResource(R.string.home_log_income_hint), tag = "log_income_hint")
            Spacer(Modifier.height(PockSpacing.sm))
            PockSaveButton(
                text = stringResource(R.string.home_log_income_action),
                onClick = onAddIncome,
                modifier = Modifier.fillMaxWidth().testTag("log_income_button"),
            )
        }
        Spacer(Modifier.height(PockSpacing.md))
        PockProgressBar(
            percent = summary.budgetUsedPercent ?: 0,
            label = stringResource(R.string.home_budget_label),
            valueText = stringResource(R.string.home_budget_spent, money(summary.expensesThisMonth, currency), money(budget, currency)),
            modifier = Modifier.testTag("budget_progress"),
        )
        Spacer(Modifier.height(PockSpacing.md))
        val remaining = summary.remaining ?: Money.ZERO
        if (summary.isOverBudget) {
            // R6.9: coral accent plus icon and text, never color alone.
            PockCard(Modifier.fillMaxWidth(), containerColor = PockColors.CoralSoft) {
                IconLine(
                    Icons.Outlined.TrendingUp,
                    stringResource(R.string.home_over_budget_by, money(-remaining, currency)),
                    tag = "over_budget",
                    iconDescription = stringResource(R.string.home_status_icon_over),
                )
                Text(stringResource(R.string.home_over_budget_message), style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            IconLine(
                Icons.Outlined.CheckCircle,
                stringResource(R.string.home_remaining, money(remaining, currency)),
                tag = "remaining_budget",
                iconDescription = stringResource(R.string.home_status_icon_ok),
            )
            Text(stringResource(R.string.home_on_track), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Savings progress and the highlighted goal (MASTER_PROMPT dashboard, R7.7). */
@Composable
private fun GoalsCard(dashboard: Dashboard, onOpenGoal: (String) -> Unit, onCreateGoal: () -> Unit, onSeeGoals: () -> Unit) {
    PockCard(Modifier.fillMaxWidth().testTag("home_goals_card"), containerColor = PockColors.MintSoft) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                stringResource(R.string.home_goals_title),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            if (dashboard.goals.isNotEmpty()) {
                PockTextButton(onClick = onSeeGoals, modifier = Modifier.testTag("see_all_goals")) { Text(stringResource(R.string.action_see_all)) }
            }
        }
        Text(
            stringResource(R.string.home_goals_saved, money(dashboard.totalSaved, dashboard.currency)),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.testTag("home_total_saved"),
        )
        val goal = dashboard.highlightedGoal
        if (goal == null) {
            Text(stringResource(R.string.home_goals_empty), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(PockSpacing.sm))
            PockSaveButton(
                text = stringResource(R.string.action_create_goal),
                onClick = onCreateGoal,
                modifier = Modifier.fillMaxWidth().testTag("home_create_goal"),
            )
        } else {
            Spacer(Modifier.height(PockSpacing.sm))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PockSpacing.md),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { onOpenGoal(goal.goal.id) }
                    .testTag("home_goal_${goal.goal.id}"),
            ) {
                GoalImage(goal.goal.imagePath, goal.goal.title, goal.percent, height = 64.dp, modifier = Modifier.width(64.dp), maxSidePx = 256)
                Column(Modifier.weight(1f)) {
                    Text(goal.goal.title, style = MaterialTheme.typography.titleSmall)
                    PockProgressBar(percent = goal.percent, label = stringResource(R.string.goal_progress_label), valueText = goalProgressText(goal))
                }
            }
        }
    }
}

@Composable
private fun SetBudgetCard(onSetBudget: () -> Unit) {
    PockCard(Modifier.fillMaxWidth().testTag("set_budget_card"), containerColor = PockColors.LilacSoft) {
        EmptyState(
            emoji = "🎯",
            title = stringResource(R.string.home_set_budget_title),
            message = stringResource(R.string.home_set_budget_message),
        )
        PockPrimaryButton(
            text = stringResource(R.string.home_set_budget_action),
            onClick = onSetBudget,
            modifier = Modifier.fillMaxWidth().testTag("set_budget_button"),
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, tag: String, modifier: Modifier = Modifier) {
    PockCard(modifier) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag(tag))
    }
}

@Composable
private fun IconLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tag: String,
    iconDescription: String? = null,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(PockSpacing.sm)) {
        Icon(icon, contentDescription = iconDescription, tint = MaterialTheme.colorScheme.onSurface)
        Text(text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.testTag(tag))
    }
}

private fun money(value: Money, currency: SupportedCurrency) = MoneyFormatter.format(value, currency)
