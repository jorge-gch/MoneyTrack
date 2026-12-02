package com.moneytrack.app.ui.dashboard

import androidx.lifecycle.ViewModel
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.ui.model.BudgetUiModel
import com.moneytrack.app.ui.model.CategoryExpenseSlice
import com.moneytrack.app.ui.model.Formatters
import com.moneytrack.app.ui.model.SampleFinanceData
import com.moneytrack.app.ui.model.TransactionUiModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

data class DashboardUiState(
    val currentMonthLabel: String = "",
    val totalBalance: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val monthlyExpense: Double = 0.0,
    val monthlyBalance: Double = 0.0,
    val recentTransactions: List<TransactionUiModel> = emptyList(),
    val expenseSummarySlices: List<CategoryExpenseSlice> = emptyList(),
    val highlightedBudgets: List<BudgetUiModel> = emptyList()
)

class DashboardViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(createSampleState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private fun createSampleState(): DashboardUiState {
        val now = LocalDate.now()
        val transactions = SampleFinanceData.sampleTransactions
        val income = transactions
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amount }
        val expense = transactions
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }
        val monthlyBalance = income - expense

        return DashboardUiState(
            currentMonthLabel = Formatters.formatMonthYear(now.monthValue, now.year),
            totalBalance = 8_450_000.0 + monthlyBalance,
            monthlyIncome = income,
            monthlyExpense = expense,
            monthlyBalance = monthlyBalance,
            recentTransactions = transactions.take(5),
            expenseSummarySlices = SampleFinanceData.expenseSlices.take(4),
            highlightedBudgets = SampleFinanceData.sampleBudgets.take(3)
        )
    }
}
