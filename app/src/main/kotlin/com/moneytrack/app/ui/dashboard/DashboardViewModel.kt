package com.moneytrack.app.ui.dashboard

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneytrack.app.data.mapper.toUiModel
import com.moneytrack.app.data.repository.BudgetRepository
import com.moneytrack.app.data.repository.CategoryRepository
import com.moneytrack.app.data.repository.TransactionRepository
import com.moneytrack.app.domain.model.Transaction
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.ui.model.BudgetAlertLevel
import com.moneytrack.app.ui.model.BudgetUiModel
import com.moneytrack.app.ui.model.CategoryExpenseSlice
import com.moneytrack.app.ui.model.Formatters
import com.moneytrack.app.ui.model.TransactionUiModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

@Immutable
data class DashboardUiState(
    val currentMonthLabel: String = Formatters.formatMonthYear(
        LocalDate.now().monthValue,
        LocalDate.now().year
    ),
    val totalBalance: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val monthlyExpense: Double = 0.0,
    val monthlyBalance: Double = 0.0,
    val recentTransactions: List<TransactionUiModel> = emptyList(),
    val expenseSummarySlices: List<CategoryExpenseSlice> = emptyList(),
    val highlightedBudgets: List<BudgetUiModel> = emptyList(),
    val activeBudgetAlertsCount: Int = 0
)

class DashboardViewModel(
    transactionRepository: TransactionRepository,
    budgetRepository: BudgetRepository,
    categoryRepository: CategoryRepository,
    currentDateProvider: () -> LocalDate = { LocalDate.now() },
    computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val currentDate = currentDateProvider()
    private val currentMonth = currentDate.monthValue
    private val currentYear = currentDate.year

    init {
        viewModelScope.launch {
            categoryRepository.ensureDefaultCategoriesSeeded()
        }
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        transactionRepository.observeAll(),
        budgetRepository.observeByMonthAndYear(currentMonth, currentYear)
    ) { transactions, budgets ->
        val totalIncomeAllTime = transactions
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amount }
        val totalExpenseAllTime = transactions
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }
        val totalBalance = totalIncomeAllTime - totalExpenseAllTime

        val currentMonthTransactions = transactions.filter { tx ->
            val date = Formatters.millisToLocalDate(tx.dateMillis)
            date.monthValue == currentMonth && date.year == currentYear
        }

        val monthlyIncome = currentMonthTransactions
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amount }
        val monthlyExpense = currentMonthTransactions
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }
        val monthlyBalance = monthlyIncome - monthlyExpense

        val monthlyExpenseByCategory = currentMonthTransactions
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.category.id }

        val slices = if (monthlyExpense > 0.0) {
            monthlyExpenseByCategory.values
                .map { group ->
                    val amount = group.sumOf { it.amount }
                    CategoryExpenseSlice(
                        category = group.first().category.toUiModel(),
                        amount = amount,
                        percentage = ((amount / monthlyExpense) * 100.0).toFloat()
                    )
                }
                .sortedByDescending { it.amount }
                .take(4)
        } else {
            emptyList()
        }

        val budgetUiModels = budgets
            .map { budget ->
                val spent = if (budget.category == null) {
                    monthlyExpense
                } else {
                    monthlyExpenseByCategory[budget.category.id]?.sumOf { it.amount } ?: 0.0
                }
                budget.toUiModel(spentAmount = spent)
            }
            .sortedWith(
                compareByDescending<BudgetUiModel> { it.alertLevel.ordinal }
                    .thenByDescending { if (it.isGeneral) 1 else 0 }
                    .thenByDescending { it.percentageInt }
                    .thenBy { it.id }
            )

        val recentTransactions = transactions
            .sortedWith(
                compareByDescending<Transaction> { it.dateMillis }
                    .thenByDescending { it.id }
            )
            .take(5)
            .map { it.toUiModel() }

        val alertsCount = budgetUiModels.count { it.alertLevel != BudgetAlertLevel.NORMAL }

        DashboardUiState(
            currentMonthLabel = Formatters.formatMonthYear(currentMonth, currentYear),
            totalBalance = totalBalance,
            monthlyIncome = monthlyIncome,
            monthlyExpense = monthlyExpense,
            monthlyBalance = monthlyBalance,
            recentTransactions = recentTransactions,
            expenseSummarySlices = slices,
            highlightedBudgets = budgetUiModels.take(3),
            activeBudgetAlertsCount = alertsCount
        )
    }
        .flowOn(computeDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DashboardUiState(
                currentMonthLabel = Formatters.formatMonthYear(currentMonth, currentYear)
            )
        )
}
