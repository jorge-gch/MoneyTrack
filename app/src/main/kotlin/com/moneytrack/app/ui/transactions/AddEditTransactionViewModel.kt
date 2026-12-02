package com.moneytrack.app.ui.transactions

import androidx.lifecycle.ViewModel
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.ui.model.CategoryUiModel
import com.moneytrack.app.ui.model.Formatters
import com.moneytrack.app.ui.model.SampleFinanceData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate

data class AddEditTransactionUiState(
    val isEditMode: Boolean = false,
    val transactionId: Long? = null,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountText: String = "",
    val description: String = "",
    val selectedCategoryId: Long = SampleFinanceData.expenseCategories.first().id,
    val dateMillis: Long = Formatters.localDateToMillis(LocalDate.now()),
    val note: String = "",
    val availableCategories: List<CategoryUiModel> = SampleFinanceData.expenseCategories,
    val amountError: String? = null,
    val descriptionError: String? = null,
    val savedSuccess: Boolean = false
)

class AddEditTransactionViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(AddEditTransactionUiState())
    val uiState: StateFlow<AddEditTransactionUiState> = _uiState.asStateFlow()

    private var initializedKey: String? = null

    fun initialize(transactionId: Long?, initialTypeName: String?) {
        val key = "${transactionId}_${initialTypeName}"
        if (initializedKey == key) return
        initializedKey = key

        val existing = transactionId?.let { id ->
            SampleFinanceData.sampleTransactions.firstOrNull { it.id == id }
        }
        if (existing != null) {
            val categoriesForType = categoriesFor(existing.type)
            _uiState.value = AddEditTransactionUiState(
                isEditMode = true,
                transactionId = existing.id,
                type = existing.type,
                amountText = existing.amount.toLong().toString(),
                description = existing.description,
                selectedCategoryId = existing.category.id,
                dateMillis = existing.dateMillis,
                note = existing.note,
                availableCategories = categoriesForType
            )
        } else {
            val initialType = initialTypeName
                ?.let { runCatching { TransactionType.valueOf(it) }.getOrNull() }
                ?: TransactionType.EXPENSE
            val categoriesForType = categoriesFor(initialType)
            _uiState.value = AddEditTransactionUiState(
                isEditMode = false,
                type = initialType,
                selectedCategoryId = categoriesForType.first().id,
                availableCategories = categoriesForType
            )
        }
    }

    fun selectType(type: TransactionType) {
        val categories = categoriesFor(type)
        _uiState.update {
            it.copy(
                type = type,
                availableCategories = categories,
                selectedCategoryId = categories.first().id
            )
        }
    }

    fun updateAmount(value: String) {
        val cleaned = value.filter { it.isDigit() || it == '.' || it == ',' }
        _uiState.update { it.copy(amountText = cleaned, amountError = null) }
    }

    fun updateDescription(value: String) {
        _uiState.update { it.copy(description = value, descriptionError = null) }
    }

    fun selectCategory(categoryId: Long) {
        _uiState.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun updateDateMillis(dateMillis: Long) {
        _uiState.update { it.copy(dateMillis = dateMillis) }
    }

    fun updateNote(value: String) {
        _uiState.update { it.copy(note = value) }
    }

    fun validateAndSavePreview() {
        val current = _uiState.value
        val parsedAmount = current.amountText.replace(",", ".").toDoubleOrNull()
        val amountError = if (parsedAmount == null || parsedAmount <= 0.0) {
            "Ingresa un monto válido mayor a 0"
        } else {
            null
        }
        val descriptionError = if (current.description.isBlank()) {
            "Ingresa una descripción"
        } else {
            null
        }

        if (amountError != null || descriptionError != null) {
            _uiState.update {
                it.copy(
                    amountError = amountError,
                    descriptionError = descriptionError
                )
            }
            return
        }

        _uiState.update { it.copy(savedSuccess = true) }
    }

    fun consumeSavedEvent() {
        _uiState.update { it.copy(savedSuccess = false) }
    }

    private fun categoriesFor(type: TransactionType): List<CategoryUiModel> {
        return when (type) {
            TransactionType.EXPENSE -> SampleFinanceData.expenseCategories
            TransactionType.INCOME -> SampleFinanceData.incomeCategories
        }
    }
}
