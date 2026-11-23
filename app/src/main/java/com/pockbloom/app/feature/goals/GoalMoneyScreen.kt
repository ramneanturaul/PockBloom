package com.pockbloom.app.feature.goals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pockbloom.app.R
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.core.designsystem.PockColors
import com.pockbloom.app.core.designsystem.PockSpacing
import com.pockbloom.app.core.designsystem.component.EmptyState
import com.pockbloom.app.core.designsystem.component.LoadingState
import com.pockbloom.app.core.designsystem.component.PockCard
import com.pockbloom.app.core.designsystem.component.PockPrimaryButton
import com.pockbloom.app.core.designsystem.component.PockSaveButton
import com.pockbloom.app.core.designsystem.component.PockTopBar
import com.pockbloom.app.core.util.MoneyFormatter
import com.pockbloom.app.di.appContainer
import com.pockbloom.app.feature.transactions.amountErrorText

/** "Add to goal" (R7.3) or "Take out" (R7.4). Shows the limits up front and a friendly result. */
@Composable
fun GoalMoneyScreen(goalId: String, withdraw: Boolean, onClose: () -> Unit) {
    val container = appContainer()
    val viewModel: GoalMoneyViewModel = viewModel {
        GoalMoneyViewModel(goalId, withdraw, container.observeGoals, container.goalMoney)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().testTag(TestTags.screen("goal_money"))) {
        PockTopBar(title = stringResource(if (withdraw) R.string.action_take_out else R.string.action_add_to_goal), onBack = onClose)
        val details = state.details
        when {
            state.isLoading -> LoadingState()
            state.notFound || details == null -> GoalNotFound()
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = PockSpacing.screenHorizontal, vertical = PockSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(PockSpacing.md),
            ) {
                val progress = details.progress
                val code = progress.goal.currencyCode
                val done = state.doneAmount
                if (done != null) {
                    PockCard(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }.testTag("goal_money_done"), containerColor = PockColors.MintSoft) {
                        if (withdraw) {
                            EmptyState(emoji = "👍", title = stringResource(R.string.goal_money_done_take, MoneyFormatter.format(done, code)), message = stringResource(R.string.goals_planning_note))
                        } else {
                            EmptyState(
                                emoji = "🌱",
                                title = stringResource(R.string.goal_money_done_add),
                                message = stringResource(R.string.goal_money_done_add_detail, MoneyFormatter.format(done, code), progress.goal.title),
                            )
                        }
                    }
                    PockPrimaryButton(text = stringResource(R.string.action_done), onClick = onClose, modifier = Modifier.fillMaxWidth().testTag("goal_money_close"))
                    return@Column
                }

                Text(progress.goal.title, style = MaterialTheme.typography.titleMedium)
                PockCard(Modifier.fillMaxWidth()) {
                    if (withdraw) {
                        Text(stringResource(R.string.goal_money_saved, MoneyFormatter.format(progress.saved, code)), style = MaterialTheme.typography.titleSmall)
                    } else {
                        Text(
                            stringResource(R.string.goal_money_free, MoneyFormatter.format(details.freeBalance, details.currency)),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.testTag("goal_money_free"),
                        )
                        Text(stringResource(R.string.goal_money_remaining, MoneyFormatter.format(progress.remaining, code)), style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(stringResource(R.string.goals_planning_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                val error = state.amountError?.let { amountErrorText(it) } ?: state.ledgerError?.let { ledgerErrorText(it) }
                OutlinedTextField(
                    value = state.amountText,
                    onValueChange = viewModel::onAmountChange,
                    label = { Text(stringResource(R.string.field_amount)) },
                    suffix = { Text(code) },
                    textStyle = MaterialTheme.typography.headlineMedium.copy(textAlign = TextAlign.End),
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { { Text(it, modifier = Modifier.testTag("goal_money_error")) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("goal_money_amount").semantics { if (error != null) error(error) },
                )
                OutlinedTextField(
                    value = state.note,
                    onValueChange = viewModel::onNoteChange,
                    label = { Text(stringResource(R.string.field_note)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("goal_money_note"),
                )
                if (state.saveFailed) Text(stringResource(R.string.error_save_failed), color = MaterialTheme.colorScheme.onErrorContainer)
                val text = stringResource(if (withdraw) R.string.action_take_out else R.string.action_set_aside)
                val modifier = Modifier.fillMaxWidth().testTag("goal_money_save")
                if (withdraw) {
                    PockPrimaryButton(text = text, onClick = viewModel::save, enabled = !state.isSaving, modifier = modifier)
                } else {
                    PockSaveButton(text = text, onClick = viewModel::save, enabled = !state.isSaving, modifier = modifier)
                }
            }
        }
    }
}
