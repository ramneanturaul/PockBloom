package com.pockbloom.app.feature.calendar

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pockbloom.app.R
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.core.designsystem.PockSpacing
import com.pockbloom.app.core.designsystem.component.LoadingState
import com.pockbloom.app.core.designsystem.component.PockSaveButton
import com.pockbloom.app.core.designsystem.component.PockSecondaryButton
import com.pockbloom.app.core.designsystem.component.PockTopBar
import com.pockbloom.app.core.util.DateFormatter
import com.pockbloom.app.core.util.MoneyFormatter
import com.pockbloom.app.di.appContainer
import com.pockbloom.app.feature.transactions.amountErrorText

/** Set, change or remove the current week's savings target (R8.1). */
@Composable
fun WeeklyTargetScreen(onClose: () -> Unit) {
    val container = appContainer()
    val viewModel: WeeklyTargetViewModel = viewModel {
        WeeklyTargetViewModel(container.weeklyTargetRepository, container.userSettingsRepository, container.setWeeklyTarget, container.clock.clock)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) { if (state.saved) onClose() }

    Column(Modifier.fillMaxSize().testTag(TestTags.screen("weekly_target"))) {
        PockTopBar(title = stringResource(R.string.weekly_title), onBack = onClose)
        if (state.isLoading) {
            LoadingState()
            return@Column
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = PockSpacing.screenHorizontal, vertical = PockSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(PockSpacing.md),
        ) {
            Text(stringResource(R.string.weekly_target_explanation), style = MaterialTheme.typography.bodyLarge)
            Text(
                state.currentTarget?.let {
                    stringResource(R.string.weekly_target_current, DateFormatter.shortDayMonth(state.weekStart), MoneyFormatter.format(it, state.currency))
                } ?: stringResource(R.string.weekly_target_none),
                style = MaterialTheme.typography.titleSmall,
            )
            val error = state.error?.let { amountErrorText(it) }
            OutlinedTextField(
                value = state.amountText,
                onValueChange = viewModel::onAmountChange,
                label = { Text(stringResource(R.string.field_amount)) },
                suffix = { Text(state.currency.code) },
                textStyle = MaterialTheme.typography.headlineMedium.copy(textAlign = TextAlign.End),
                singleLine = true,
                isError = error != null,
                supportingText = error?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().testTag("weekly_amount_field"),
            )
            if (state.saveFailed) Text(stringResource(R.string.error_save_failed), color = MaterialTheme.colorScheme.onErrorContainer)
            PockSaveButton(
                text = stringResource(R.string.action_save_target),
                onClick = viewModel::save,
                modifier = Modifier.fillMaxWidth().testTag("save_weekly_target"),
            )
            if (state.currentTarget != null) {
                PockSecondaryButton(
                    text = stringResource(R.string.action_remove_target),
                    onClick = viewModel::remove,
                    modifier = Modifier.fillMaxWidth().testTag("remove_weekly_target"),
                )
            }
        }
    }
}
