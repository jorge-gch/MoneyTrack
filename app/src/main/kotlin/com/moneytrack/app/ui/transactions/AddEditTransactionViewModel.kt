package com.moneytrack.app.ui.transactions

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneytrack.app.data.mapper.toUiModel
import com.moneytrack.app.data.repository.CategoryRepository
import com.moneytrack.app.data.repository.TransactionRepository
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.domain.util.AmountInputSanitizer
import com.moneytrack.app.domain.util.runCatchingCancellable
import com.moneytrack.app.ui.model.CategoryUiModel
import com.moneytrack.app.ui.model.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

private data class TransactionFormDraft(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val transactionNotFound: Boolean = false,
    val isEditMode: Boolean = false,
    val transactionId: Long? = null,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountText: String = "",
    val description: String = "",
    val selectedCategoryId: Long? = null,
    val dateMillis: Long = Formatters.localDateToMillis(LocalDate.now()),
    val note: String = "",
    val amountError: String? = null,
    val descriptionError: String? = null,
    val categoryError: String? = null,
    val statusMessage: String? = null,
    val savedSuccess: Boolean = false
)

@Immutable
data class AddEditTransactionUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val transactionNotFound: Boolean = false,
    val isEditMode: Boolean = false,
    val transactionId: Long? = null,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountText: String = "",
    val description: String = "",
    val selectedCategoryId: Long? = null,
    val dateMillis: Long = Formatters.localDateToMillis(LocalDate.now()),
    val note: String = "",
    val availableCategories: List<CategoryUiModel> = emptyList(),
    val amountError: String? = null,
    val descriptionError: String? = null,
    val categoryError: String? = null,
    val statusMessage: String? = null,
    val savedSuccess: Boolean = false
)

