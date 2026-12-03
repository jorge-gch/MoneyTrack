package com.moneytrack.app

import com.moneytrack.app.data.repository.TransactionRepository
import com.moneytrack.app.domain.model.Category
import com.moneytrack.app.domain.model.Transaction
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.ui.model.Formatters
import com.moneytrack.app.ui.model.StatisticsPeriod
import com.moneytrack.app.ui.statistics.StatisticsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class StatisticsModuleTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var transactionRepository: StatsTestTransactionRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        transactionRepository = StatsTestTransactionRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun computesPeriodTotalsMonthlyComparisonAndPercentageDistributionFromRealTransactions() = runTest {
        val today = LocalDate.now()
        val prevMonth = today.minusMonths(1)
        val fourMonthsAgo = today.minusMonths(4)

        // Current month: Income 2_000_000, Expenses: Food 300_000 + Transport 100_000 = 400_000
        transactionRepository.insertTransaction(
            description = "Salario",
            amount = 2_000_000.0,
            type = TransactionType.INCOME,
            categoryId = transactionRepository.salary.id,
            dateMillis = Formatters.localDateToMillis(today),
            note = ""
        )
        transactionRepository.insertTransaction(
            description = "Mercado",
            amount = 300_000.0,
            type = TransactionType.EXPENSE,
            categoryId = transactionRepository.food.id,
            dateMillis = Formatters.localDateToMillis(today.withDayOfMonth(1)),
            note = ""
        )
        transactionRepository.insertTransaction(
            description = "Transporte",
            amount = 100_000.0,
            type = TransactionType.EXPENSE,
            categoryId = transactionRepository.transport.id,
            dateMillis = Formatters.localDateToMillis(today.withDayOfMonth(minOf(15, today.lengthOfMonth()))),
            note = ""
        )

        // Previous month: Income 1_500_000, Expense: Housing 500_000
        transactionRepository.insertTransaction(
            description = "Freelance",
            amount = 1_500_000.0,
            type = TransactionType.INCOME,
            categoryId = transactionRepository.salary.id,
            dateMillis = Formatters.localDateToMillis(prevMonth),
            note = ""
        )
        transactionRepository.insertTransaction(
            description = "Arriendo",
            amount = 500_000.0,
            type = TransactionType.EXPENSE,
            categoryId = transactionRepository.housing.id,
            dateMillis = Formatters.localDateToMillis(prevMonth),
            note = ""
        )

        // 4 months ago: Expense 200_000 (excluded from LAST_3_MONTHS, included in LAST_6_MONTHS)
        transactionRepository.insertTransaction(
            description = "Viaje pasado",
            amount = 200_000.0,
            type = TransactionType.EXPENSE,
            categoryId = transactionRepository.transport.id,
            dateMillis = Formatters.localDateToMillis(fourMonthsAgo),
            note = ""
        )

        val vm = StatisticsViewModel(
            transactionRepository = transactionRepository,
            computeDispatcher = testDispatcher
        )
        val collectJob = backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        // Default: LAST_6_MONTHS
        assertEquals(StatisticsPeriod.LAST_6_MONTHS, vm.uiState.value.selectedPeriod)
        assertEquals(6, vm.uiState.value.monthlySeries.size)
        assertEquals(6, vm.uiState.value.expenseEvolutionSeries.size)
        assertEquals(3_500_000.0, vm.uiState.value.totalIncome, 0.0)
        assertEquals(1_100_000.0, vm.uiState.value.totalExpense, 0.0)
        assertEquals(2_400_000.0, vm.uiState.value.balance, 0.0)

        // Current month expense (400k) vs previous month (500k) => -20%
        assertTrue(vm.uiState.value.hasPreviousMonthComparison)
        assertEquals(-20.0, vm.uiState.value.expenseChangePercentVsPrevious, 0.001)

        // Top expense categories in LAST_6_MONTHS: Vivienda 500k, Alimentación 300k, Transporte 300k
        assertEquals("Vivienda", vm.uiState.value.expenseSlices.first().category.name)

        // Switch to LAST_3_MONTHS: 4 months ago transaction excluded
        vm.selectPeriod(StatisticsPeriod.LAST_3_MONTHS)
        assertEquals(3, vm.uiState.value.monthlySeries.size)
        assertEquals(3_500_000.0, vm.uiState.value.totalIncome, 0.0)
        assertEquals(900_000.0, vm.uiState.value.totalExpense, 0.0)
        assertEquals(2_600_000.0, vm.uiState.value.balance, 0.0)

        // Switch to THIS_MONTH: weekly evolution series has 4 weeks and percentage is 75% Food / 25% Transport
        vm.selectPeriod(StatisticsPeriod.THIS_MONTH)
        assertEquals(1, vm.uiState.value.monthlySeries.size)
        assertEquals(4, vm.uiState.value.expenseEvolutionSeries.size)
        assertEquals(2_000_000.0, vm.uiState.value.totalIncome, 0.0)
        assertEquals(400_000.0, vm.uiState.value.totalExpense, 0.0)
        assertEquals(1_600_000.0, vm.uiState.value.balance, 0.0)
        assertEquals(1_600_000.0, vm.uiState.value.monthlySeries.single().balance, 0.0)

        val foodSlice = vm.uiState.value.expenseSlices.first { it.category.name == "Alimentación" }
        val transportSlice = vm.uiState.value.expenseSlices.first { it.category.name == "Transporte" }
        assertEquals(75f, foodSlice.percentage, 0.01f)
        assertEquals(25f, transportSlice.percentage, 0.01f)

        // Switch to ALL_TIME
        vm.selectPeriod(StatisticsPeriod.ALL_TIME)
        assertTrue(vm.uiState.value.monthlySeries.size >= 5)
        assertEquals(1_100_000.0, vm.uiState.value.totalExpense, 0.0)

        collectJob.cancel()
    }

    @Test
    fun handlesEmptyPreviousMonthAndReactiveDeletion() = runTest {
        val today = LocalDate.now()
        val vm = StatisticsViewModel(
            transactionRepository = transactionRepository,
            computeDispatcher = testDispatcher
        )
        val collectJob = backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        assertFalse(vm.uiState.value.hasPreviousMonthComparison)
        assertEquals(0.0, vm.uiState.value.totalExpense, 0.0)
        assertTrue(vm.uiState.value.expenseSlices.isEmpty())

        val txId = transactionRepository.insertTransaction(
            description = "Cena",
            amount = 80_000.0,
            type = TransactionType.EXPENSE,
            categoryId = transactionRepository.food.id,
            dateMillis = Formatters.localDateToMillis(today),
            note = ""
        )

        assertFalse(vm.uiState.value.hasPreviousMonthComparison)
        assertEquals(80_000.0, vm.uiState.value.currentMonthExpense, 0.0)
        assertEquals(1, vm.uiState.value.expenseSlices.size)

        transactionRepository.deleteTransaction(txId)
        assertEquals(0.0, vm.uiState.value.currentMonthExpense, 0.0)
        assertTrue(vm.uiState.value.expenseSlices.isEmpty())

        collectJob.cancel()
    }
}

