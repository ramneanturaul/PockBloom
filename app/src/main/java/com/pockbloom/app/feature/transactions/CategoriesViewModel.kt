package com.pockbloom.app.feature.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pockbloom.app.domain.model.Category
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.repository.CategoryRemoval
import com.pockbloom.app.domain.repository.CategoryRepository
import com.pockbloom.app.domain.usecase.SaveCategoryResult
import com.pockbloom.app.domain.usecase.SaveCategoryUseCase
import com.pockbloom.app.domain.validation.CategoryValidation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The add/rename dialog. [editingId] is null when adding. */
data class CategoryEditor(
    val type: TransactionType,
    val editingId: Long? = null,
    val name: String = "",
    val emoji: String = "",
    val validation: CategoryValidation? = null,
)

/** A one-off message after an action. */
enum class CategoryMessage { DELETED, ARCHIVED, PROTECTED, FAILED }

sealed interface CategoriesUiState {
    data object Loading : CategoriesUiState
    data object Error : CategoriesUiState
    data class Content(
        val type: TransactionType,
        val active: List<Category>,
        val archived: List<Category>,
        val editor: CategoryEditor?,
        val message: CategoryMessage?,
    ) : CategoriesUiState
}

class CategoriesViewModel(
    private val categories: CategoryRepository,
    private val saveCategory: SaveCategoryUseCase,
) : ViewModel() {

    private data class Local(
        val type: TransactionType = TransactionType.EXPENSE,
        val editor: CategoryEditor? = null,
        val message: CategoryMessage? = null,
    )

    private val local = MutableStateFlow(Local())

    val uiState: StateFlow<CategoriesUiState> =
        combine(categories.observeAll(), local) { all, l ->
            // "Starting balance" is a system record, not something the user manages (R5.4).
            val ofType = all.filter { it.type == l.type && (it.isPickable || it.isArchived) }
            CategoriesUiState.Content(
                type = l.type,
                active = ofType.filter { !it.isArchived },
                archived = ofType.filter { it.isArchived },
                editor = l.editor,
                message = l.message,
            ) as CategoriesUiState
        }
            .catch { emit(CategoriesUiState.Error) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CategoriesUiState.Loading)

    fun selectType(type: TransactionType) = local.update { it.copy(type = type) }
    fun startAdd() = local.update { it.copy(editor = CategoryEditor(type = it.type)) }
    fun startEdit(category: Category) =
        local.update { it.copy(editor = CategoryEditor(category.type, category.id, category.name, category.emoji)) }

    fun onNameChange(name: String) = local.update { l -> l.copy(editor = l.editor?.copy(name = name.take(40), validation = null)) }
    fun onEmojiChange(emoji: String) = local.update { l -> l.copy(editor = l.editor?.copy(emoji = emoji.take(16), validation = null)) }
    fun dismissEditor() = local.update { it.copy(editor = null) }
    fun messageShown() = local.update { it.copy(message = null) }

    fun saveEditor() {
        val editor = local.value.editor ?: return
        viewModelScope.launch {
            try {
                when (val result = saveCategory(editor.type, editor.name, editor.emoji, editor.editingId)) {
                    is SaveCategoryResult.Saved, SaveCategoryResult.NotFound -> local.update { it.copy(editor = null) }
                    is SaveCategoryResult.Invalid ->
                        local.update { l -> l.copy(editor = l.editor?.copy(validation = result.validation)) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                local.update { it.copy(message = CategoryMessage.FAILED) }
            }
        }
    }

    /** Called after the user confirmed. Deletes or archives (R5.6). */
    fun remove(id: Long) {
        viewModelScope.launch {
            val message = try {
                when (categories.remove(id)) {
                    CategoryRemoval.DELETED, CategoryRemoval.NOT_FOUND -> CategoryMessage.DELETED
                    CategoryRemoval.ARCHIVED -> CategoryMessage.ARCHIVED
                    CategoryRemoval.PROTECTED -> CategoryMessage.PROTECTED
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                CategoryMessage.FAILED
            }
            local.update { it.copy(message = message) }
        }
    }
}
