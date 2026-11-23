package com.pockbloom.app.feature.transactions

import com.pockbloom.app.core.designsystem.component.PockTextButton
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pockbloom.app.R
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.core.designsystem.PockSpacing
import com.pockbloom.app.core.designsystem.component.ErrorState
import com.pockbloom.app.core.designsystem.component.LoadingState
import com.pockbloom.app.core.designsystem.component.PockCard
import com.pockbloom.app.core.designsystem.component.PockPrimaryButton
import com.pockbloom.app.core.designsystem.component.PockTopBar
import com.pockbloom.app.di.appContainer
import com.pockbloom.app.domain.model.Category
import com.pockbloom.app.domain.validation.CategoryEmojiError
import com.pockbloom.app.domain.validation.CategoryNameError

private val EMOJI_SUGGESTIONS = listOf("🍔", "☕", "🚌", "🎮", "📚", "🎵", "👟", "🎁", "💄", "🏋️", "🐶", "💡", "💵", "🪙", "💼", "✨")

/** Category management (FINANCIAL_RULES R5). Reached from Profile. */
@Composable
fun CategoriesScreen(onClose: () -> Unit) {
    val container = appContainer()
    val viewModel: CategoriesViewModel = viewModel { CategoriesViewModel(container.categoryRepository, container.saveCategory) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var pendingRemoval by rememberSaveable { mutableStateOf<Long?>(null) }

    Box(Modifier.fillMaxSize().testTag(TestTags.screen("categories"))) {
        Column(Modifier.fillMaxSize()) {
            PockTopBar(title = stringResource(R.string.categories_title), onBack = onClose)
            when (val s = state) {
                CategoriesUiState.Loading -> LoadingState()
                CategoriesUiState.Error -> ErrorState(stringResource(R.string.state_error_message), onRetry = onClose)
                is CategoriesUiState.Content -> {
                    val messageText = s.message?.let { messageText(it) }
                    LaunchedEffect(s.message) {
                        if (messageText != null) {
                            snackbar.showSnackbar(messageText)
                            viewModel.messageShown()
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = PockSpacing.screenHorizontal, vertical = PockSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(PockSpacing.md),
                    ) {
                        TransactionTypeSelector(selected = s.type, onSelect = viewModel::selectType)
                        PockCard(Modifier.fillMaxWidth()) {
                            s.active.forEach { c ->
                                CategoryRow(c, onEdit = { viewModel.startEdit(c) }, onRemove = { pendingRemoval = c.id })
                            }
                        }
                        PockPrimaryButton(
                            text = stringResource(R.string.category_add),
                            onClick = viewModel::startAdd,
                            modifier = Modifier.fillMaxWidth().testTag("add_category"),
                        )
                        if (s.archived.isNotEmpty()) {
                            Text(
                                stringResource(R.string.categories_archived),
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.semantics { heading() },
                            )
                            PockCard(Modifier.fillMaxWidth()) {
                                s.archived.forEach { c ->
                                    Text("${c.emoji} ${c.name}", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = PockSpacing.sm))
                                }
                            }
                        }
                    }
                    s.editor?.let { CategoryEditorDialog(it, viewModel) }
                    pendingRemoval?.let { id ->
                        val category = s.active.firstOrNull { it.id == id }
                        if (category == null) {
                            pendingRemoval = null
                        } else {
                            AlertDialog(
                                onDismissRequest = { pendingRemoval = null },
                                title = { Text(stringResource(R.string.category_delete_title, category.name)) },
                                text = { Text(stringResource(R.string.category_delete_message)) },
                                confirmButton = {
                                    PockTextButton(
                                        onClick = { viewModel.remove(id); pendingRemoval = null },
                                        modifier = Modifier.testTag("confirm_remove_category"),
                                    ) { Text(stringResource(R.string.action_delete)) }
                                },
                                dismissButton = { PockTextButton(onClick = { pendingRemoval = null }) { Text(stringResource(R.string.action_cancel)) } },
                            )
                        }
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(PockSpacing.md))
    }
}

@Composable
private fun CategoryRow(category: Category, onEdit: () -> Unit, onRemove: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("category_row_${category.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(category.emoji, style = MaterialTheme.typography.titleLarge)
        Column(Modifier.weight(1f).padding(horizontal = PockSpacing.md)) {
            Text(category.name, style = MaterialTheme.typography.bodyLarge)
            if (category.isProtected) {
                Text(stringResource(R.string.category_protected), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_category_${category.id}")) {
            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.category_edit_cd, category.name))
        }
        if (!category.isProtected) {
            IconButton(onClick = onRemove, modifier = Modifier.testTag("remove_category_${category.id}")) {
                Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.category_delete_cd, category.name))
            }
        }
    }
}

@Composable
private fun CategoryEditorDialog(editor: CategoryEditor, viewModel: CategoriesViewModel) {
    val nameError = editor.validation?.nameError?.let {
        stringResource(
            when (it) {
                CategoryNameError.EMPTY -> R.string.error_category_name_empty
                CategoryNameError.TOO_LONG -> R.string.error_category_name_too_long
                CategoryNameError.DUPLICATE -> R.string.error_category_name_duplicate
            },
        )
    }
    val emojiError = editor.validation?.emojiError?.let {
        stringResource(
            when (it) {
                CategoryEmojiError.EMPTY -> R.string.error_category_emoji_empty
                CategoryEmojiError.INVALID -> R.string.error_category_emoji_invalid
            },
        )
    }
    AlertDialog(
        onDismissRequest = viewModel::dismissEditor,
        title = { Text(stringResource(if (editor.editingId == null) R.string.category_add else R.string.category_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(PockSpacing.sm)) {
                OutlinedTextField(
                    value = editor.name,
                    onValueChange = viewModel::onNameChange,
                    label = { Text(stringResource(R.string.category_name)) },
                    isError = nameError != null,
                    supportingText = nameError?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("category_name_field"),
                )
                OutlinedTextField(
                    value = editor.emoji,
                    onValueChange = viewModel::onEmojiChange,
                    label = { Text(stringResource(R.string.category_emoji)) },
                    isError = emojiError != null,
                    supportingText = emojiError?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("category_emoji_field"),
                )
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(PockSpacing.xs)) {
                    EMOJI_SUGGESTIONS.forEach { e ->
                        AssistChip(onClick = { viewModel.onEmojiChange(e) }, label = { Text(e) })
                    }
                }
            }
        },
        confirmButton = {
            PockTextButton(onClick = viewModel::saveEditor, modifier = Modifier.testTag("save_category")) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { PockTextButton(onClick = viewModel::dismissEditor) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun messageText(message: CategoryMessage): String = stringResource(
    when (message) {
        CategoryMessage.DELETED -> R.string.category_deleted
        CategoryMessage.ARCHIVED -> R.string.category_archived
        CategoryMessage.PROTECTED -> R.string.category_protected_message
        CategoryMessage.FAILED -> R.string.error_save_failed
    },
)