class AddEditTransactionViewModel(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    private val draft = MutableStateFlow(TransactionFormDraft())
    private var initializedKey: String? = null

    init {
        viewModelScope.launch {
            runCatchingCancellable { categoryRepository.ensureDefaultCategoriesSeeded() }
        }
    }

    val uiState: StateFlow<AddEditTransactionUiState> = combine(
        draft,
        categoryRepository.observeAll()
    ) { currentDraft, allCategories ->
        val categoriesForType = allCategories
            .filter { it.type == currentDraft.type }
            .map { it.toUiModel() }

        val resolvedCategoryId = currentDraft.selectedCategoryId
            ?.takeIf { selectedId -> categoriesForType.any { it.id == selectedId } }
            ?: categoriesForType.firstOrNull()?.id

        AddEditTransactionUiState(
            isLoading = currentDraft.isLoading,
            isSaving = currentDraft.isSaving,
            transactionNotFound = currentDraft.transactionNotFound,
            isEditMode = currentDraft.isEditMode,
            transactionId = currentDraft.transactionId,
            type = currentDraft.type,
            amountText = currentDraft.amountText,
            description = currentDraft.description,
            selectedCategoryId = resolvedCategoryId,
            dateMillis = currentDraft.dateMillis,
            note = currentDraft.note,
            availableCategories = categoriesForType,
            amountError = currentDraft.amountError,
            descriptionError = currentDraft.descriptionError,
            categoryError = currentDraft.categoryError,
            statusMessage = currentDraft.statusMessage,
            savedSuccess = currentDraft.savedSuccess
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AddEditTransactionUiState()
    )

    fun initialize(transactionId: Long?, initialTypeName: String?) {
        val key = "${transactionId}_$initialTypeName"
        if (initializedKey == key) return
        initializedKey = key

        if (transactionId != null) {
            draft.value = TransactionFormDraft(
                isLoading = true,
                isEditMode = true,
                transactionId = transactionId
            )
            viewModelScope.launch {
                val existing = runCatchingCancellable { transactionRepository.getById(transactionId) }.getOrNull()
                if (existing != null) {
                    draft.value = TransactionFormDraft(
                        isLoading = false,
                        isEditMode = true,
                        transactionId = existing.id,
                        type = existing.type,
                        amountText = formatEditableAmount(existing.amount),
                        description = existing.description,
                        selectedCategoryId = existing.category.id,
                        dateMillis = existing.dateMillis,
                        note = existing.note
                    )
                } else {
                    draft.value = TransactionFormDraft(
                        isLoading = false,
                        transactionNotFound = true,
                        isEditMode = true,
                        transactionId = transactionId
                    )
                }
            }
        } else {
            val initialType = initialTypeName
                ?.let { runCatching { TransactionType.valueOf(it) }.getOrNull() }
                ?: TransactionType.EXPENSE
            draft.value = TransactionFormDraft(
                isEditMode = false,
                type = initialType
            )
        }
    }

    fun selectType(type: TransactionType) {
        draft.update {
            it.copy(
                type = type,
                selectedCategoryId = null,
                categoryError = null
            )
        }
    }

    fun updateAmount(value: String) {
        val sanitized = sanitizeAmountInput(value)
        draft.update { it.copy(amountText = sanitized, amountError = null) }
    }

    fun updateDescription(value: String) {
        draft.update { it.copy(description = value, descriptionError = null) }
    }

    fun selectCategory(categoryId: Long) {
        draft.update { it.copy(selectedCategoryId = categoryId, categoryError = null) }
    }

    fun updateDateMillis(dateMillis: Long) {
        draft.update { it.copy(dateMillis = dateMillis) }
    }

    fun updateNote(value: String) {
        val capped = if (value.length <= MAX_NOTE_LENGTH) value else value.take(MAX_NOTE_LENGTH)
        draft.update { it.copy(note = capped) }
    }

    fun saveTransaction() {
        val currentUi = uiState.value
        if (currentUi.isLoading || currentUi.isSaving || currentUi.transactionNotFound) return

        val parsedAmount = currentUi.amountText.replace(",", ".").toDoubleOrNull()
        val amountError = when {
            currentUi.amountText.isBlank() -> "Ingresa una cantidad"
            parsedAmount == null || !parsedAmount.isFinite() || parsedAmount <= 0.0 ->
                "Ingresa un monto válido mayor a 0"
            parsedAmount > MAX_TRANSACTION_AMOUNT ->
                "El monto supera el límite permitido"
            else -> null
        }

        val trimmedDescription = currentUi.description.trim()
        val descriptionError = when {
            trimmedDescription.isBlank() -> "Ingresa una descripción"
            trimmedDescription.length < MIN_DESCRIPTION_LENGTH ->
                "La descripción debe tener al menos $MIN_DESCRIPTION_LENGTH caracteres"
            trimmedDescription.length > MAX_DESCRIPTION_LENGTH ->
                "La descripción no puede superar $MAX_DESCRIPTION_LENGTH caracteres"
            else -> null
        }

        val categoryId = currentUi.selectedCategoryId
        val isCategoryValid = categoryId != null &&
            currentUi.availableCategories.any { it.id == categoryId }
        val categoryError = if (!isCategoryValid) {
            "Selecciona una categoría válida"
        } else {
            null
        }

        if (
            amountError != null ||
            descriptionError != null ||
            categoryError != null ||
            parsedAmount == null ||
            categoryId == null
        ) {
            draft.update {
                it.copy(
                    amountError = amountError,
                    descriptionError = descriptionError,
                    categoryError = categoryError
                )
            }
            return
        }

        draft.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            runCatchingCancellable {
                transactionRepository.insertTransaction(
                    id = currentUi.transactionId ?: 0L,
                    description = trimmedDescription,
                    amount = parsedAmount,
                    type = currentUi.type,
                    categoryId = categoryId,
                    dateMillis = currentUi.dateMillis,
                    note = currentUi.note.trim()
                )
            }.onSuccess {
                draft.update { it.copy(isSaving = false, savedSuccess = true) }
            }.onFailure {
                draft.update {
                    it.copy(
                        isSaving = false,
                        statusMessage = "No se pudo guardar la transacción"
                    )
                }
            }
        }
    }

    fun deleteTransaction() {
        val currentUi = uiState.value
        val id = currentUi.transactionId ?: return
        if (!currentUi.isEditMode || currentUi.isSaving) return
        draft.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            runCatchingCancellable {
                transactionRepository.deleteTransaction(id)
            }.onSuccess {
                draft.update { it.copy(isSaving = false, savedSuccess = true) }
            }.onFailure {
                draft.update {
                    it.copy(
                        isSaving = false,
                        statusMessage = "No se pudo eliminar la transacción"
                    )
                }
            }
        }
    }

    fun consumeSavedEvent() {
        draft.update { it.copy(savedSuccess = false) }
    }

    fun consumeStatusMessage() {
        draft.update { it.copy(statusMessage = null) }
    }

    companion object {
        const val MIN_DESCRIPTION_LENGTH = 2
        const val MAX_DESCRIPTION_LENGTH = 80
        const val MAX_NOTE_LENGTH = 250
        const val MAX_INTEGER_DIGITS = AmountInputSanitizer.MAX_INTEGER_DIGITS
        const val MAX_DECIMAL_DIGITS = AmountInputSanitizer.MAX_DECIMAL_DIGITS
        const val MAX_TRANSACTION_AMOUNT = AmountInputSanitizer.MAX_AMOUNT

        internal fun sanitizeAmountInput(raw: String): String =
            AmountInputSanitizer.sanitize(raw)

        internal fun formatEditableAmount(amount: Double): String =
            AmountInputSanitizer.formatEditable(amount)
    }
}
