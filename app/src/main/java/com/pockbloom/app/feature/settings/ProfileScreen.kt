package com.pockbloom.app.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Paid
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pockbloom.app.R
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.core.designsystem.PockColors
import com.pockbloom.app.core.designsystem.PockSpacing
import com.pockbloom.app.core.designsystem.component.DemoModeBanner
import com.pockbloom.app.core.designsystem.component.PockCard
import com.pockbloom.app.core.designsystem.component.PockTextButton
import com.pockbloom.app.data.export.JsonExporter
import com.pockbloom.app.di.appContainer
import com.pockbloom.app.domain.usecase.NicknameRules
import com.pockbloom.app.feature.onboarding.labelRes

/** Profile and settings (MASTER_PROMPT feature H; FINANCIAL_RULES R11, R13). */
@Composable
fun ProfileScreen(
    onBudget: () -> Unit,
    onCategories: () -> Unit,
    onTransactions: () -> Unit,
    onCurrency: () -> Unit,
    onPrivacy: () -> Unit,
) {
    val container = appContainer()
    val viewModel: ProfileViewModel = viewModel {
        ProfileViewModel(
            container.userSettingsRepository,
            object : DataControls {
                override suspend fun export(uri: String) = container.exportTo(uri)
                override suspend fun setDemoMode(enabled: Boolean) = container.setDemoMode(enabled)
                override suspend fun deleteAll() = container.deleteAllData()
            },
        )
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = state.settings
    var dialog by rememberSaveable { mutableStateOf(ProfileDialog.NONE) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.export(uri.toString())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PockSpacing.screenHorizontal, vertical = PockSpacing.md)
            .testTag(TestTags.screen("profile")),
        verticalArrangement = Arrangement.spacedBy(PockSpacing.md),
    ) {
        Text(stringResource(R.string.profile_title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        if (settings == null) return@Column
        if (settings.demoModeEnabled) DemoModeBanner()

        PockCard(Modifier.fillMaxWidth(), containerColor = PockColors.LilacSoft) {
            MenuRow(
                Icons.Outlined.Edit,
                stringResource(R.string.profile_nickname),
                settings.nickname.ifEmpty { stringResource(R.string.profile_nickname_empty) },
                "profile_nickname",
            ) { dialog = ProfileDialog.NICKNAME }
        }

        SectionTitle(stringResource(R.string.profile_section_money))
        PockCard(Modifier.fillMaxWidth()) {
            MenuRow(Icons.Outlined.Savings, stringResource(R.string.profile_budget), stringResource(R.string.profile_budget_subtitle), "profile_budget", onBudget)
            Divider()
            MenuRow(Icons.Outlined.Category, stringResource(R.string.profile_categories), stringResource(R.string.profile_categories_subtitle), "profile_categories", onCategories)
            Divider()
            MenuRow(Icons.AutoMirrored.Outlined.ReceiptLong, stringResource(R.string.profile_transactions), stringResource(R.string.profile_transactions_subtitle), "profile_transactions", onTransactions)
            Divider()
            MenuRow(
                Icons.Outlined.Paid,
                stringResource(R.string.profile_currency),
                stringResource(settings.activeCurrency.labelRes()),
                "profile_currency",
                onCurrency,
            )
        }

        SectionTitle(stringResource(R.string.profile_section_data))
        PockCard(Modifier.fillMaxWidth()) {
            MenuRow(Icons.Outlined.Lock, stringResource(R.string.profile_privacy), stringResource(R.string.profile_privacy_subtitle), "profile_privacy", onPrivacy)
            Divider()
            MenuRow(Icons.Outlined.Download, stringResource(R.string.profile_export), stringResource(R.string.profile_export_subtitle), "profile_export") {
                exportLauncher.launch(JsonExporter.fileName(container.clock.today()))
            }
            ExportStatusLine(state.export)
            Divider()
            DemoRow(enabled = settings.demoModeEnabled, busy = state.isBusy) { on -> dialog = if (on) ProfileDialog.DEMO_ON else ProfileDialog.DEMO_OFF }
            Divider()
            MenuRow(
                Icons.Outlined.DeleteForever,
                stringResource(R.string.profile_delete_all),
                stringResource(R.string.profile_delete_all_subtitle),
                "profile_delete_all",
            ) { dialog = ProfileDialog.DELETE_1 }
        }
        if (state.isBusy) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(PockSpacing.sm)) {
                CircularProgressIndicator(Modifier.heightIn(max = 24.dp))
                Text(stringResource(R.string.profile_working), style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (state.failed) {
            Text(
                stringResource(R.string.error_save_failed),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("profile_failed"),
            )
        }
        Text(
            stringResource(R.string.profile_version, com.pockbloom.app.BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(72.dp)) // room for the + button
    }

    when (dialog) {
        ProfileDialog.NONE -> Unit
        ProfileDialog.NICKNAME -> NicknameDialog(
            initial = settings?.nickname.orEmpty(),
            tooLong = state.nicknameTooLong,
            onSave = { if (viewModel.saveNickname(it)) dialog = ProfileDialog.NONE },
            onDismiss = { viewModel.clearNicknameError(); dialog = ProfileDialog.NONE },
        )
        ProfileDialog.DEMO_ON -> ConfirmDialog(
            title = stringResource(R.string.demo_on_title),
            message = stringResource(R.string.demo_on_message),
            confirm = stringResource(R.string.demo_on_confirm),
            tag = "confirm_demo_on",
            onConfirm = { dialog = ProfileDialog.NONE; viewModel.setDemoMode(true) },
            onDismiss = { dialog = ProfileDialog.NONE },
        )
        ProfileDialog.DEMO_OFF -> ConfirmDialog(
            title = stringResource(R.string.demo_off_title),
            message = stringResource(R.string.demo_off_message),
            confirm = stringResource(R.string.demo_off_confirm),
            tag = "confirm_demo_off",
            onConfirm = { dialog = ProfileDialog.NONE; viewModel.setDemoMode(false) },
            onDismiss = { dialog = ProfileDialog.NONE },
        )
        ProfileDialog.DELETE_1 -> ConfirmDialog(
            title = stringResource(R.string.delete_all_title),
            message = stringResource(R.string.delete_all_message),
            confirm = stringResource(R.string.delete_all_continue),
            tag = "confirm_delete_1",
            onConfirm = { dialog = ProfileDialog.DELETE_2 },
            onDismiss = { dialog = ProfileDialog.NONE },
        )
        ProfileDialog.DELETE_2 -> ConfirmDialog(
            title = stringResource(R.string.delete_all_final_title),
            message = stringResource(R.string.delete_all_final_message),
            confirm = stringResource(R.string.delete_all_confirm),
            tag = "confirm_delete_2",
            onConfirm = { dialog = ProfileDialog.NONE; viewModel.deleteAll() },
            onDismiss = { dialog = ProfileDialog.NONE },
        )
    }
}

private enum class ProfileDialog { NONE, NICKNAME, DEMO_ON, DEMO_OFF, DELETE_1, DELETE_2 }

@Composable
private fun SectionTitle(text: String) =
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })

@Composable
private fun Divider() = HorizontalDivider(color = PockColors.Outline)

@Composable
private fun ExportStatusLine(status: ExportStatus) {
    val text = when (status) {
        ExportStatus.IDLE -> return
        ExportStatus.WORKING -> stringResource(R.string.export_working)
        ExportStatus.DONE -> stringResource(R.string.export_done)
        ExportStatus.FAILED -> stringResource(R.string.export_failed)
    }
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(bottom = PockSpacing.sm).semantics { liveRegion = LiveRegionMode.Polite }.testTag("export_status"),
    )
}

@Composable
private fun DemoRow(enabled: Boolean, busy: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = enabled, enabled = !busy, role = Role.Switch, onValueChange = onToggle)
            .padding(vertical = PockSpacing.sm)
            .testTag("profile_demo"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PockSpacing.md),
    ) {
        Icon(Icons.Outlined.Science, contentDescription = null)
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.profile_demo), style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(if (enabled) R.string.profile_demo_on else R.string.profile_demo_off),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = enabled, onCheckedChange = null, enabled = !busy)
    }
}

