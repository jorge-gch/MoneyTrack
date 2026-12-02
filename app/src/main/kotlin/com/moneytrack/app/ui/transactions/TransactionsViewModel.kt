package com.moneytrack.app.ui.transactions

import androidx.lifecycle.ViewModel
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.ui.model.CategoryUiModel
import com.moneytrack.app.ui.model.Formatters
import com.moneytrack.app.ui.model.SampleFinanceData
import com.moneytrack.app.ui.model.TransactionUiModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate

enum class TransactionTypeFilter(val label: String) {
    ALL("Todos"),
    INCOME("Ingresos"),
    EXPENSE("Gastos")
}

data class TransactionsUiState(
    val allTransactions: List<TransactionUiModel> = SampleFinanceData.sampleTransactions,
    val filteredTransactions: List<TransactionUiModel> = SampleFinanceData.sampleTransactions,
    val categories: List<CategoryUiModel> = SampleFinanceData.allCategories,
    val searchQuery: String = "",
    val typeFilter: TransactionTypeFilter = TransactionTypeFilter.ALL,
    val selectedCategoryId: Long? = null,
    val selectedDateMillis: Long? = null,
    val selectedMonth: Int? = null,
    val selectedYear: Int? = null,
    val filteredIncome: Double = 0.0,
    val filteredExpense: Double = 0.0
) {
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() ||
            typeFilter != TransactionTypeFilter.ALL ||
            selectedCategoryId != null ||
            selectedDateMillis != null ||
            selectedMonth != null ||
            selectedYear != null
}

class TransactionsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(applyFilters(TransactionsUiState()))
    val uiState: StateFlow<TransactionsUiState> = _uiState.asStateFlow()

    fun updateSearchQuery(query: String) {
        _uiState.update { applyFilters(it.copy(searchQuery = query)) }
    }

    fun selectTypeFilter(filter: TransactionTypeFilter) {
        _uiState.update { state ->
            val resetCategory = state.selectedCategoryId?.let { catId ->
                val cat = state.categories.firstOrNull { it.id == catId }
                when (filter) {
                    TransactionTypeFilter.INCOME -> if (cat?.type == TransactionType.INCOME) catId else null
                    TransactionTypeFilter.EXPENSE -> if (cat?.type == TransactionType.EXPENSE) catId else null
                    TransactionTypeFilter.ALL -> catId
                }
            }
            applyFilters(state.copy(typeFilter = filter, selectedCategoryId = resetCategory))
        }
    }

    fun selectCategoryFilter(categoryId: Long?) {
        _uiState.update { applyFilters(it.copy(selectedCategoryId = categoryId)) }
    }

    fun selectDateFilter(dateMillis: Long?) {
        _uiState.update {
            applyFilters(
                it.copy(
                    selectedDateMillis = dateMillis,
                    selectedMonth = if (dateMillis != null) null else it.selectedMonth,
                    selectedYear = if (dateMillis != null) null else it.selectedYear
                )
            )
        }
    }

    fun selectMonthYear(month: Int?, year: Int?) {
        _uiState.update {
            applyFilters(
                it.copy(
                    selectedMonth = month,
                    selectedYear = year,
                    selectedDateMillis = if (month != null) null else it.selectedDateMillis
                )
            )
        }
    }

    fun clearFilters() {
        _uiState.update {
            applyFilters(
                it.copy(
                    searchQuery = "",
                    typeFilter = TransactionTypeFilter.ALL,
                    selectedCategoryId = null,
                    selectedDateMillis = null,
                    selectedMonth = null,
                    selectedYear = null
                )
            )
        }
    }

    private fun applyFilters(state: TransactionsUiState): TransactionsUiState {
        val selectedDate: LocalDate? = state.selectedDateMillis?.let(Formatters::millisToLocalDate)

        val result = state.allTransactions.filter { tx ->
            val matchesQuery = state.searchQuery.isBlank() ||
                tx.description.contains(state.searchQuery, ignoreCase = true) ||
                tx.category.name.contains(state.searchQuery, ignoreCase = true) ||
                tx.note.contains(state.searchQuery, ignoreCase = true)

            val matchesType = when (state.typeFilter) {
                TransactionTypeFilter.ALL -> true
                TransactionTypeFilter.INCOME -> tx.type == TransactionType.INCOME
                TransactionTypeFilter.EXPENSE -> tx.type == TransactionType.EXPENSE
            }

            val matchesCategory = state.selectedCategoryId == null || tx.category.id == state.selectedCategoryId

            val txDate = Formatters.millisToLocalDate(tx.dateMillis)
            val matchesDate = selectedDate == null || txDate == selectedDate
            val matchesMonthYear = (state.selectedMonth == null || txDate.monthValue == state.selectedMonth) &&
                (state.selectedYear == null || txDate.year == state.selectedYear)

            matchesQuery && matchesType && matchesCategory && matchesDate && matchesMonthYear
        }

        val income = result.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val expense = result.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }

        return state.copy(
            filteredTransactions = result,
            filteredIncome = income,
            filteredExpense = expense
        )
    }
}
