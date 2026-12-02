package com.moneytrack.app.ui.budgets

import androidx.lifecycle.ViewModel
import com.moneytrack.app.ui.model.BudgetUiModel
import com.moneytrack.app.ui.model.CategoryUiModel
import com.moneytrack.app.ui.model.Formatters
import com.moneytrack.app.ui.model.SampleFinanceData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate

data class BudgetsUiState(
    val selectedMonth: Int = LocalDate.now().monthValue,
    val selectedYear: Int = LocalDate.now().year,
    val budgets: List<BudgetUiModel> = SampleFinanceData.sampleBudgets,
    val expenseCategories: List<CategoryUiModel> = SampleFinanceData.expenseCategories,
    val isDialogOpen: Boolean = false,
    val editingBudget: BudgetUiModel? = null,
    val draftCategoryId: Long? = null, // null = general mensual
    val draftLimitText: String = "",
    val limitError: String? = null
) {
    val periodLabel: String
        get() = Formatters.formatMonthYear(selectedMonth, selectedYear)

    val generalBudget: BudgetUiModel?
        get() = budgets.firstOrNull { it.isGeneral }

    val categoryBudgets: List<BudgetUiModel>
        get() = budgets.filterNot { it.isGeneral }
}

class BudgetsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(BudgetsUiState())
    val uiState: StateFlow<BudgetsUiState> = _uiState.asStateFlow()

    fun previousMonth() {
        _uiState.update { state ->
            val prev = LocalDate.of(state.selectedYear, state.selectedMonth, 1).minusMonths(1)
            state.copy(selectedMonth = prev.monthValue, selectedYear = prev.year)
        }
    }

    fun nextMonth() {
        _uiState.update { state ->
            val next = LocalDate.of(state.selectedYear, state.selectedMonth, 1).plusMonths(1)
            state.copy(selectedMonth = next.monthValue, selectedYear = next.year)
        }
    }

    fun openCreateDialog() {
        _uiState.update {
            it.copy(
                isDialogOpen = true,
                editingBudget = null,
                draftCategoryId = it.expenseCategories.firstOrNull()?.id,
                draftLimitText = "",
                limitError = null
            )
        }
    }

    fun openEditDialog(budget: BudgetUiModel) {
        _uiState.update {
            it.copy(
                isDialogOpen = true,
                editingBudget = budget,
                draftCategoryId = budget.category?.id,
                draftLimitText = budget.limitAmount.toLong().toString(),
                limitError = null
            )
        }
    }

    fun dismissDialog() {
        _uiState.update { it.copy(isDialogOpen = false, limitError = null) }
    }

    fun updateDraftCategory(categoryId: Long?) {
        _uiState.update { it.copy(draftCategoryId = categoryId) }
    }

    fun updateDraftLimit(limitText: String) {
        _uiState.update {
            it.copy(
                draftLimitText = limitText.filter { ch -> ch.isDigit() },
                limitError = null
            )
        }
    }

    fun saveBudgetPreview() {
        val state = _uiState.value
        val limit = state.draftLimitText.toDoubleOrNull()
        if (limit == null || limit <= 0.0) {
            _uiState.update { it.copy(limitError = "Ingresa un monto límite válido") }
            return
        }

        val category = state.draftCategoryId?.let { id ->
            state.expenseCategories.firstOrNull { it.id == id }
        }

        val updated = if (state.editingBudget != null) {
            state.budgets.map { budget ->
                if (budget.id == state.editingBudget.id) {
                    budget.copy(category = category, limitAmount = limit)
                } else {
                    budget
                }
            }
        } else {
            val nextId = (state.budgets.maxOfOrNull { it.id } ?: 0L) + 1L
            state.budgets + BudgetUiModel(
                id = nextId,
                category = category,
                limitAmount = limit,
                spentAmount = 0.0,
                month = state.selectedMonth,
                year = state.selectedYear
            )
        }

        _uiState.update {
            it.copy(
                budgets = updated,
                isDialogOpen = false,
                limitError = null
            )
        }
    }
}
