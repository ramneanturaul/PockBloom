package com.pockbloom.app.feature.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pockbloom.app.domain.model.Category
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.money.MoneyInput
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.repository.CategoryRepository
import com.pockbloom.app.domain.repository.TransactionRepository
import com.pockbloom.app.domain.repository.UserSettingsRepository
import com.pockbloom.app.domain.usecase.SaveTransactionResult
import com.pockbloom.app.domain.usecase.SaveTransactionUseCase
import com.pockbloom.app.domain.validation.TransactionInput
import com.pockbloom.app.domain.validation.TransactionValidation
import com.pockbloom.app.domain.validation.TransactionValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

/** Everything the add/edit form shows. */
data class TransactionFormUiState(
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val isEditing: Boolean = false,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountText: String = "",
    val categoryId: Long? = null,
    val date: LocalDate = LocalDate.MIN,
    val today: LocalDate = LocalDate.MIN,
    val description: String = "",
    val currencyCode: String = SupportedCurrency.DEFAULT.code,
    val categories: List<Category> = emptyList(),
    /** Null until the first save attempt; then errors update live as the user corrects them. */
    val validation: TransactionValidation? = null,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
    val saved: Boolean = false,
)

private data class FormFields(
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountText: String = "",
    val categoryId: Long? = null,
    val date: LocalDate,
    val description: String = "",
    val currencyCode: String = SupportedCurrency.DEFAULT.code,
    /** The category the edited transaction had; stays selectable even if archived (R5.6). */
    val originalCategoryId: Long? = null,
    val showErrors: Boolean = false,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
    val saved: Boolean = false,
)

class AddEditTransactionViewModel(
    private val transactionId: String?,
    private val saveTransaction: SaveTransactionUseCase,
    private val transactions: TransactionRepository,
    categories: CategoryRepository,
    private val settings: UserSettingsRepository,
    private val clock: Clock,
    /** Type of a new transaction; ignored when editing. */
    private val initialType: TransactionType = TransactionType.EXPENSE,
    /** R12.2: "Record this expense" opens the form prefilled; the user still has to save. Ignored when editing. */
    private val prefillAmount: String = "",
    private val prefillDescription: String = "",
) : ViewModel() {

    private val fields = MutableStateFlow(FormFields(date = LocalDate.now(clock)))

    private val allCategories: StateFlow<List<Category>?> =
        categories.observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val uiState: StateFlow<TransactionFormUiState> =
        combine(fields, allCategories) { f, all ->
            val today = LocalDate.now(clock)
            val available = selectable(all.orEmpty(), f.type, f.originalCategoryId)
            TransactionFormUiState(
                notFound = f.notFound,
                isEditing = transactionId != null,
                type = f.type,
                amountText = f.amountText,
                categoryId = f.categoryId,
                date = f.date,
                today = today,
                description = f.description,
                currencyCode = f.currencyCode,
                isLoading = f.isLoading || all == null,
                categories = available,
                validation = if (f.showErrors) validate(f, today, available) else null,
                isSaving = f.isSaving,
                saveFailed = f.saveFailed,
                saved = f.saved,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionFormUiState())

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        val userSettings = settings.settings.first()
        if (transactionId == null) {
            val available = selectable(awaitCategories(), initialType, null)
            val remembered = userSettings.lastCategoryFor(initialType)?.takeIf { id -> available.any { it.id == id } }
            fields.update {
                it.copy(
                    isLoading = false,
                    type = initialType,
                    amountText = prefillAmount.take(MAX_AMOUNT_INPUT),
                    description = prefillDescription.take(TransactionValidator.MAX_DESCRIPTION_LENGTH),
                    categoryId = remembered,
                    currencyCode = userSettings.activeCurrency.code,
                )
            }
            return
        }
        val existing = transactions.getById(transactionId)
        fields.update {
            if (existing == null) {
                it.copy(isLoading = false, notFound = true)
            } else {
                it.copy(
                    isLoading = false,
                    type = existing.type,
                    amountText = MoneyInput.toInputText(existing.amount),
                    categoryId = existing.categoryId,
                    originalCategoryId = existing.categoryId,
                    date = existing.occurredDate,
                    description = existing.description.orEmpty(),
                    currencyCode = existing.currencyCode,
                )
            }
        }
    }

    /** Switching type picks the last category used for that type, if it is still available (R4.4). */
    fun onTypeChange(type: TransactionType) {
        if (type == fields.value.type) return
        viewModelScope.launch {
            val last = settings.settings.first().lastCategoryFor(type)
            fields.update { f ->
                val available = selectable(allCategories.value.orEmpty(), type, f.originalCategoryId)
                f.copy(type = type, categoryId = last?.takeIf { id -> available.any { it.id == id } })
            }
        }
    }

    private suspend fun awaitCategories(): List<Category> = allCategories.first { it != null }.orEmpty()

    fun onAmountChange(text: String) = fields.update { it.copy(amountText = text.take(MAX_AMOUNT_INPUT)) }
    fun onCategorySelect(id: Long) = fields.update { it.copy(categoryId = id) }
    fun onDateChange(date: LocalDate) = fields.update { it.copy(date = date) }
    fun onDescriptionChange(text: String) =
        fields.update { it.copy(description = text.take(TransactionValidator.MAX_DESCRIPTION_LENGTH + 20)) }

    fun save() {
        val f = fields.value
        if (f.isSaving || f.isLoading || f.notFound) return
        fields.update { it.copy(showErrors = true, isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            val result = try {
                saveTransaction(f.type, f.toInput(), transactionId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fields.update { it.copy(isSaving = false, saveFailed = true) }
                return@launch
            }
            fields.update {
                when (result) {
                    is SaveTransactionResult.Saved -> it.copy(isSaving = false, saved = true)
                    is SaveTransactionResult.Invalid -> it.copy(isSaving = false)
                    SaveTransactionResult.NotFound -> it.copy(isSaving = false, notFound = true)
                }
            }
        }
    }

    private fun validate(f: FormFields, today: LocalDate, available: List<Category>): TransactionValidation {
        val base = TransactionValidator.validate(f.toInput(), today)
        return if (available.any { it.id == f.categoryId }) base else base.copy(categoryMissing = true)
    }

    private fun selectable(all: List<Category>, type: TransactionType, originalId: Long?) =
        all.filter { it.type == type && (it.isPickable || it.id == originalId) }

    private fun FormFields.toInput() = TransactionInput(amountText, categoryId, date, description)

    private companion object {
        const val MAX_AMOUNT_INPUT = 16
    }
}