@Composable
private fun MenuRow(icon: ImageVector, title: String, subtitle: String, tag: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = PockSpacing.sm)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PockSpacing.md),
    ) {
        Icon(icon, contentDescription = null)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
}

@Composable
private fun NicknameDialog(initial: String, tooLong: Boolean, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    val error = if (tooLong) pluralStringResource(R.plurals.error_nickname_too_long, NicknameRules.MAX_LENGTH, NicknameRules.MAX_LENGTH) else null
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_nickname)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(NicknameRules.MAX_LENGTH + 10) },
                label = { Text(stringResource(R.string.onboarding_nickname)) },
                supportingText = { Text(error ?: stringResource(R.string.onboarding_nickname_hint)) },
                isError = error != null,
                singleLine = true,
                modifier = Modifier.testTag("nickname_field").semantics { if (error != null) error(error) },
            )
        },
        confirmButton = { PockTextButton(onClick = { onSave(text) }, modifier = Modifier.testTag("nickname_save")) { Text(stringResource(R.string.action_save)) } },
        dismissButton = { PockTextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
fun ConfirmDialog(title: String, message: String, confirm: String, tag: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { PockTextButton(onClick = onConfirm, modifier = Modifier.testTag(tag)) { Text(confirm) } },
        dismissButton = { PockTextButton(onClick = onDismiss, modifier = Modifier.testTag("${tag}_cancel")) { Text(stringResource(R.string.action_cancel)) } },
    )
}