private class StatsTestTransactionRepository : TransactionRepository {
    val food = Category(1L, "Alimentación", TransactionType.EXPENSE, "restaurant", 0xFFEA580C, true)
    val transport = Category(2L, "Transporte", TransactionType.EXPENSE, "directions_car", 0xFF0284C7, true)
    val housing = Category(3L, "Vivienda", TransactionType.EXPENSE, "home", 0xFF0F766E, true)
    val salary = Category(4L, "Salario", TransactionType.INCOME, "payments", 0xFF16A34A, true)

    private val categories = listOf(food, transport, housing, salary).associateBy { it.id }
    private var nextId = 1L
    private val transactionsFlow = MutableStateFlow<List<Transaction>>(emptyList())

    override fun observeAll(): Flow<List<Transaction>> = transactionsFlow

    override fun observeRecent(limit: Int): Flow<List<Transaction>> =
        transactionsFlow.map { it.take(limit) }

    override fun observeBetweenDates(startMillis: Long, endMillis: Long): Flow<List<Transaction>> =
        transactionsFlow.map { list -> list.filter { it.dateMillis in startMillis until endMillis } }

    override fun observeTotalByType(type: TransactionType): Flow<Double> =
        transactionsFlow.map { list -> list.filter { it.type == type }.sumOf { it.amount } }

    override fun observeTotalByTypeInRange(
        type: TransactionType,
        startMillis: Long,
        endMillis: Long
    ): Flow<Double> = transactionsFlow.map { list ->
        list.filter { it.type == type && it.dateMillis in startMillis until endMillis }
            .sumOf { it.amount }
    }

    override suspend fun getById(id: Long): Transaction? =
        transactionsFlow.value.firstOrNull { it.id == id }

    override suspend fun insertTransaction(
        id: Long,
        description: String,
        amount: Double,
        type: TransactionType,
        categoryId: Long,
        dateMillis: Long,
        note: String
    ): Long {
        val category = requireNotNull(categories[categoryId])
        val targetId = if (id == 0L) nextId++ else id
        val tx = Transaction(
            id = targetId,
            description = description,
            amount = amount,
            type = type,
            category = category,
            dateMillis = dateMillis,
            note = note
        )
        transactionsFlow.update { current -> current.filterNot { it.id == targetId } + tx }
        return targetId
    }

    override suspend fun saveTransaction(transaction: Transaction): Long =
        insertTransaction(
            id = transaction.id,
            description = transaction.description,
            amount = transaction.amount,
            type = transaction.type,
            categoryId = transaction.category.id,
            dateMillis = transaction.dateMillis,
            note = transaction.note
        )

    override suspend fun deleteTransaction(id: Long) {
        transactionsFlow.update { current -> current.filterNot { it.id == id } }
    }

    override suspend fun reassignCategory(fromCategoryId: Long, toCategoryId: Long) = Unit
}
