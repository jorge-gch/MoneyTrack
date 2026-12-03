package com.moneytrack.app.ui.statistics

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneytrack.app.data.mapper.toUiModel
import com.moneytrack.app.data.repository.TransactionRepository
import com.moneytrack.app.domain.model.Transaction
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.ui.model.CategoryExpenseSlice
import com.moneytrack.app.ui.model.Formatters
import com.moneytrack.app.ui.model.MonthlyComparisonPoint
import com.moneytrack.app.ui.model.StatisticsPeriod
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Immutable
data class StatisticsUiState(
    val selectedPeriod: StatisticsPeriod = StatisticsPeriod.LAST_6_MONTHS,
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val balance: Double = 0.0,
    val currentMonthIncome: Double = 0.0,
    val currentMonthExpense: Double = 0.0,
    val currentMonthBalance: Double = 0.0,
    val previousMonthExpense: Double = 0.0,
    val hasPreviousMonthComparison: Boolean = false,
    val expenseChangePercentVsPrevious: Double = 0.0,
    val monthlySeries: List<MonthlyComparisonPoint> = emptyList(),
    val expenseEvolutionSeries: List<MonthlyComparisonPoint> = emptyList(),
    val expenseSlices: List<CategoryExpenseSlice> = emptyList()
)

class StatisticsViewModel(
    transactionRepository: TransactionRepository,
    computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow(StatisticsPeriod.LAST_6_MONTHS)
    private val spanishLocale: Locale = Locale.Builder().setLanguage("es").setRegion("CO").build()

    val uiState: StateFlow<StatisticsUiState> = combine(
        transactionRepository.observeAll(),
        selectedPeriod
    ) { transactions, period ->
        val now = LocalDate.now()
        val currentYm = YearMonth.of(now.year, now.monthValue)

        val monthBuckets = buildMonthBuckets(
            transactions = transactions,
            period = period,
            currentYm = currentYm
        )

        val monthlySeries = monthBuckets.map { ym ->
            val monthTx = transactions.filter { tx ->
                val date = Formatters.millisToLocalDate(tx.dateMillis)
                date.year == ym.year && date.monthValue == ym.monthValue
            }
            val monthLabel = ym.month
                .getDisplayName(TextStyle.SHORT, spanishLocale)
                .replace(".", "")
                .replaceFirstChar { it.titlecase(spanishLocale) }
            val label = if (period == StatisticsPeriod.ALL_TIME && ym.year != currentYm.year) {
                "$monthLabel ${ym.year % 100}"
            } else {
                monthLabel
            }
            MonthlyComparisonPoint(
                label = label,
                income = monthTx.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
                expense = monthTx.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
            )
        }

        val bucketSet = monthBuckets.toSet()
        val periodTransactions = transactions.filter { tx ->
            val date = Formatters.millisToLocalDate(tx.dateMillis)
            YearMonth.of(date.year, date.monthValue) in bucketSet
        }

        val totalIncome = periodTransactions
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amount }
        val totalExpense = periodTransactions
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }

        val currentMonthTx = transactions.filter { tx ->
            val date = Formatters.millisToLocalDate(tx.dateMillis)
            date.year == currentYm.year && date.monthValue == currentYm.monthValue
        }
        val currentMonthIncome = currentMonthTx
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amount }
        val currentMonthExpense = currentMonthTx
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }

        val previousYm = currentYm.minusMonths(1)
        val previousMonthExpense = transactions
            .filter { tx ->
                val date = Formatters.millisToLocalDate(tx.dateMillis)
                tx.type == TransactionType.EXPENSE &&
                    date.year == previousYm.year &&
                    date.monthValue == previousYm.monthValue
            }
            .sumOf { it.amount }

        val hasPreviousComparison = previousMonthExpense > 0.0
        val deltaPercent = if (hasPreviousComparison) {
            ((currentMonthExpense - previousMonthExpense) / previousMonthExpense) * 100.0
        } else {
            0.0
        }

        val expenseEvolutionSeries = if (monthBuckets.size == 1) {
            buildWeeklySeriesForMonth(
                transactions = transactions,
                targetMonth = monthBuckets.first()
            )
        } else {
            monthlySeries
        }

        val slices = if (totalExpense > 0.0) {
            periodTransactions
                .filter { it.type == TransactionType.EXPENSE }
                .groupBy { it.category.id }
                .values
                .map { group ->
                    val amount = group.sumOf { it.amount }
                    CategoryExpenseSlice(
                        category = group.first().category.toUiModel(),
                        amount = amount,
                        percentage = ((amount / totalExpense) * 100.0).toFloat()
                    )
                }
                .sortedByDescending { it.amount }
        } else {
            emptyList()
        }

        StatisticsUiState(
            selectedPeriod = period,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            balance = totalIncome - totalExpense,
            currentMonthIncome = currentMonthIncome,
            currentMonthExpense = currentMonthExpense,
            currentMonthBalance = currentMonthIncome - currentMonthExpense,
            previousMonthExpense = previousMonthExpense,
            hasPreviousMonthComparison = hasPreviousComparison,
            expenseChangePercentVsPrevious = deltaPercent,
            monthlySeries = monthlySeries,
            expenseEvolutionSeries = expenseEvolutionSeries,
            expenseSlices = slices
        )
    }
        .flowOn(computeDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = StatisticsUiState()
        )

    fun selectPeriod(period: StatisticsPeriod) {
        selectedPeriod.value = period
    }

    private fun buildMonthBuckets(
        transactions: List<Transaction>,
        period: StatisticsPeriod,
        currentYm: YearMonth
    ): List<YearMonth> {
        return when (period) {
            StatisticsPeriod.THIS_MONTH -> listOf(currentYm)
            StatisticsPeriod.LAST_3_MONTHS -> (2L downTo 0L).map { currentYm.minusMonths(it) }
            StatisticsPeriod.LAST_6_MONTHS -> (5L downTo 0L).map { currentYm.minusMonths(it) }
            StatisticsPeriod.THIS_YEAR -> (1..currentYm.monthValue).map { month ->
                YearMonth.of(currentYm.year, month)
            }
            StatisticsPeriod.ALL_TIME -> {
                val txMonths = transactions.map { tx ->
                    val date = Formatters.millisToLocalDate(tx.dateMillis)
                    YearMonth.of(date.year, date.monthValue)
                }
                val minYm = txMonths.minOrNull() ?: currentYm
                val maxYm = maxOf(txMonths.maxOrNull() ?: currentYm, currentYm)
                val boundedStart = maxOf(minYm, maxYm.minusMonths(23))
                val buckets = mutableListOf<YearMonth>()
                var cursor = boundedStart
                while (!cursor.isAfter(maxYm)) {
                    buckets += cursor
                    cursor = cursor.plusMonths(1)
                }
                buckets
            }
        }
    }

    private fun buildWeeklySeriesForMonth(
        transactions: List<Transaction>,
        targetMonth: YearMonth
    ): List<MonthlyComparisonPoint> {
        val weekRanges = listOf(
            "Sem 1" to (1..7),
            "Sem 2" to (8..14),
            "Sem 3" to (15..21),
            "Sem 4" to (22..31)
        )
        val monthTransactions = transactions.filter { tx ->
            val date = Formatters.millisToLocalDate(tx.dateMillis)
            date.year == targetMonth.year && date.monthValue == targetMonth.monthValue
        }
        return weekRanges.map { (label, days) ->
            val weekTx = monthTransactions.filter { tx ->
                val day = Formatters.millisToLocalDate(tx.dateMillis).dayOfMonth
                day in days
            }
            MonthlyComparisonPoint(
                label = label,
                income = weekTx.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
                expense = weekTx.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
            )
        }
    }
}
