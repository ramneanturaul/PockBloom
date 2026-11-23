package com.pockbloom.app.feature.budget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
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
import com.pockbloom.app.core.designsystem.component.PockCard
import com.pockbloom.app.core.designsystem.component.PockPrimaryButton
import com.pockbloom.app.core.designsystem.component.PockSecondaryButton
import com.pockbloom.app.core.designsystem.component.PockTopBar
import com.pockbloom.app.core.util.MoneyFormatter
import com.pockbloom.app.di.appContainer
import com.pockbloom.app.domain.calculation.AffordabilityOutcome
import com.pockbloom.app.domain.calculation.AffordabilityResult
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.feature.transactions.amountErrorText
import kotlinx.coroutines.flow.map

/**
 * "Can I afford it?" (FINANCIAL_RULES R12). Guidance only: it never records anything. "Not now" closes,
 * "Record this expense" opens a prefilled expense form that the user still has to save (R12.2).
 */
@Composable
fun AffordabilityScreen(onRecordExpense: (amount: String, description: String) -> Unit, onClose: () -> Unit) {
    val container = appContainer()
    val viewModel: AffordabilityViewModel = viewModel { AffordabilityViewModel(container.checkAffordability, container.userSettingsRepository.settings.map { it.activeCurrency }) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().testTag(TestTags.screen("affordability"))) {
        PockTopBar(title = stringResource(R.string.afford_title), onBack = onClose)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = PockSpacing.screenHorizontal, vertical = PockSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(PockSpacing.md),
        ) {
            Text(stringResource(R.string.afford_intro), style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::onNameChange,
                label = { Text(stringResource(R.string.afford_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("afford_name"),
            )
            val error = state.priceError?.let { amountErrorText(it) }
            OutlinedTextField(
                value = state.priceText,
                onValueChange = viewModel::onPriceChange,
                label = { Text(stringResource(R.string.afford_price)) },
                suffix = state.currency?.let { { Text(it.code) } },
                textStyle = MaterialTheme.typography.headlineMedium.copy(textAlign = TextAlign.End),
                singleLine = true,
                isError = error != null,
                supportingText = error?.let { { Text(it, modifier = Modifier.testTag("afford_error")) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().testTag("afford_price").semantics { if (error != null) error(error) },
            )
            PockPrimaryButton(
                text = stringResource(R.string.afford_check),
                onClick = viewModel::check,
                enabled = !state.isChecking,
                modifier = Modifier.fillMaxWidth().testTag("afford_check"),
            )
            if (state.failed) {
                Text(
                    stringResource(R.string.afford_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            val result = state.result
            val currency = state.currency
            if (result != null && currency != null) {
                ResultCard(result, currency)
                Text(stringResource(R.string.afford_guidance), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                PockSecondaryButton(
                    text = stringResource(R.string.afford_not_now),
                    onClick = onClose,
                    modifier = Modifier.fillMaxWidth().testTag("afford_not_now"),
                )
                PockPrimaryButton(
                    text = stringResource(R.string.afford_record),
                    onClick = { onRecordExpense(state.prefillAmount, state.prefillDescription) },
                    modifier = Modifier.fillMaxWidth().testTag("afford_record"),
                )
            }
            Spacer(Modifier.height(PockSpacing.lg))
        }
    }
}

private data class OutcomeLook(val status: Int, val icon: ImageVector, val color: Color, val title: Int, val detail: String?)

@Composable
private fun ResultCard(result: AffordabilityResult, currency: SupportedCurrency) {
    fun money(m: Money) = MoneyFormatter.format(m, currency)
    val look = when (val o = result.outcome) {
        is AffordabilityOutcome.Comfortable ->
            OutcomeLook(R.string.afford_status_ok, Icons.Outlined.CheckCircle, PockColors.MintSoft, R.string.afford_comfortable_title, stringResource(R.string.afford_comfortable, money(o.leftThisMonth)))
        is AffordabilityOutcome.Tight ->
            OutcomeLook(R.string.afford_status_tight, Icons.Outlined.Info, PockColors.LilacSoft, R.string.afford_tight_title, stringResource(R.string.afford_tight, money(o.leftThisMonth)))
        is AffordabilityOutcome.OverPlan ->
            OutcomeLook(R.string.afford_status_over, Icons.Outlined.TrendingUp, PockColors.CoralSoft, R.string.afford_over_title, stringResource(R.string.afford_over, money(o.overBy)))
        is AffordabilityOutcome.MoreThanFree ->
            OutcomeLook(R.string.afford_status_more, Icons.Outlined.Savings, PockColors.CoralSoft, R.string.afford_more_title, stringResource(R.string.afford_more, money(o.missing)))
        AffordabilityOutcome.NoBudget ->
            OutcomeLook(R.string.afford_status_no_budget, Icons.Outlined.Info, PockColors.LilacSoft, R.string.afford_no_budget_title, stringResource(R.string.afford_no_budget))
    }
    PockCard(
        Modifier.fillMaxWidth().testTag("afford_result").semantics { liveRegion = LiveRegionMode.Polite },
        containerColor = look.color,
    ) {
        // Status = icon + text, never color alone.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(PockSpacing.sm)) {
            Icon(look.icon, contentDescription = null)
            Text(stringResource(look.status), style = MaterialTheme.typography.labelLarge, modifier = Modifier.testTag("afford_status"))
        }
        Spacer(Modifier.height(PockSpacing.sm))
        Text(stringResource(look.title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() }.testTag("afford_title"))
        look.detail?.let { Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag("afford_detail")) }
        Spacer(Modifier.height(PockSpacing.sm))
        Text(stringResource(R.string.afford_free_after, money(result.freeAfter)), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("afford_free_after"))
        result.weekly?.let {
            Text(
                stringResource(if (it.stillCovered) R.string.afford_weekly_ok else R.string.afford_weekly_hard, money(it.remainingToTarget)),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("afford_weekly"),
            )
        }
    }
}
