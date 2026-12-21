package com.moneytrack.app.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneytrack.app.data.mapper.toUiModel
import com.moneytrack.app.data.repository.CategoryRepository
import com.moneytrack.app.data.repository.TransactionRepository
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.domain.util.runCatchingCancellable
import com.moneytrack.app.ui.model.CategoryUiModel
import com.moneytrack.app.ui.model.Formatters
import com.moneytrack.app.ui.model.TransactionUiModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class TransactionTypeFilter(val label: String) {
    ALL("Todos"),
    INCOME("Ingresos"),
    EXPENSE("Gastos")
}

enum class TransactionSortOption(val label: String) {
    DATE_DESC("Más recientes"),
    DATE_ASC("Más antiguos"),
    AMOUNT_DESC("Mayor monto"),
    AMOUNT_ASC("Menor monto")
}

private data class TransactionFilterParams(
    val searchQuery: String = "",
    val typeFilter: TransactionTypeFilter = TransactionTypeFilter.ALL,
    val selectedCategoryId: Long? = null,
    val selectedDateMillis: Long? = null,
    val selectedMonth: Int? = null,
    val selectedYear: Int? = null,
    val sortOption: TransactionSortOption = TransactionSortOption.DATE_DESC
)

private data class MappedTransactionsSource(
    val allTransactions: List<TransactionUiModel>,
    val categories: List<CategoryUiModel>,
    val availableMonthYears: List<Pair<Int, Int>>
)

data class TransactionsUiState(
    val isLoading: Boolean = false,
    val allTransactions: List<TransactionUiModel> = emptyList(),
    val filteredTransactions: List<TransactionUiModel> = emptyList(),
    val categories: List<CategoryUiModel> = emptyList(),
    val filterableCategories: List<CategoryUiModel> = emptyList(),
    val availableMonthYears: List<Pair<Int, Int>> = emptyList(),
    val searchQuery: String = "",
    val typeFilter: TransactionTypeFilter = TransactionTypeFilter.ALL,
    val selectedCategoryId: Long? = null,
    val selectedDateMillis: Long? = null,
    val selectedMonth: Int? = null,
    val selectedYear: Int? = null,
    val sortOption: TransactionSortOption = TransactionSortOption.DATE_DESC,
    val filteredIncome: Double = 0.0,
    val filteredExpense: Double = 0.0,
    val filteredBalance: Double = 0.0,
    val statusMessage: String? = null,
    val canUndoDelete: Boolean = false
) {
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() ||
            typeFilter != TransactionTypeFilter.ALL ||
            selectedCategoryId != null ||
            selectedDateMillis != null ||
            selectedMonth != null ||
            selectedYear != null ||
            sortOption != TransactionSortOption.DATE_DESC
}

