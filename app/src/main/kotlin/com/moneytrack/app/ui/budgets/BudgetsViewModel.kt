package com.moneytrack.app.ui.budgets

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneytrack.app.data.mapper.toUiModel
import com.moneytrack.app.data.repository.BudgetRepository
import com.moneytrack.app.data.repository.CategoryRepository
import com.moneytrack.app.data.repository.TransactionRepository
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.ui.model.BudgetAlertLevel
import com.moneytrack.app.ui.model.BudgetUiModel
import com.moneytrack.app.ui.model.CategoryUiModel
import com.moneytrack.app.ui.model.Formatters
import com.moneytrack.app.ui.transactions.AddEditTransactionViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

private data class BudgetsDraftState(
    val selectedMonth: Int = LocalDate.now().monthValue,
    val selectedYear: Int = LocalDate.now().year,
    val isDialogOpen: Boolean = false,
    val editingBudget: BudgetUiModel? = null,
    val draftCategoryId: Long? = null,
    val draftLimitText: String = "",
    val limitError: String? = null,
    val pendingDeleteBudget: BudgetUiModel? = null,
    val isProcessing: Boolean = false,
    val statusMessage: String? = null
)

@Immutable
data class BudgetsUiState(
    val selectedMonth: Int = LocalDate.now().monthValue,
    val selectedYear: Int = LocalDate.now().year,
    val budgets: List<BudgetUiModel> = emptyList(),
    val expenseCategories: List<CategoryUiModel> = emptyList(),
    val totalMonthlyExpense: Double = 0.0,
    val isDialogOpen: Boolean = false,
    val editingBudget: BudgetUiModel? = null,
    val draftCategoryId: Long? = null,
    val draftLimitText: String = "",
    val limitError: String? = null,
    val pendingDeleteBudget: BudgetUiModel? = null,
    val isProcessing: Boolean = false,
    val statusMessage: String? = null
) {
    val periodLabel: String
        get() = Formatters.formatMonthYear(selectedMonth, selectedYear)

    val isCurrentMonth: Boolean
        get() {
            val now = LocalDate.now()
            return selectedMonth == now.monthValue && selectedYear == now.year
        }

    val generalBudget: BudgetUiModel?
        get() = budgets.firstOrNull { it.isGeneral }

    val categoryBudgets: List<BudgetUiModel>
        get() = budgets.filterNot { it.isGeneral }

    val warning80Count: Int
        get() = budgets.count { it.alertLevel == BudgetAlertLevel.WARNING_80 }

    val alert90Count: Int
        get() = budgets.count { it.alertLevel == BudgetAlertLevel.ALERT_90 }

    val exceededCount: Int
        get() = budgets.count { it.alertLevel == BudgetAlertLevel.EXCEEDED_100 }

    val hasAnyAlert: Boolean
        get() = (warning80Count + alert90Count + exceededCount) > 0

    val willUpdateExistingSlot: Boolean
        get() = editingBudget == null && budgets.any { it.category?.id == draftCategoryId }
}

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetsViewModel(
    private val budgetRepository: BudgetRepository,
    transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository,
    computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val draftState = MutableStateFlow(BudgetsDraftState())

    init {
        viewModelScope.launch {
            categoryRepository.ensureDefaultCategoriesSeeded()
        }
    }

    private val budgetsForSelectedMonth = draftState.flatMapLatest { state ->
        budgetRepository.observeByMonthAndYear(state.selectedMonth, state.selectedYear)
    }

    val uiState: StateFlow<BudgetsUiState> = combine(
        draftState,
        budgetsForSelectedMonth,
        transactionRepository.observeAll(),
        categoryRepository.observeByType(TransactionType.EXPENSE)
    ) { draft, budgets, transactions, expenseCategories ->
        val monthlyExpenses = transactions.filter { tx ->
            if (tx.type != TransactionType.EXPENSE) return@filter false
            val date = Formatters.millisToLocalDate(tx.dateMillis)
            date.monthValue == draft.selectedMonth && date.year == draft.selectedYear
        }

        val totalMonthlyExpense = monthlyExpenses.sumOf { it.amount }
        val expenseByCategory = monthlyExpenses
            .groupBy { it.category.id }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        val budgetUiModels = budgets.map { budget ->
            val spent = if (budget.category == null) {
                totalMonthlyExpense
            } else {
                expenseByCategory[budget.category.id] ?: 0.0
            }
            budget.toUiModel(spentAmount = spent)
        }

        BudgetsUiState(
            selectedMonth = draft.selectedMonth,
            selectedYear = draft.selectedYear,
            budgets = budgetUiModels,
            expenseCategories = expenseCategories.map { it.toUiModel() },
            totalMonthlyExpense = totalMonthlyExpense,
            isDialogOpen = draft.isDialogOpen,
            editingBudget = draft.editingBudget,
            draftCategoryId = draft.draftCategoryId,
            draftLimitText = draft.draftLimitText,
            limitError = draft.limitError,
            pendingDeleteBudget = draft.pendingDeleteBudget,
            isProcessing = draft.isProcessing,
            statusMessage = draft.statusMessage
        )
    }
        .flowOn(computeDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BudgetsUiState()
        )

    fun previousMonth() {
        draftState.update { state ->
            val prev = LocalDate.of(state.selectedYear, state.selectedMonth, 1).minusMonths(1)
            state.copy(selectedMonth = prev.monthValue, selectedYear = prev.year)
        }
    }

    fun nextMonth() {
        draftState.update { state ->
            val next = LocalDate.of(state.selectedYear, state.selectedMonth, 1).plusMonths(1)
            state.copy(selectedMonth = next.monthValue, selectedYear = next.year)
        }
    }

    fun goToCurrentMonth() {
        val now = LocalDate.now()
        draftState.update { it.copy(selectedMonth = now.monthValue, selectedYear = now.year) }
    }

    fun openCreateDialog() {
        val currentUi = uiState.value
        val defaultCategoryId = if (currentUi.generalBudget == null) {
            null
        } else {
            val usedCategoryIds = currentUi.categoryBudgets.mapNotNull { it.category?.id }.toSet()
            currentUi.expenseCategories.firstOrNull { it.id !in usedCategoryIds }?.id
                ?: currentUi.expenseCategories.firstOrNull()?.id
        }
        draftState.update {
            it.copy(
                isDialogOpen = true,
                editingBudget = null,
                draftCategoryId = defaultCategoryId,
                draftLimitText = "",
                limitError = null
            )
        }
    }

    fun openCreateGeneralDialog() {
        draftState.update {
            it.copy(
                isDialogOpen = true,
                editingBudget = null,
                draftCategoryId = null,
                draftLimitText = "",
                limitError = null
            )
        }
    }

    fun openEditDialog(budget: BudgetUiModel) {
        draftState.update {
            it.copy(
                isDialogOpen = true,
                editingBudget = budget,
                draftCategoryId = budget.category?.id,
                draftLimitText = AddEditTransactionViewModel.formatEditableAmount(budget.limitAmount),
                limitError = null
            )
        }
    }

    fun dismissDialog() {
        draftState.update { it.copy(isDialogOpen = false, editingBudget = null, limitError = null) }
    }

    fun updateDraftCategory(categoryId: Long?) {
        if (draftState.value.editingBudget != null) return
        draftState.update { it.copy(draftCategoryId = categoryId) }
    }

    fun updateDraftLimit(limitText: String) {
        val sanitized = AddEditTransactionViewModel.sanitizeAmountInput(limitText)
        draftState.update {
            it.copy(
                draftLimitText = sanitized,
                limitError = null
            )
        }
    }

    fun saveBudget() {
        val state = draftState.value
        if (state.isProcessing) return

        val limit = state.draftLimitText.replace(",", ".").toDoubleOrNull()
        val limitError = when {
            state.draftLimitText.isBlank() -> "Ingresa un monto límite"
            limit == null || !limit.isFinite() || limit <= 0.0 ->
                "Ingresa un monto límite válido mayor a 0"
            limit > AddEditTransactionViewModel.MAX_TRANSACTION_AMOUNT ->
                "El monto supera el límite permitido"
            else -> null
        }

        if (limitError != null || limit == null) {
            draftState.update { it.copy(limitError = limitError) }
            return
        }

        val editing = state.editingBudget
        val targetCategoryId = editing?.category?.id ?: state.draftCategoryId
        val wasUpdate = editing != null || uiState.value.willUpdateExistingSlot

        draftState.update { it.copy(isProcessing = true) }
        viewModelScope.launch {
            budgetRepository.saveBudget(
                id = editing?.id ?: 0L,
                categoryId = targetCategoryId,
                limitAmount = limit,
                month = state.selectedMonth,
                year = state.selectedYear
            )
            draftState.update {
                it.copy(
                    isDialogOpen = false,
                    editingBudget = null,
                    limitError = null,
                    isProcessing = false,
                    statusMessage = if (wasUpdate) "Presupuesto actualizado" else "Presupuesto creado"
                )
            }
        }
    }

    fun requestDeleteBudget(budget: BudgetUiModel) {
        draftState.update {
            it.copy(
                isDialogOpen = false,
                editingBudget = null,
                pendingDeleteBudget = budget
            )
        }
    }

    fun dismissDeleteDialog() {
        draftState.update { it.copy(pendingDeleteBudget = null) }
    }

    fun confirmDeleteBudget() {
        val state = draftState.value
        val budget = state.pendingDeleteBudget ?: return
        if (state.isProcessing) return

        draftState.update { it.copy(isProcessing = true) }
        viewModelScope.launch {
            budgetRepository.deleteBudget(budget.id)
            draftState.update {
                it.copy(
                    pendingDeleteBudget = null,
                    isProcessing = false,
                    statusMessage = "Presupuesto \"${budget.title}\" eliminado"
                )
            }
        }
    }

    fun consumeStatusMessage() {
        draftState.update { it.copy(statusMessage = null) }
    }
}
