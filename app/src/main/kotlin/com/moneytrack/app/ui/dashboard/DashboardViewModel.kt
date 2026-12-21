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
import com.moneytrack.app.domain.util.runCatchingCancellable
import com.moneytrack.app.ui.model.BudgetAlertLevel
import com.moneytrack.app.ui.model.BudgetUiModel
import com.moneytrack.app.ui.model.CategoryExpenseSlice
import com.moneytrack.app.ui.model.Formatters
import com.moneytrack.app.ui.model.TransactionUiModel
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
import kotlinx.coroutines.launch
import java.time.LocalDate

@Immutable
data class DashboardUiState(
    val isLoading: Boolean = false,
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

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    transactionRepository: TransactionRepository,
    budgetRepository: BudgetRepository,
    categoryRepository: CategoryRepository,
    private val currentDateProvider: () -> LocalDate = { LocalDate.now() },
    computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val currentDateFlow = MutableStateFlow(currentDateProvider())

    init {
        viewModelScope.launch {
            runCatchingCancellable { categoryRepository.ensureDefaultCategoriesSeeded() }
        }
    }

    fun refreshCurrentDate() {
        val today = currentDateProvider()
        if (currentDateFlow.value != today) {
            currentDateFlow.value = today
        }
    }

    private val selectedMonthYear = currentDateFlow
        .map { it.monthValue to it.year }
        .distinctUntilChanged()

    private val budgetsForCurrentMonth = selectedMonthYear.flatMapLatest { (month, year) ->
        budgetRepository.observeByMonthAndYear(month, year)
    }

    private val currentMonthTransactions = selectedMonthYear.flatMapLatest { (month, year) ->
        val startDate = LocalDate.of(year, month, 1)
        val startMillis = Formatters.localDateToMillis(startDate)
        val endMillis = Formatters.localDateToMillis(startDate.plusMonths(1))
        transactionRepository.observeBetweenDates(startMillis, endMillis)
    }

    private val allTimeTotals = combine(
        transactionRepository.observeTotalByType(TransactionType.INCOME),
        transactionRepository.observeTotalByType(TransactionType.EXPENSE)
    ) { totalIncome, totalExpense ->
        totalIncome - totalExpense
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        selectedMonthYear,
        allTimeTotals,
        currentMonthTransactions,
        transactionRepository.observeRecent(5),
        budgetsForCurrentMonth
    ) { (currentMonth, currentYear), totalBalance, monthlyTransactions, recentTxs, budgets ->
        var monthlyIncome = 0.0
        var monthlyExpense = 0.0
        val monthlyExpenseByCategory = LinkedHashMap<Long, MutableList<Transaction>>()

        for (tx in monthlyTransactions) {
            when (tx.type) {
                TransactionType.INCOME -> monthlyIncome += tx.amount
                TransactionType.EXPENSE -> {
                    monthlyExpense += tx.amount
                    monthlyExpenseByCategory.getOrPut(tx.category.id) { mutableListOf() }.add(tx)
                }
            }
        }
        val monthlyBalance = monthlyIncome - monthlyExpense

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

        val recentTransactions = recentTxs
            .sortedWith(
                compareByDescending<Transaction> { it.dateMillis }
                    .thenByDescending { it.id }
            )
            .take(5)
            .map { it.toUiModel() }

        val alertsCount = budgetUiModels.count { it.alertLevel != BudgetAlertLevel.NORMAL }

        DashboardUiState(
            isLoading = false,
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
                isLoading = true,
                currentMonthLabel = Formatters.formatMonthYear(
                    currentDateFlow.value.monthValue,
                    currentDateFlow.value.year
                )
            )
        )
}
