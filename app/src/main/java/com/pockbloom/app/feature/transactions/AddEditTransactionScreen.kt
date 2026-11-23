package com.pockbloom.app.feature.transactions

import com.pockbloom.app.core.designsystem.component.PockTextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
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
import com.pockbloom.app.core.designsystem.component.PockPrimaryButton
import com.pockbloom.app.core.designsystem.component.PockSaveButton
import com.pockbloom.app.core.designsystem.component.PockTopBar
import com.pockbloom.app.core.util.DateFormatter
import com.pockbloom.app.di.appContainer
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.validation.TransactionValidator
import java.time.LocalDate
import java.time.ZoneOffset

/** Quick-add and edit form (product plan §4 "Add Expense"; FINANCIAL_RULES R4). */
@Composable
fun AddEditTransactionScreen(
    transactionId: String?,
    onClose: () -> Unit,
    startAsIncome: Boolean = false,
    prefillAmount: String = "",
    prefillDescription: String = "",
) {
    val container = appContainer()
    val viewModel: AddEditTransactionViewModel = viewModel {
        AddEditTransactionViewModel(
            transactionId = transactionId,
            initialType = if (startAsIncome) TransactionType.INCOME else TransactionType.EXPENSE,
            saveTransaction = container.saveTransaction,
            transactions = container.transactionRepository,
            categories = container.categoryRepository,
            settings = container.userSettingsRepository,
            clock = container.clock.clock,
            prefillAmount = prefillAmount,
            prefillDescription = prefillDescription,
        )
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) { if (state.saved) onClose() }

    Column(modifier = Modifier.fillMaxSize().testTag(TestTags.screen("add_transaction"))) {
        PockTopBar(
            title = stringResource(if (state.isEditing) R.string.edit_transaction_title else R.string.add_transaction_title),
            onBack = onClose,
        )
        when {
            state.isLoading -> LoadingState()
            state.notFound -> EmptyState(
                emoji = "🔍",
                title = stringResource(R.string.transaction_not_found),
                message = "",
                actionText = stringResource(R.string.action_back),
                onAction = onClose,
            )
            else -> TransactionForm(state, viewModel)
        }
    }
}

@Composable
private fun TransactionForm(state: TransactionFormUiState, viewModel: AddEditTransactionViewModel) {
    val validation = state.validation
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = PockSpacing.screenHorizontal, vertical = PockSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(PockSpacing.md),
    ) {
        TransactionTypeSelector(selected = state.type, onSelect = viewModel::onTypeChange)

        val amountError = validation?.amountError?.let { amountErrorText(it) }
        OutlinedTextField(
            value = state.amountText,
            onValueChange = viewModel::onAmountChange,
            label = { Text(stringResource(R.string.field_amount)) },
            suffix = { Text(state.currencyCode) },
            textStyle = MaterialTheme.typography.headlineMedium.copy(textAlign = TextAlign.End),
            singleLine = true,
            isError = amountError != null,
            supportingText = amountError?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("amount_field")
                .semantics { if (amountError != null) error(amountError) },
        )

        Text(stringResource(R.string.field_category), style = MaterialTheme.typography.titleSmall)
        if (state.categories.isEmpty()) {
            Text(stringResource(R.string.no_categories_for_type), style = MaterialTheme.typography.bodyMedium)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(PockSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(PockSpacing.xs),
        ) {
            state.categories.forEach { category ->
                FilterChip(
                    selected = category.id == state.categoryId,
                    onClick = { viewModel.onCategorySelect(category.id) },
                    label = { Text("${category.emoji} ${categoryLabel(category)}") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (state.type == TransactionType.INCOME) PockColors.FreshMint else PockColors.BloomLilac,
                    ),
                    modifier = Modifier.testTag("category_chip_${category.id}"),
                )
            }
        }
        if (validation?.categoryMissing == true) {
            Text(
                stringResource(R.string.error_category_missing),
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("category_error"),
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.field_date), style = MaterialTheme.typography.titleSmall)
                Text(
                    text = if (state.date == state.today) stringResource(R.string.date_today) + " · " + DateFormatter.date(state.date)
                    else DateFormatter.date(state.date),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.testTag("date_value"),
                )
            }
            OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.testTag("pick_date")) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
                Spacer(Modifier.padding(start = PockSpacing.xs))
                Text(stringResource(R.string.action_pick_date))
            }
        }
        validation?.dateError?.let {
            Text(dateErrorText(it), color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
        }

        val descriptionError = validation?.descriptionTooLong == true
        OutlinedTextField(
            value = state.description,
            onValueChange = viewModel::onDescriptionChange,
            label = { Text(stringResource(R.string.field_description)) },
            isError = descriptionError,
            supportingText = {
                Text(
                    if (descriptionError) stringResource(R.string.error_description_too_long)
                    else "${state.description.trim().length}/${TransactionValidator.MAX_DESCRIPTION_LENGTH}",
                )
            },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth().testTag("description_field"),
        )

        if (state.saveFailed) {
            Text(stringResource(R.string.error_save_failed), color = MaterialTheme.colorScheme.onErrorContainer)
        }
        val saveText = stringResource(if (state.type == TransactionType.INCOME) R.string.action_save_income else R.string.action_save_expense)
        val saveModifier = Modifier.fillMaxWidth().testTag("save_transaction")
        if (state.type == TransactionType.INCOME) {
            PockSaveButton(text = saveText, onClick = viewModel::save, enabled = !state.isSaving, modifier = saveModifier)
        } else {
            PockPrimaryButton(text = saveText, onClick = viewModel::save, enabled = !state.isSaving, modifier = saveModifier)
        }
        Spacer(Modifier.height(PockSpacing.lg))
    }

    if (showDatePicker) {
        TransactionDatePicker(
            selected = state.date,
            today = state.today,
            onPick = { viewModel.onDateChange(it); showDatePicker = false },
            onDismiss = { showDatePicker = false },
        )
    }
}

/** Only dates from 2000-01-01 up to today can be picked (R4.2, R4.3). The picker works in UTC midnights. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionDatePicker(
    selected: LocalDate,
    today: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val earliest = TransactionValidator.EARLIEST_DATE
    val selectable = remember(today) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val date = utcMillisToDate(utcTimeMillis)
                return !date.isAfter(today) && !date.isBefore(earliest)
            }

            override fun isSelectableYear(year: Int): Boolean = year in earliest.year..today.year
        }
    }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = selected.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        yearRange = earliest.year..today.year,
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

private fun utcMillisToDate(millis: Long): LocalDate =
    java.time.Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