class TransactionsViewModel(
    private val transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository,
    computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val filterParams = MutableStateFlow(TransactionFilterParams())
    private val statusMessageFlow = MutableStateFlow<String?>(null)
    private val lastDeletedTransactionFlow = MutableStateFlow<TransactionUiModel?>(null)

    init {
        viewModelScope.launch {
            runCatchingCancellable { categoryRepository.ensureDefaultCategoriesSeeded() }
        }
    }

    private val mappedSourceFlow = combine(
        transactionRepository.observeAll(),
        categoryRepository.observeAll()
    ) { transactions, categories ->
        val txUiModels = transactions.map { it.toUiModel() }
        val categoryUiModels = categories.map { it.toUiModel() }
        MappedTransactionsSource(
            allTransactions = txUiModels,
            categories = categoryUiModels,
            availableMonthYears = buildAvailableMonthYears(txUiModels)
        )
    }

    val uiState: StateFlow<TransactionsUiState> = combine(
        mappedSourceFlow,
        filterParams,
        statusMessageFlow,
        lastDeletedTransactionFlow
    ) { source, params, statusMessage, lastDeleted ->
        val txUiModels = source.allTransactions
        val categoryUiModels = source.categories
        val filterableCategories = when (params.typeFilter) {
            TransactionTypeFilter.ALL -> categoryUiModels
            TransactionTypeFilter.INCOME -> categoryUiModels.filter { it.type == TransactionType.INCOME }
            TransactionTypeFilter.EXPENSE -> categoryUiModels.filter { it.type == TransactionType.EXPENSE }
        }

        val activeCategoryId = params.selectedCategoryId
            ?.takeIf { selectedId -> filterableCategories.any { it.id == selectedId } }

        val selectedDate: LocalDate? = params.selectedDateMillis?.let(Formatters::millisToLocalDate)
        val needsDateCheck = selectedDate != null ||
            params.selectedMonth != null ||
            params.selectedYear != null

        val filtered = txUiModels.filter { tx ->
            val matchesQuery = params.searchQuery.isBlank() ||
                tx.description.contains(params.searchQuery, ignoreCase = true) ||
                tx.category.name.contains(params.searchQuery, ignoreCase = true) ||
                tx.note.contains(params.searchQuery, ignoreCase = true)

            val matchesType = when (params.typeFilter) {
                TransactionTypeFilter.ALL -> true
                TransactionTypeFilter.INCOME -> tx.type == TransactionType.INCOME
                TransactionTypeFilter.EXPENSE -> tx.type == TransactionType.EXPENSE
            }

            val matchesCategory = activeCategoryId == null || tx.category.id == activeCategoryId

            val matchesDateAndMonth = if (needsDateCheck) {
                val txDate = Formatters.millisToLocalDate(tx.dateMillis)
                val matchesDate = selectedDate == null || txDate == selectedDate
                val matchesMonthYear = (params.selectedMonth == null || txDate.monthValue == params.selectedMonth) &&
                    (params.selectedYear == null || txDate.year == params.selectedYear)
                matchesDate && matchesMonthYear
            } else {
                true
            }

            matchesQuery && matchesType && matchesCategory && matchesDateAndMonth
        }

        val sorted = when (params.sortOption) {
            TransactionSortOption.DATE_DESC -> filtered.sortedWith(
                compareByDescending<TransactionUiModel> { it.dateMillis }
                    .thenByDescending { it.id }
            )
            TransactionSortOption.DATE_ASC -> filtered.sortedWith(
                compareBy<TransactionUiModel> { it.dateMillis }
                    .thenBy { it.id }
            )
            TransactionSortOption.AMOUNT_DESC -> filtered.sortedWith(
                compareByDescending<TransactionUiModel> { it.amount }
                    .thenByDescending { it.dateMillis }
                    .thenByDescending { it.id }
            )
            TransactionSortOption.AMOUNT_ASC -> filtered.sortedWith(
                compareBy<TransactionUiModel> { it.amount }
                    .thenByDescending { it.dateMillis }
                    .thenByDescending { it.id }
            )
        }

        var income = 0.0
        var expense = 0.0
        for (tx in sorted) {
            when (tx.type) {
                TransactionType.INCOME -> income += tx.amount
                TransactionType.EXPENSE -> expense += tx.amount
            }
        }

        TransactionsUiState(
            isLoading = false,
            allTransactions = txUiModels,
            filteredTransactions = sorted,
            categories = categoryUiModels,
            filterableCategories = filterableCategories,
            availableMonthYears = source.availableMonthYears,
            searchQuery = params.searchQuery,
            typeFilter = params.typeFilter,
            selectedCategoryId = activeCategoryId,
            selectedDateMillis = params.selectedDateMillis,
            selectedMonth = params.selectedMonth,
            selectedYear = params.selectedYear,
            sortOption = params.sortOption,
            filteredIncome = income,
            filteredExpense = expense,
            filteredBalance = income - expense,
            statusMessage = statusMessage,
            canUndoDelete = lastDeleted != null
        )
    }
        .flowOn(computeDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TransactionsUiState(isLoading = true)
        )

    fun updateSearchQuery(query: String) {
        filterParams.update { it.copy(searchQuery = query) }
    }

    fun selectTypeFilter(filter: TransactionTypeFilter) {
        val currentCategories = uiState.value.categories
        filterParams.update { params ->
            val resetCategory = params.selectedCategoryId?.let { catId ->
                val cat = currentCategories.firstOrNull { it.id == catId }
                when (filter) {
                    TransactionTypeFilter.INCOME -> if (cat?.type == TransactionType.INCOME) catId else null
                    TransactionTypeFilter.EXPENSE -> if (cat?.type == TransactionType.EXPENSE) catId else null
                    TransactionTypeFilter.ALL -> catId
                }
            }
            params.copy(typeFilter = filter, selectedCategoryId = resetCategory)
        }
    }

    fun selectCategoryFilter(categoryId: Long?) {
        filterParams.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun selectDateFilter(dateMillis: Long?) {
        filterParams.update {
            it.copy(
                selectedDateMillis = dateMillis,
                selectedMonth = if (dateMillis != null) null else it.selectedMonth,
                selectedYear = if (dateMillis != null) null else it.selectedYear
            )
        }
    }

    fun selectMonthYear(month: Int?, year: Int?) {
        filterParams.update {
            it.copy(
                selectedMonth = month,
                selectedYear = year,
                selectedDateMillis = if (month != null) null else it.selectedDateMillis
            )
        }
    }

    fun selectSortOption(option: TransactionSortOption) {
        filterParams.update { it.copy(sortOption = option) }
    }

    fun clearFilters() {
        filterParams.value = TransactionFilterParams()
    }

    fun deleteTransaction(transactionId: Long) {
        val snapshot = uiState.value.allTransactions.firstOrNull { it.id == transactionId }
        viewModelScope.launch {
            runCatchingCancellable {
                transactionRepository.deleteTransaction(transactionId)
            }.onSuccess {
                lastDeletedTransactionFlow.value = snapshot
                statusMessageFlow.value = "Transacción eliminada"
            }.onFailure {
                lastDeletedTransactionFlow.value = null
                statusMessageFlow.value = "No se pudo eliminar la transacción"
            }
        }
    }

    fun undoDeleteTransaction() {
        val toRestore = lastDeletedTransactionFlow.value ?: return
        lastDeletedTransactionFlow.value = null
        viewModelScope.launch {
            runCatchingCancellable {
                transactionRepository.insertTransaction(
                    id = 0L,
                    description = toRestore.description,
                    amount = toRestore.amount,
                    type = toRestore.type,
                    categoryId = toRestore.category.id,
                    dateMillis = toRestore.dateMillis,
                    note = toRestore.note
                )
            }.onFailure {
                statusMessageFlow.value = "No se pudo restaurar la transacción"
            }
        }
    }

    fun consumeStatusMessage() {
        statusMessageFlow.value = null
        lastDeletedTransactionFlow.value = null
    }

    private fun buildAvailableMonthYears(transactions: List<TransactionUiModel>): List<Pair<Int, Int>> {
        val now = LocalDate.now()
        val recent = (0L..5L).map { offset ->
            val date = now.minusMonths(offset)
            date.monthValue to date.year
        }
        val fromTransactions = transactions.map { tx ->
            val date = Formatters.millisToLocalDate(tx.dateMillis)
            date.monthValue to date.year
        }
        return (recent + fromTransactions)
            .distinct()
            .sortedWith(
                compareByDescending<Pair<Int, Int>> { it.second }
                    .thenByDescending { it.first }
            )
    }
}
