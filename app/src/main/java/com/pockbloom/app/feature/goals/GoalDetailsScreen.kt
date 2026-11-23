package com.pockbloom.app.feature.goals

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pockbloom.app.R
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.core.designsystem.PockColors
import com.pockbloom.app.core.designsystem.PockSpacing
import com.pockbloom.app.core.designsystem.component.ErrorState
import com.pockbloom.app.core.designsystem.component.LoadingState
import com.pockbloom.app.core.designsystem.component.PockCard
import com.pockbloom.app.core.designsystem.component.PockProgressBar
import com.pockbloom.app.core.designsystem.component.PockSaveButton
import com.pockbloom.app.core.designsystem.component.PockSecondaryButton
import com.pockbloom.app.core.designsystem.component.PockTopBar
import com.pockbloom.app.core.designsystem.rememberReducedMotion
import com.pockbloom.app.core.util.DateFormatter
import com.pockbloom.app.core.util.MoneyFormatter
import com.pockbloom.app.di.appContainer
import com.pockbloom.app.domain.calculation.LedgerEntry
import com.pockbloom.app.domain.model.AllocationKind
import com.pockbloom.app.domain.usecase.GoalDetails

/** One goal: photo, progress, actions and the full savings history (R7.2–R7.10). */
@Composable
fun GoalDetailsScreen(
    goalId: String,
    onAddMoney: () -> Unit,
    onTakeOut: () -> Unit,
    onEdit: () -> Unit,
    onClose: () -> Unit,
) {
    val container = appContainer()
    val viewModel: GoalDetailsViewModel = viewModel {
        GoalDetailsViewModel(goalId, container.observeGoals, container.goalMoney, container.deleteGoal)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var confirmUndo by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(events.deleted) { if (events.deleted) onClose() }

    val content = state as? GoalDetailsUiState.Content
    Column(Modifier.fillMaxSize().testTag(TestTags.screen("goal_details"))) {
        PockTopBar(
            title = content?.details?.progress?.goal?.title.orEmpty(),
            onBack = onClose,
            actions = {
                if (content != null) {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("goal_edit")) {
                        Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.action_edit))
                    }
                    IconButton(onClick = { confirmDelete = true }, modifier = Modifier.testTag("goal_delete")) {
                        Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.action_delete))
                    }
                }
            },
        )
        when (val s = state) {
            GoalDetailsUiState.Loading -> LoadingState()
            GoalDetailsUiState.Error -> ErrorState(stringResource(R.string.state_error_message), onRetry = onClose)
            GoalDetailsUiState.NotFound -> GoalNotFound()
            is GoalDetailsUiState.Content -> DetailsContent(s.details, onAddMoney, onTakeOut, onUndo = { confirmUndo = it })
        }
    }

    if (confirmDelete && content != null) {
        val saved = content.details.progress.saved
        val goal = content.details.progress.goal
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.goal_delete_title, goal.title)) },
            text = {
                Text(
                    if (saved.isPositive) stringResource(R.string.goal_delete_message, MoneyFormatter.format(saved, goal.currencyCode))
                    else stringResource(R.string.goal_delete_message_empty),
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; viewModel.delete() }, modifier = Modifier.testTag("confirm_delete_goal")) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }

    val undoEntry = content?.details?.history?.firstOrNull { it.allocation.id == confirmUndo }
    if (undoEntry != null) {
        AlertDialog(
            onDismissRequest = { confirmUndo = null },
            title = { Text(stringResource(R.string.goal_undo_title)) },
            text = { Text(stringResource(R.string.goal_undo_message, MoneyFormatter.format(undoEntry.allocation.amount, undoEntry.allocation.currencyCode))) },
            confirmButton = {
                TextButton(onClick = { viewModel.undo(undoEntry.allocation.id); confirmUndo = null }, modifier = Modifier.testTag("confirm_undo")) {
                    Text(stringResource(R.string.action_undo))
                }
            },
            dismissButton = { TextButton(onClick = { confirmUndo = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }

    val undoError = events.undoError
    if (undoError != null || events.actionFailed) {
        AlertDialog(
            onDismissRequest = viewModel::dismissUndoError,
            text = { Text(undoError?.let { ledgerErrorText(it) } ?: stringResource(R.string.error_save_failed)) },
            confirmButton = { TextButton(onClick = viewModel::dismissUndoError) { Text(stringResource(R.string.action_done)) } },
        )
    }

    if (events.celebrate && content != null) {
        Celebration(content.details.progress.goal.title, onDismiss = viewModel::dismissCelebration)
    }
}

@Composable
private fun DetailsContent(details: GoalDetails, onAddMoney: () -> Unit, onTakeOut: () -> Unit, onUndo: (String) -> Unit) {
    val progress = details.progress
    val goal = progress.goal
    val code = goal.currencyCode
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PockSpacing.screenHorizontal, vertical = PockSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(PockSpacing.md),
    ) {
        GoalImage(goal.imagePath, goal.title, progress.percent, height = 220.dp, maxSidePx = 1080)
        PockCard(Modifier.fillMaxWidth()) {
            PockProgressBar(
                percent = progress.percent,
                label = stringResource(R.string.goal_progress_label),
                valueText = goalProgressText(progress),
                modifier = Modifier.testTag("goal_progress"),
            )
            Spacer(Modifier.height(PockSpacing.sm))
            if (progress.isCompleted) {
                CompletedLabel(Modifier.testTag("goal_completed"))
                Text(stringResource(R.string.goal_completed_note), style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(
                    stringResource(R.string.goal_remaining, MoneyFormatter.format(progress.remaining, code)),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.testTag("goal_remaining"),
                )
            }
            goal.targetDate?.let {
                Text(stringResource(R.string.goal_target_date, DateFormatter.date(it)), style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                stringResource(R.string.goal_created, DateFormatter.date(java.time.Instant.ofEpochMilli(goal.createdAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate())),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (details.isReadOnly) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(PockSpacing.sm)) {
                Icon(Icons.Outlined.Info, contentDescription = null)
                Text(stringResource(R.string.goal_read_only, code), style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            PockSaveButton(
                text = stringResource(R.string.action_add_to_goal),
                onClick = onAddMoney,
                enabled = !progress.isCompleted,
                modifier = Modifier.fillMaxWidth().testTag("goal_add_money"),
            )
            PockSecondaryButton(
                text = stringResource(R.string.action_take_out),
                onClick = onTakeOut,
                enabled = progress.saved.isPositive,
                modifier = Modifier.fillMaxWidth().testTag("goal_take_out"),
            )
        }
        Text(
            stringResource(R.string.goals_free_balance, MoneyFormatter.format(details.freeBalance, details.currency)) + "\n" +
                stringResource(R.string.goals_planning_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text(stringResource(R.string.goal_history_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        PockCard(Modifier.fillMaxWidth()) {
            if (details.history.isEmpty()) {
                Text(stringResource(R.string.goal_history_empty), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("goal_history_empty"))
            }
            details.history.forEachIndexed { index, entry ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                HistoryRow(entry, enabled = !details.isReadOnly, onUndo = { onUndo(entry.allocation.id) })
            }
        }
        Spacer(Modifier.height(PockSpacing.xl))
    }
}

@Composable
private fun HistoryRow(entry: LedgerEntry, enabled: Boolean, onUndo: () -> Unit) {
    val a = entry.allocation
    val amount = MoneyFormatter.format(a.amount, a.currencyCode)
    val isAllocate = a.kind == AllocationKind.ALLOCATE
    val label = stringResource(
        when {
            a.reversesAllocationId != null -> R.string.goal_history_reversal
            isAllocate -> R.string.goal_history_allocate
            else -> R.string.goal_history_withdraw
        },
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = PockSpacing.xs).testTag("history_row_${a.id}"),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                (if (isAllocate) "+" else "−") + amount,
                style = MaterialTheme.typography.titleSmall,
            )
            val parts = listOfNotNull(
                label,
                DateFormatter.date(a.occurredDate),
                a.note,
                if (entry.isReversed) stringResource(R.string.goal_history_reversed) else null,
            )
            Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (entry.canReverse && enabled) {
            val description = stringResource(R.string.goal_undo_cd, amount)
            TextButton(
                onClick = onUndo,
                modifier = Modifier.testTag("undo_${a.id}").semantics { this.contentDescription = description },
            ) { Text(stringResource(R.string.action_undo)) }
        }
    }
}

/** R7.8: a short, gentle celebration. With "Remove animations" on, it appears without motion. */
@Composable
private fun Celebration(title: String, onDismiss: () -> Unit) {
    val reducedMotion = rememberReducedMotion()
    val scale = remember { Animatable(if (reducedMotion) 1f else 0.4f) }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PockColors.MintSoft,
        icon = { Text("🌼", style = MaterialTheme.typography.displayMedium, modifier = Modifier.scale(scale.value)) },
        title = { Text(stringResource(R.string.goal_celebration_title), textAlign = TextAlign.Center) },
        text = { Text(stringResource(R.string.goal_celebration_message, title), textAlign = TextAlign.Center) },
        confirmButton = {
            // Deep Plum text: lilac on mint would be too faint to read.
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = PockColors.DeepPlum),
                modifier = Modifier.testTag("celebration_ok"),
            ) { Text(stringResource(R.string.action_yay)) }
        },
        modifier = Modifier.testTag("goal_celebration"),
    )
}

