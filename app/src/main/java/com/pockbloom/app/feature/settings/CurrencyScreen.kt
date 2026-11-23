package com.pockbloom.app.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pockbloom.app.R
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.core.designsystem.PockColors
import com.pockbloom.app.core.designsystem.PockSpacing
import com.pockbloom.app.core.designsystem.component.LoadingState
import com.pockbloom.app.core.designsystem.component.PockCard
import com.pockbloom.app.core.designsystem.component.PockTopBar
import com.pockbloom.app.di.appContainer
import com.pockbloom.app.feature.onboarding.CurrencyPicker

/** Choose the active currency (FINANCIAL_RULES R11). Stored amounts are never converted. */
@Composable
fun CurrencyScreen(onClose: () -> Unit) {
    val container = appContainer()
    val viewModel: CurrencyViewModel = viewModel { CurrencyViewModel(container.userSettingsRepository, container.changeCurrency) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().testTag(TestTags.screen("currency"))) {
        PockTopBar(title = stringResource(R.string.profile_currency), onBack = onClose)
        val active = state.active
        if (active == null) {
            LoadingState()
            return@Column
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = PockSpacing.screenHorizontal, vertical = PockSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(PockSpacing.md),
        ) {
            Text(stringResource(R.string.currency_intro), style = MaterialTheme.typography.bodyMedium)
            PockCard(Modifier.fillMaxWidth()) { CurrencyPicker(selected = active, onSelect = viewModel::select) }
            state.changedTo?.let {
                PockCard(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }.testTag("currency_changed"), containerColor = PockColors.MintSoft) {
                    Text(stringResource(R.string.currency_changed, it.code), style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (state.failed) Text(stringResource(R.string.error_save_failed), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.currency_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    state.pending?.let { pending ->
        ConfirmDialog(
            title = stringResource(R.string.currency_confirm_title, pending.to.code),
            message = stringResource(R.string.currency_confirm_message, pending.from.code, pending.to.code),
            confirm = stringResource(R.string.currency_confirm_action, pending.to.code),
            tag = "confirm_currency",
            onConfirm = viewModel::confirm,
            onDismiss = viewModel::dismiss,
        )
    }
}
