package com.pockbloom.app.feature.budget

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
import com.pockbloom.app.core.designsystem.component.PockPrimaryButton
import com.pockbloom.app.core.designsystem.component.PockTopBar
import com.pockbloom.app.core.util.DateFormatter
import com.pockbloom.app.core.util.MoneyFormatter
import com.pockbloom.app.di.appContainer
import com.pockbloom.app.feature.transactions.amountErrorText

/** Temporary budget setup until onboarding and settings arrive in M6 (IMPLEMENTATION_PLAN M2). */
@Composable
fun BudgetScreen(onClose: () -> Unit) {
    val container = appContainer()
    val viewModel: BudgetViewModel = viewModel {
        BudgetViewModel(container.budgetRepository, container.userSettingsRepository, container.setMonthlyBudget, container.clock.clock)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) { if (state.saved) onClose() }

    Column(Modifier.fillMaxSize().testTag(TestTags.screen("budget"))) {
        PockTopBar(title = stringResource(R.string.budget_title), onBack = onClose)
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
            Text(stringResource(R.string.budget_explanation), style = MaterialTheme.typography.bodyLarge)
            val monthName = DateFormatter.monthYear(state.month.year, state.month.monthValue)
            Text(
                state.currentBudget?.let { stringResource(R.string.budget_current, monthName, MoneyFormatter.format(it, state.currency)) }
                    ?: stringResource(R.string.budget_none),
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
                modifier = Modifier.fillMaxWidth().testTag("budget_amount_field"),
            )
            if (state.saveFailed) Text(stringResource(R.string.error_save_failed), color = MaterialTheme.colorScheme.onErrorContainer)
            PockPrimaryButton(
                text = stringResource(R.string.action_save_budget),
                onClick = viewModel::save,
                modifier = Modifier.fillMaxWidth().testTag("save_budget"),
            )
        }
    }
}
