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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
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

@OptIn(ExperimentalCoroutinesApi::class)
class StatisticsViewModel(
    private val transactionRepository: TransactionRepository,
    computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val currentDateProvider: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow(StatisticsPeriod.LAST_6_MONTHS)

    val uiState: StateFlow<StatisticsUiState> = selectedPeriod
        .flatMapLatest { period ->
            val now = currentDateProvider()
            val currentYm = YearMonth.of(now.year, now.monthValue)
            val sourceFlow = observeTransactionsForPeriod(period, currentYm)
            sourceFlow.map { transactions ->
                computeStatistics(
                    transactions = transactions,
                    period = period,
                    currentYm = currentYm
                )
            }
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

    private fun observeTransactionsForPeriod(
        period: StatisticsPeriod,
        currentYm: YearMonth
    ) = if (period == StatisticsPeriod.ALL_TIME) {
        transactionRepository.observeAll()
    } else {
        val previousYm = currentYm.minusMonths(1)
        val rangeStartYm = when (period) {
            StatisticsPeriod.THIS_MONTH -> previousYm
            StatisticsPeriod.LAST_3_MONTHS -> currentYm.minusMonths(2)
            StatisticsPeriod.LAST_6_MONTHS -> currentYm.minusMonths(5)
            StatisticsPeriod.THIS_YEAR -> minOf(YearMonth.of(currentYm.year, 1), previousYm)
            StatisticsPeriod.ALL_TIME -> previousYm
        }
        val startMillis = Formatters.localDateToMillis(rangeStartYm.atDay(1))
        val endMillis = Formatters.localDateToMillis(currentYm.plusMonths(1).atDay(1))
        transactionRepository.observeBetweenDates(startMillis, endMillis)
    }

    private fun computeStatistics(
        transactions: List<Transaction>,
        period: StatisticsPeriod,
        currentYm: YearMonth
    ): StatisticsUiState {
        val byMonth = HashMap<YearMonth, MutableList<Pair<Transaction, LocalDate>>>()
        var minYm: YearMonth? = null
        var maxYm: YearMonth? = null

        for (tx in transactions) {
            val date = Formatters.millisToLocalDate(tx.dateMillis)
            val ym = YearMonth.of(date.year, date.monthValue)
            byMonth.getOrPut(ym) { mutableListOf() }.add(tx to date)
            if (minYm == null || ym.isBefore(minYm)) minYm = ym
            if (maxYm == null || ym.isAfter(maxYm)) maxYm = ym
        }

        val monthBuckets = buildMonthBuckets(
            period = period,
            currentYm = currentYm,
            minTxYm = minYm,
            maxTxYm = maxYm
        )

        var totalIncome = 0.0
        var totalExpense = 0.0
        val expenseByCategory = LinkedHashMap<Long, MutableList<Transaction>>()

        val monthlySeries = monthBuckets.map { ym ->
            val monthEntries = byMonth[ym].orEmpty()
            var monthIncome = 0.0
            var monthExpense = 0.0
            for ((tx, _) in monthEntries) {
                when (tx.type) {
                    TransactionType.INCOME -> monthIncome += tx.amount
                    TransactionType.EXPENSE -> {
                        monthExpense += tx.amount
                        expenseByCategory.getOrPut(tx.category.id) { mutableListOf() }.add(tx)
                    }
                }
            }
            totalIncome += monthIncome
            totalExpense += monthExpense

            val displayLocale = Formatters.currentDisplayLocale()
            val monthLabel = ym.month
                .getDisplayName(TextStyle.SHORT, displayLocale)
                .replace(".", "")
                .replaceFirstChar { it.titlecase(displayLocale) }
            val label = if (period == StatisticsPeriod.ALL_TIME && ym.year != currentYm.year) {
                "$monthLabel ${ym.year % 100}"
            } else {
                monthLabel
            }
            MonthlyComparisonPoint(
                label = label,
                income = monthIncome,
                expense = monthExpense
            )
        }

        var currentMonthIncome = 0.0
        var currentMonthExpense = 0.0
        for ((tx, _) in byMonth[currentYm].orEmpty()) {
            when (tx.type) {
                TransactionType.INCOME -> currentMonthIncome += tx.amount
                TransactionType.EXPENSE -> currentMonthExpense += tx.amount
            }
        }

        val previousYm = currentYm.minusMonths(1)
        var previousMonthExpense = 0.0
        for ((tx, _) in byMonth[previousYm].orEmpty()) {
            if (tx.type == TransactionType.EXPENSE) {
                previousMonthExpense += tx.amount
            }
        }

        val hasPreviousComparison = previousMonthExpense > 0.0
        val deltaPercent = if (hasPreviousComparison) {
            ((currentMonthExpense - previousMonthExpense) / previousMonthExpense) * 100.0
        } else {
            0.0
        }

        val expenseEvolutionSeries = if (monthBuckets.size == 1) {
            buildWeeklySeriesForMonth(byMonth[monthBuckets.first()].orEmpty())
        } else {
            monthlySeries
        }

        val slices = if (totalExpense > 0.0) {
            expenseByCategory.values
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

        return StatisticsUiState(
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

    private fun buildMonthBuckets(
        period: StatisticsPeriod,
        currentYm: YearMonth,
        minTxYm: YearMonth?,
        maxTxYm: YearMonth?
    ): List<YearMonth> {
        return when (period) {
            StatisticsPeriod.THIS_MONTH -> listOf(currentYm)
            StatisticsPeriod.LAST_3_MONTHS -> (2L downTo 0L).map { currentYm.minusMonths(it) }
            StatisticsPeriod.LAST_6_MONTHS -> (5L downTo 0L).map { currentYm.minusMonths(it) }
            StatisticsPeriod.THIS_YEAR -> (1..currentYm.monthValue).map { month ->
                YearMonth.of(currentYm.year, month)
            }
            StatisticsPeriod.ALL_TIME -> {
                val minYm = minTxYm ?: currentYm
                val maxYm = maxOf(maxTxYm ?: currentYm, currentYm)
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
        monthEntries: List<Pair<Transaction, LocalDate>>
    ): List<MonthlyComparisonPoint> {
        val weekIncomes = DoubleArray(4)
        val weekExpenses = DoubleArray(4)

        for ((tx, date) in monthEntries) {
            val bucket = when (date.dayOfMonth) {
                in 1..7 -> 0
                in 8..14 -> 1
                in 15..21 -> 2
                else -> 3
            }
            when (tx.type) {
                TransactionType.INCOME -> weekIncomes[bucket] += tx.amount
                TransactionType.EXPENSE -> weekExpenses[bucket] += tx.amount
            }
        }

        return List(4) { index ->
            MonthlyComparisonPoint(
                label = Formatters.formatWeekLabel(index + 1),
                income = weekIncomes[index],
                expense = weekExpenses[index]
            )
        }
    }
}
