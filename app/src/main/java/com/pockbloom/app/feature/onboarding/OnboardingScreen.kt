package com.pockbloom.app.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pockbloom.app.R
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.core.designsystem.PockColors
import com.pockbloom.app.core.designsystem.PockSpacing
import com.pockbloom.app.core.designsystem.component.PockCard
import com.pockbloom.app.core.designsystem.component.PockPrimaryButton
import com.pockbloom.app.core.designsystem.component.PockSecondaryButton
import com.pockbloom.app.di.appContainer
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.usecase.NicknameRules
import com.pockbloom.app.feature.goals.goalTitleErrorText
import com.pockbloom.app.feature.transactions.amountErrorText

/** First-launch setup, shown until it is completed once (MASTER_PROMPT feature A). */
@Composable
fun OnboardingScreen() {
    val container = appContainer()
    val viewModel: OnboardingViewModel = viewModel { OnboardingViewModel(container.completeOnboarding) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    BackHandler(enabled = state.step != OnboardingStep.WELCOME) { viewModel.back() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = PockSpacing.screenHorizontal, vertical = PockSpacing.lg)
            .testTag(TestTags.screen("onboarding")),
        verticalArrangement = Arrangement.spacedBy(PockSpacing.md),
    ) {
        if (state.step != OnboardingStep.WELCOME) {
            Text(
                stringResource(R.string.onboarding_step, state.stepNumber, state.stepCount),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("onboarding_step"),
            )
        }
        when (state.step) {
            OnboardingStep.WELCOME -> WelcomeStep()
            OnboardingStep.ABOUT_YOU -> AboutYouStep(state, viewModel)
            OnboardingStep.PLAN -> PlanStep(state, viewModel)
            OnboardingStep.GOAL -> GoalStep(state, viewModel)
        }
        if (state.failed) {
            Text(
                stringResource(R.string.error_save_failed),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Spacer(Modifier.height(PockSpacing.sm))
        val nextText = when (state.step) {
            OnboardingStep.WELCOME -> R.string.onboarding_start
            OnboardingStep.GOAL -> R.string.onboarding_finish
            else -> R.string.onboarding_next
        }
        PockPrimaryButton(
            text = stringResource(nextText),
            onClick = viewModel::next,
            enabled = !state.isSaving,
            modifier = Modifier.fillMaxWidth().testTag("onboarding_next"),
        )
        if (state.step == OnboardingStep.GOAL) {
            PockSecondaryButton(
                text = stringResource(R.string.onboarding_skip_goal),
                onClick = viewModel::skipGoal,
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth().testTag("onboarding_skip_goal"),
            )
        }
        if (state.step != OnboardingStep.WELCOME) {
            PockSecondaryButton(
                text = stringResource(R.string.action_back),
                onClick = viewModel::back,
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth().testTag("onboarding_back"),
            )
        }
    }
}

@Composable
private fun WelcomeStep() {
    Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
        Image(
            painter = painterResource(R.drawable.pockbloom_logo),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier.widthIn(max = 260.dp),
        )
    }
    Text(
        stringResource(R.string.onboarding_welcome_title),
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().semantics { heading() },
    )
    Text(
        stringResource(R.string.onboarding_welcome_message),
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    PockCard(Modifier.fillMaxWidth().testTag("onboarding_privacy"), containerColor = PockColors.MintSoft) {
        Row(horizontalArrangement = Arrangement.spacedBy(PockSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Lock, contentDescription = null)
            Text(stringResource(R.string.onboarding_privacy_title), style = MaterialTheme.typography.titleSmall)
        }
        Spacer(Modifier.height(PockSpacing.xs))
        Text(stringResource(R.string.onboarding_privacy_message), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun AboutYouStep(state: OnboardingUiState, viewModel: OnboardingViewModel) {
    Text(stringResource(R.string.onboarding_about_title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
    val nicknameError = if (state.validation.nicknameTooLong) pluralStringResource(R.plurals.error_nickname_too_long, NicknameRules.MAX_LENGTH, NicknameRules.MAX_LENGTH) else null
    OutlinedTextField(
        value = state.input.nickname,
        onValueChange = viewModel::onNickname,
        label = { Text(stringResource(R.string.onboarding_nickname)) },
        supportingText = { Text(nicknameError ?: stringResource(R.string.onboarding_nickname_hint)) },
        isError = nicknameError != null,
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("onboarding_nickname").semantics { if (nicknameError != null) error(nicknameError) },
    )
    Text(stringResource(R.string.onboarding_currency), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
    CurrencyPicker(selected = state.input.currency, onSelect = viewModel::onCurrency)
    Text(stringResource(R.string.onboarding_currency_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** The four V1 currencies as radio buttons (R1.3, R11.1). */
@Composable
fun CurrencyPicker(selected: SupportedCurrency, onSelect: (SupportedCurrency) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.selectableGroup()) {
        SupportedCurrency.entries.forEach { currency ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(selected = currency == selected, role = Role.RadioButton, onClick = { onSelect(currency) })
                    .padding(vertical = PockSpacing.xs)
                    .testTag("currency_${currency.code}"),
            ) {
                RadioButton(selected = currency == selected, onClick = null)
                Spacer(Modifier.padding(horizontal = PockSpacing.xs))
                Text(stringResource(currency.labelRes()), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

fun SupportedCurrency.labelRes(): Int = when (this) {
    SupportedCurrency.RON -> R.string.currency_ron
    SupportedCurrency.EUR -> R.string.currency_eur
    SupportedCurrency.USD -> R.string.currency_usd
    SupportedCurrency.GBP -> R.string.currency_gbp
}

@Composable
private fun PlanStep(state: OnboardingUiState, viewModel: OnboardingViewModel) {
    val code = state.input.currency.code
    Text(stringResource(R.string.onboarding_plan_title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
    AmountField(
        value = state.input.budgetText,
        onChange = viewModel::onBudget,
        label = stringResource(R.string.onboarding_budget),
        hint = stringResource(R.string.onboarding_budget_hint),
        error = state.validation.budgetError?.let { amountErrorText(it) },
        currencyCode = code,
        tag = "onboarding_budget",
    )
    AmountField(
        value = state.input.startingBalanceText,
        onChange = viewModel::onStartingBalance,
        label = stringResource(R.string.onboarding_starting_balance),
        hint = stringResource(R.string.onboarding_starting_balance_hint),
        error = state.validation.startingBalanceError?.let { amountErrorText(it) },
        currencyCode = code,
        tag = "onboarding_starting_balance",
    )
}

@Composable
private fun GoalStep(state: OnboardingUiState, viewModel: OnboardingViewModel) {
    Text(stringResource(R.string.onboarding_goal_title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
    Text(stringResource(R.string.onboarding_goal_message), style = MaterialTheme.typography.bodyMedium)
    val goal = state.validation.goal
    val titleError = goal?.titleError?.let { goalTitleErrorText(it) }
    OutlinedTextField(
        value = state.input.goalTitle,
        onValueChange = viewModel::onGoalTitle,
        label = { Text(stringResource(R.string.onboarding_goal_name)) },
        supportingText = titleError?.let { { Text(it) } },
        isError = titleError != null,
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("onboarding_goal_title").semantics { if (titleError != null) error(titleError) },
    )
    AmountField(
        value = state.input.goalTargetText,
        onChange = viewModel::onGoalTarget,
        label = stringResource(R.string.onboarding_goal_amount),
        hint = null,
        error = goal?.targetError?.let { amountErrorText(it) },
        currencyCode = state.input.currency.code,
        tag = "onboarding_goal_target",
    )
}

@Composable
private fun AmountField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    hint: String?,
    error: String?,
    currencyCode: String,
    tag: String,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        suffix = { Text(currencyCode) },
        supportingText = (error ?: hint)?.let { { Text(it, modifier = Modifier.testTag("${tag}_support")) } },
        isError = error != null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth().testTag(tag).semantics { if (error != null) error(error) },
    )
}
