package com.moneytrack.app.ui.statistics

import androidx.lifecycle.ViewModel
import com.moneytrack.app.ui.model.CategoryExpenseSlice
import com.moneytrack.app.ui.model.MonthlyComparisonPoint
import com.moneytrack.app.ui.model.SampleFinanceData
import com.moneytrack.app.ui.model.StatisticsPeriod
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class StatisticsUiState(
    val selectedPeriod: StatisticsPeriod = StatisticsPeriod.LAST_6_MONTHS,
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val balance: Double = 0.0,
    val expenseChangePercentVsPrevious: Double = -6.9,
    val monthlySeries: List<MonthlyComparisonPoint> = SampleFinanceData.monthlySeries,
    val expenseSlices: List<CategoryExpenseSlice> = SampleFinanceData.expenseSlices
)

class StatisticsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(buildState(StatisticsPeriod.LAST_6_MONTHS))
    val uiState: StateFlow<StatisticsUiState> = _uiState.asStateFlow()

    fun selectPeriod(period: StatisticsPeriod) {
        _uiState.update { buildState(period) }
    }

    private fun buildState(period: StatisticsPeriod): StatisticsUiState {
        val allPoints = SampleFinanceData.monthlySeries
        val series = when (period) {
            StatisticsPeriod.THIS_MONTH -> allPoints.takeLast(1)
            StatisticsPeriod.LAST_3_MONTHS -> allPoints.takeLast(3)
            StatisticsPeriod.LAST_6_MONTHS -> allPoints
            StatisticsPeriod.THIS_YEAR -> allPoints
        }
        val income = series.sumOf { it.income }
        val expense = series.sumOf { it.expense }
        val delta = if (allPoints.size >= 2) {
            val current = allPoints.last().expense
            val prev = allPoints[allPoints.lastIndex - 1].expense
            if (prev > 0) ((current - prev) / prev) * 100.0 else 0.0
        } else {
            0.0
        }

        return StatisticsUiState(
            selectedPeriod = period,
            totalIncome = income,
            totalExpense = expense,
            balance = income - expense,
            expenseChangePercentVsPrevious = delta,
            monthlySeries = series,
            expenseSlices = SampleFinanceData.expenseSlices
        )
    }
}
