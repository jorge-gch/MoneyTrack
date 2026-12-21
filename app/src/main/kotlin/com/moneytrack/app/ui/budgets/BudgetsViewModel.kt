package com.moneytrack.app.ui.budgets

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneytrack.app.data.mapper.toUiModel
import com.moneytrack.app.data.repository.BudgetRepository
import com.moneytrack.app.data.repository.CategoryRepository
import com.moneytrack.app.data.repository.TransactionRepository
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.domain.util.AmountInputSanitizer
import com.moneytrack.app.domain.util.runCatchingCancellable
import com.moneytrack.app.ui.model.BudgetAlertLevel
import com.moneytrack.app.ui.model.BudgetUiModel
import com.moneytrack.app.ui.model.CategoryUiModel
import com.moneytrack.app.ui.model.Formatters
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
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

    val generalBudget: BudgetUiModel? = budgets.firstOrNull { it.isGeneral }

    val categoryBudgets: List<BudgetUiModel> = budgets.filterNot { it.isGeneral }

    val warning80Count: Int = budgets.count { it.alertLevel == BudgetAlertLevel.WARNING_80 }

    val alert90Count: Int = budgets.count { it.alertLevel == BudgetAlertLevel.ALERT_90 }

    val exceededCount: Int = budgets.count { it.alertLevel == BudgetAlertLevel.EXCEEDED_100 }

    val hasAnyAlert: Boolean = (warning80Count + alert90Count + exceededCount) > 0

    val willUpdateExistingSlot: Boolean =
        editingBudget == null && budgets.any { it.category?.id == draftCategoryId }
}

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetsViewModel(
    private val budgetRepository: BudgetRepository,
    transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository,
    computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val currentDateProvider: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {

    private val draftState = MutableStateFlow(BudgetsDraftState())

    init {
        viewModelScope.launch {
            runCatchingCancellable { categoryRepository.ensureDefaultCategoriesSeeded() }
        }
    }

    private val selectedMonthYear = draftState
        .map { it.selectedMonth to it.selectedYear }
        .distinctUntilChanged()

    private val budgetsForSelectedMonth = selectedMonthYear.flatMapLatest { (month, year) ->
        budgetRepository.observeByMonthAndYear(month, year)
    }

    private val transactionsForSelectedMonth = selectedMonthYear.flatMapLatest { (month, year) ->
        val startDate = LocalDate.of(year, month, 1)
        val startMillis = Formatters.localDateToMillis(startDate)
        val endMillis = Formatters.localDateToMillis(startDate.plusMonths(1))
        transactionRepository.observeBetweenDates(startMillis, endMillis)
    }

    val uiState: StateFlow<BudgetsUiState> = combine(
        draftState,
        budgetsForSelectedMonth,
        transactionsForSelectedMonth,
        categoryRepository.observeByType(TransactionType.EXPENSE)
    ) { draft, budgets, monthTransactions, expenseCategories ->
        var totalMonthlyExpense = 0.0
        val expenseByCategory = HashMap<Long, Double>()
        for (tx in monthTransactions) {
            if (tx.type == TransactionType.EXPENSE) {
                totalMonthlyExpense += tx.amount
                expenseByCategory[tx.category.id] = (expenseByCategory[tx.category.id] ?: 0.0) + tx.amount
            }
        }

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
        val now = currentDateProvider()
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
                draftLimitText = AmountInputSanitizer.formatEditable(budget.limitAmount),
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
        val sanitized = AmountInputSanitizer.sanitize(limitText)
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
            limit > AmountInputSanitizer.MAX_AMOUNT ->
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
            runCatchingCancellable {
                budgetRepository.saveBudget(
                    id = editing?.id ?: 0L,
                    categoryId = targetCategoryId,
                    limitAmount = limit,
                    month = state.selectedMonth,
                    year = state.selectedYear
                )
            }.onSuccess {
                draftState.update {
                    it.copy(
                        isDialogOpen = false,
                        editingBudget = null,
                        limitError = null,
                        isProcessing = false,
                        statusMessage = if (wasUpdate) "Presupuesto actualizado" else "Presupuesto creado"
                    )
                }
            }.onFailure {
                draftState.update {
                    it.copy(
                        isProcessing = false,
                        statusMessage = "No se pudo guardar el presupuesto"
                    )
                }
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
            runCatchingCancellable {
                budgetRepository.deleteBudget(budget.id)
            }.onSuccess {
                draftState.update {
                    it.copy(
                        pendingDeleteBudget = null,
                        isProcessing = false,
                        statusMessage = "Presupuesto \"${budget.title}\" eliminado"
                    )
                }
            }.onFailure {
                draftState.update {
                    it.copy(
                        pendingDeleteBudget = null,
                        isProcessing = false,
                        statusMessage = "No se pudo eliminar el presupuesto"
                    )
                }
            }
        }
    }

    fun consumeStatusMessage() {
        draftState.update { it.copy(statusMessage = null) }
    }
}
