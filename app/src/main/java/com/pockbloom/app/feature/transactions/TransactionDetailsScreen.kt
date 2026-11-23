package com.pockbloom.app.feature.transactions

import com.pockbloom.app.core.designsystem.component.PockTextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pockbloom.app.R
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.core.designsystem.PockSpacing
import com.pockbloom.app.core.designsystem.component.EmptyState
import com.pockbloom.app.core.designsystem.component.ErrorState
import com.pockbloom.app.core.designsystem.component.LoadingState
import com.pockbloom.app.core.designsystem.component.PockCard
import com.pockbloom.app.core.designsystem.component.PockPrimaryButton
import com.pockbloom.app.core.designsystem.component.PockSecondaryButton
import com.pockbloom.app.core.designsystem.component.PockTopBar
import com.pockbloom.app.core.util.DateFormatter
import com.pockbloom.app.di.appContainer

@Composable
fun TransactionDetailsScreen(transactionId: String, onEdit: (String) -> Unit, onClose: () -> Unit) {
    val container = appContainer()
    val viewModel: TransactionDetailsViewModel = viewModel {
        TransactionDetailsViewModel(transactionId, container.transactionRepository, container.categoryRepository)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val deleted by viewModel.deleted.collectAsStateWithLifecycle()
    val deleteFailed by viewModel.deleteFailed.collectAsStateWithLifecycle()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(deleted) { if (deleted) onClose() }

    Column(Modifier.fillMaxSize().testTag(TestTags.screen("transaction_details"))) {
        PockTopBar(title = stringResource(R.string.transaction_details_title), onBack = onClose)
        when (val s = state) {
            TransactionDetailsUiState.Loading -> LoadingState()
            TransactionDetailsUiState.Error -> ErrorState(stringResource(R.string.state_error_message), onRetry = onClose)
            TransactionDetailsUiState.NotFound -> if (!deleted) {
                EmptyState(
                    emoji = "🔍",
                    title = stringResource(R.string.transaction_not_found),
                    message = "",
                    actionText = stringResource(R.string.action_back),
                    onAction = onClose,
                )
            }
            is TransactionDetailsUiState.Content -> {
                val t = s.item.transaction
                val amount = signedAmount(t.type, t.amount, t.currencyCode)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = PockSpacing.screenHorizontal, vertical = PockSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(PockSpacing.md),
                ) {
                    PockCard(Modifier.fillMaxWidth()) {
                        Text("${s.item.category?.emoji ?: "📦"} ${categoryLabel(s.item.category)}", style = MaterialTheme.typography.titleMedium)
                        Text(amount, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.testTag("details_amount"))
                        DetailLine(stringResource(R.string.details_type), typeLabel(t.type))
                        DetailLine(stringResource(R.string.field_date), DateFormatter.date(t.occurredDate))
                        DetailLine(stringResource(R.string.details_description), t.description ?: stringResource(R.string.details_no_description))
                        DetailLine(stringResource(R.string.details_created), DateFormatter.dateTime(t.createdAt))
                        if (t.updatedAt != t.createdAt) DetailLine(stringResource(R.string.details_updated), DateFormatter.dateTime(t.updatedAt))
                    }
                    if (deleteFailed) Text(stringResource(R.string.error_save_failed), color = MaterialTheme.colorScheme.onErrorContainer)
                    PockPrimaryButton(
                        text = stringResource(R.string.action_edit),
                        onClick = { onEdit(t.id) },
                        modifier = Modifier.fillMaxWidth().testTag("edit_transaction"),
                    )
                    PockSecondaryButton(
                        text = stringResource(R.string.action_delete),
                        onClick = { confirmDelete = true },
                        modifier = Modifier.fillMaxWidth().testTag("delete_transaction"),
                    )
                }
                if (confirmDelete) {
                    AlertDialog(
                        onDismissRequest = { confirmDelete = false },
                        title = { Text(stringResource(R.string.delete_transaction_title)) },
                        text = { Text(stringResource(R.string.delete_transaction_message, amount)) },
                        confirmButton = {
                            PockTextButton(
                                onClick = { confirmDelete = false; viewModel.delete() },
                                modifier = Modifier.testTag("confirm_delete"),
                            ) { Text(stringResource(R.string.action_delete)) }
                        },
                        dismissButton = { PockTextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(top = PockSpacing.sm), horizontalArrangement = Arrangement.spacedBy(PockSpacing.md)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.4f))
        Text(value, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(0.6f))
    }
}
