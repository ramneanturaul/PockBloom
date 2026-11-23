package com.pockbloom.app.feature.goals

import com.pockbloom.app.core.designsystem.component.PockTextButton
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pockbloom.app.R
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.core.designsystem.PockSpacing
import com.pockbloom.app.core.designsystem.component.LoadingState
import com.pockbloom.app.core.designsystem.component.PockSaveButton
import com.pockbloom.app.core.designsystem.component.PockTopBar
import com.pockbloom.app.core.util.DateFormatter
import com.pockbloom.app.di.appContainer
import com.pockbloom.app.domain.validation.GoalValidator
import com.pockbloom.app.feature.transactions.amountErrorText
import java.time.LocalDate
import java.time.ZoneOffset

/** Create or edit a goal: name, target amount, optional target date and photo (R7.1). */
@Composable
fun GoalEditorScreen(goalId: String?, onSaved: (String) -> Unit, onClose: () -> Unit) {
    val container = appContainer()
    val viewModel: GoalEditorViewModel = viewModel {
        GoalEditorViewModel(
            goalId, container.goalRepository, container.goalImageStore, container.saveGoal,
            container.userSettingsRepository, container.clock.clock,
        )
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.savedGoalId) { state.savedGoalId?.let(onSaved) }

    Column(Modifier.fillMaxSize().testTag(TestTags.screen("goal_editor"))) {
        PockTopBar(title = stringResource(if (goalId == null) R.string.goal_new_title else R.string.goal_edit_title), onBack = onClose)
        when {
            state.isLoading -> LoadingState()
            state.notFound -> GoalNotFound()
            else -> GoalForm(state, viewModel)
        }
    }
}

@Composable
private fun GoalForm(state: GoalEditorUiState, viewModel: GoalEditorViewModel) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    // System photo picker: no storage permission needed (D5.7).
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { viewModel.onPhotoPicked(it.toString()) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = PockSpacing.screenHorizontal, vertical = PockSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(PockSpacing.md),
    ) {
        val titleError = state.titleError?.let { goalTitleErrorText(it) }
        OutlinedTextField(
            value = state.title,
            onValueChange = viewModel::onTitleChange,
            label = { Text(stringResource(R.string.field_goal_title)) },
            singleLine = true,
            isError = titleError != null,
            supportingText = { Text(titleError ?: "${state.title.trim().length}/${GoalValidator.MAX_TITLE_LENGTH}") },
            modifier = Modifier.fillMaxWidth().testTag("goal_title_field").semantics { if (titleError != null) error(titleError) },
        )

        val targetError = state.targetError?.let { amountErrorText(it) }
        OutlinedTextField(
            value = state.targetText,
            onValueChange = viewModel::onTargetChange,
            label = { Text(stringResource(R.string.field_goal_target)) },
            suffix = { Text(state.currencyCode) },
            textStyle = MaterialTheme.typography.headlineSmall.copy(textAlign = TextAlign.End),
            singleLine = true,
            isError = targetError != null,
            supportingText = targetError?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth().testTag("goal_target_field").semantics { if (targetError != null) error(targetError) },
        )

        Column {
            Text(stringResource(R.string.field_goal_date), style = MaterialTheme.typography.titleSmall)
            Text(
                state.targetDate?.let { DateFormatter.date(it) } ?: stringResource(R.string.goal_no_date),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.testTag("goal_date_value"),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(PockSpacing.sm)) {
                OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.testTag("goal_pick_date")) {
                    Text(stringResource(R.string.action_set_date))
                }
                if (state.targetDate != null) {
                    PockTextButton(onClick = { viewModel.onDateChange(null) }, modifier = Modifier.testTag("goal_remove_date")) {
                        Text(stringResource(R.string.action_remove_date))
                    }
                }
            }
            state.dateError?.let {
                Text(goalDateErrorText(it), color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(PockSpacing.sm)) {
            Text(stringResource(R.string.goal_photo_label), style = MaterialTheme.typography.titleSmall)
            if (state.isImageLoading) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.goal_photo_loading), style = MaterialTheme.typography.bodyMedium)
            } else if (state.imagePath != null) {
                GoalImage(state.imagePath, state.title, progressPercent = 100, height = 180.dp, maxSidePx = 1080)
            }
            if (state.imageFailed) {
                Text(
                    stringResource(R.string.goal_photo_failed),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("goal_photo_failed"),
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(PockSpacing.sm)) {
                OutlinedButton(
                    onClick = { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    enabled = !state.isImageLoading,
                    modifier = Modifier.testTag("goal_choose_photo"),
                ) {
                    Text(stringResource(if (state.imagePath == null) R.string.action_choose_photo else R.string.action_change_photo))
                }
                if (state.imagePath != null) {
                    PockTextButton(onClick = viewModel::removePhoto, modifier = Modifier.testTag("goal_remove_photo")) {
                        Text(stringResource(R.string.action_remove_photo))
                    }
                }
            }
            Text(stringResource(R.string.goal_photo_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (state.saveFailed) Text(stringResource(R.string.error_save_failed), color = MaterialTheme.colorScheme.onErrorContainer)
        PockSaveButton(
            text = stringResource(R.string.action_save_goal),
            onClick = viewModel::save,
            enabled = !state.isSaving && !state.isImageLoading,
            modifier = Modifier.fillMaxWidth().testTag("save_goal"),
        )
        Spacer(Modifier.height(PockSpacing.lg))
    }

    if (showDatePicker) {
        GoalDatePicker(
            selected = state.targetDate ?: state.today,
            today = state.today,
            onPick = { viewModel.onDateChange(it); showDatePicker = false },
            onDismiss = { showDatePicker = false },
        )
    }
}

/** R7.1: a target date is today or later. The picker works in UTC midnights. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalDatePicker(selected: LocalDate, today: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val lastYear = today.year + 50
    val selectable = remember(today) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = !utcMillisToDate(utcTimeMillis).isBefore(today)
            override fun isSelectableYear(year: Int): Boolean = year in today.year..lastYear
        }
    }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = maxOf(selected, today).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        yearRange = today.year..lastYear,
        selectableDates = selectable,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            PockTextButton(onClick = { pickerState.selectedDateMillis?.let { onPick(utcMillisToDate(it)) } ?: onDismiss() }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { PockTextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    ) {
        DatePicker(state = pickerState)
    }
}

private fun utcMillisToDate(millis: Long): LocalDate = java.time.Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
