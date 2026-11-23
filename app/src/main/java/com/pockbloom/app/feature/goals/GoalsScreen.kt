package com.pockbloom.app.feature.goals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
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
import com.pockbloom.app.core.designsystem.component.EmptyState
import com.pockbloom.app.core.designsystem.component.ErrorState
import com.pockbloom.app.core.designsystem.component.LoadingState
import com.pockbloom.app.core.designsystem.component.PockCard
import com.pockbloom.app.core.util.MoneyFormatter
import com.pockbloom.app.di.appContainer
import com.pockbloom.app.domain.usecase.GoalBoard

/** Vision Board: every goal as a photo tile with its progress (FINANCIAL_RULES R7). */
@Composable
fun GoalsScreen(onCreateGoal: () -> Unit, onOpenGoal: (String) -> Unit, modifier: Modifier = Modifier) {
    val container = appContainer()
    val viewModel: GoalsViewModel = viewModel { GoalsViewModel(container.observeGoals) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PockSpacing.screenHorizontal, vertical = PockSpacing.md)
            .testTag(TestTags.screen("goals")),
        verticalArrangement = Arrangement.spacedBy(PockSpacing.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.vision_board_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() },
                )
                Text(stringResource(R.string.goals_subtitle), style = MaterialTheme.typography.bodyMedium)
            }
            // A labelled button, so it isn't confused with the round + (add transaction) button.
            Button(
                onClick = onCreateGoal,
                shape = MaterialTheme.shapes.extraLarge,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                modifier = Modifier.heightIn(min = 48.dp).testTag("new_goal_button"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(stringResource(R.string.action_new_goal), style = MaterialTheme.typography.labelLarge)
            }
        }
        when (val s = state) {
            GoalsUiState.Loading -> LoadingState(Modifier.height(240.dp))
            GoalsUiState.Error -> ErrorState(stringResource(R.string.state_error_message), onRetry = viewModel::retry)
            is GoalsUiState.Content -> Board(s.board, onCreateGoal, onOpenGoal)
        }
    }
}

@Composable
private fun Board(board: GoalBoard, onCreateGoal: () -> Unit, onOpenGoal: (String) -> Unit) {
    PockCard(Modifier.fillMaxWidth(), containerColor = PockColors.MintSoft) {
        Text(
            stringResource(R.string.goals_free_balance, MoneyFormatter.format(board.freeBalance, board.currency)),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.testTag("goals_free_balance"),
        )
        Text(
            stringResource(R.string.goals_total_saved, MoneyFormatter.format(board.totalSaved, board.currency)),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.testTag("goals_total_saved"),
        )
        Text(
            stringResource(R.string.goals_planning_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (board.goals.isEmpty()) {
        PockCard(Modifier.fillMaxWidth(), containerColor = PockColors.LilacSoft) {
            EmptyState(
                emoji = "🌸",
                title = stringResource(R.string.goals_empty_title),
                message = stringResource(R.string.goals_empty_message),
                actionText = stringResource(R.string.action_create_goal),
                onAction = onCreateGoal,
                modifier = Modifier.testTag("goals_empty"),
            )
        }
    } else {
        // Two tiles per row like the mockup; one per row when the text is very large.
        val columns = if (LocalDensity.current.fontScale >= 1.5f) 1 else 2
        board.goals.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(PockSpacing.md), modifier = Modifier.fillMaxWidth()) {
                row.forEach { progress ->
                    GoalCard(progress, onClick = { onOpenGoal(progress.goal.id) }, imageHeight = 120.dp, modifier = Modifier.weight(1f))
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    Spacer(Modifier.height(72.dp)) // room for the + button
}
