package com.moneytrack.app

import com.moneytrack.app.data.repository.BudgetRepository
import com.moneytrack.app.data.repository.CategoryRepository
import com.moneytrack.app.data.repository.TransactionRepository
import com.moneytrack.app.domain.model.Budget
import com.moneytrack.app.domain.model.Category
import com.moneytrack.app.domain.model.Transaction
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.ui.dashboard.DashboardViewModel
import com.moneytrack.app.ui.model.BudgetAlertLevel
import com.moneytrack.app.ui.model.Formatters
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardModuleTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var categoryRepository: DashboardTestCategoryRepository
    private lateinit var transactionRepository: DashboardTestTransactionRepository
    private lateinit var budgetRepository: DashboardTestBudgetRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        categoryRepository = DashboardTestCategoryRepository()
        transactionRepository = DashboardTestTransactionRepository(categoryRepository)
        budgetRepository = DashboardTestBudgetRepository(categoryRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun dashboardConnectsTransactionsAndBudgetsAndPrioritizesAlertingBudgets() = runTest {
        val referenceDate = LocalDate.of(2026, 12, 2)
        val prevMonthDate = referenceDate.minusMonths(1)

        val vm = DashboardViewModel(
            transactionRepository = transactionRepository,
            budgetRepository = budgetRepository,
            categoryRepository = categoryRepository,
            currentDateProvider = { referenceDate },
            computeDispatcher = testDispatcher
        )
        val collectJob = backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        // Seed budgets: General (2M), Food (200k), Transport (500k), Health (500k)
        budgetRepository.saveBudget(
            categoryId = null,
            limitAmount = 2_000_000.0,
            month = referenceDate.monthValue,
            year = referenceDate.year
        )
        budgetRepository.saveBudget(
            categoryId = categoryRepository.food.id,
            limitAmount = 200_000.0,
            month = referenceDate.monthValue,
            year = referenceDate.year
        )
        budgetRepository.saveBudget(
            categoryId = categoryRepository.transport.id,
            limitAmount = 500_000.0,
            month = referenceDate.monthValue,
            year = referenceDate.year
        )
        budgetRepository.saveBudget(
            categoryId = categoryRepository.health.id,
            limitAmount = 500_000.0,
            month = referenceDate.monthValue,
            year = referenceDate.year
        )

        // Previous month income (1M) + current month income (3M) + current month expenses (Food 190k -> 95%, Transport 50k -> 10%)
        transactionRepository.insertTransaction(
            description = "Saldo inicial",
            amount = 1_000_000.0,
            type = TransactionType.INCOME,
            categoryId = categoryRepository.salary.id,
            dateMillis = Formatters.localDateToMillis(prevMonthDate),
            note = ""
        )
        transactionRepository.insertTransaction(
            description = "Salario",
            amount = 3_000_000.0,
            type = TransactionType.INCOME,
            categoryId = categoryRepository.salary.id,
            dateMillis = Formatters.localDateToMillis(referenceDate),
            note = ""
        )
        val foodTxId = transactionRepository.insertTransaction(
            description = "Supermercado",
            amount = 190_000.0,
            type = TransactionType.EXPENSE,
            categoryId = categoryRepository.food.id,
            dateMillis = Formatters.localDateToMillis(referenceDate),
            note = ""
        )
        transactionRepository.insertTransaction(
            description = "Bus",
            amount = 50_000.0,
            type = TransactionType.EXPENSE,
            categoryId = categoryRepository.transport.id,
            dateMillis = Formatters.localDateToMillis(referenceDate.minusDays(1)),
            note = ""
        )

        val state = vm.uiState.value
        assertEquals(3_760_000.0, state.totalBalance, 0.0)
        assertEquals(3_000_000.0, state.monthlyIncome, 0.0)
        assertEquals(240_000.0, state.monthlyExpense, 0.0)
        assertEquals(2_760_000.0, state.monthlyBalance, 0.0)
        assertEquals(4, state.recentTransactions.size)
        assertEquals(2, state.expenseSummarySlices.size)

        // Food is at 95% (ALERT_90), so it should appear first in highlightedBudgets and count as 1 active alert
        assertEquals(3, state.highlightedBudgets.size)
        assertEquals("Alimentación", state.highlightedBudgets.first().title)
        assertEquals(BudgetAlertLevel.ALERT_90, state.highlightedBudgets.first().alertLevel)
        assertEquals(1, state.activeBudgetAlertsCount)

        // Delete Food expense -> totals, slices, and budget alerts recalculate automatically
        transactionRepository.deleteTransaction(foodTxId)
        val updatedState = vm.uiState.value
        assertEquals(3_950_000.0, updatedState.totalBalance, 0.0)
        assertEquals(50_000.0, updatedState.monthlyExpense, 0.0)
        assertEquals(2_950_000.0, updatedState.monthlyBalance, 0.0)
        assertEquals(0, updatedState.activeBudgetAlertsCount)
        assertEquals(1, updatedState.expenseSummarySlices.size)
        assertTrue(updatedState.highlightedBudgets.first().isGeneral)

        collectJob.cancel()
    }
}

private class DashboardTestCategoryRepository : CategoryRepository {
    val food = Category(1L, "Alimentación", TransactionType.EXPENSE, "restaurant", 0xFFEA580C, true)
    val transport = Category(2L, "Transporte", TransactionType.EXPENSE, "directions_car", 0xFF0284C7, true)
    val health = Category(3L, "Salud", TransactionType.EXPENSE, "medical_services", 0xFFDC2626, true)
    val salary = Category(4L, "Salario", TransactionType.INCOME, "payments", 0xFF16A34A, true)

    private val categories = listOf(food, transport, health, salary)
    private val categoriesFlow = MutableStateFlow(categories)

    override fun observeAll(): Flow<List<Category>> = categoriesFlow
    override fun observeByType(type: TransactionType): Flow<List<Category>> =
        categoriesFlow.map { list -> list.filter { it.type == type } }
    override suspend fun getById(id: Long): Category? = categories.firstOrNull { it.id == id }
    override suspend fun getAssociatedTransactionCount(categoryId: Long): Int = 0
    override suspend fun ensureDefaultCategoriesSeeded() = Unit
    override suspend fun saveCategory(category: Category): Long = category.id
    override suspend fun deleteCategory(categoryId: Long): Boolean = true
}

private class DashboardTestTransactionRepository(
    private val categoryRepository: DashboardTestCategoryRepository
) : TransactionRepository {
    private var nextId = 1L
    private val transactionsFlow = MutableStateFlow<List<Transaction>>(emptyList())

    override fun observeAll(): Flow<List<Transaction>> = transactionsFlow
    override fun observeRecent(limit: Int): Flow<List<Transaction>> = transactionsFlow.map { it.take(limit) }
    override fun observeBetweenDates(startMillis: Long, endMillis: Long): Flow<List<Transaction>> =
        transactionsFlow.map { list -> list.filter { it.dateMillis in startMillis until endMillis } }
    override fun observeTotalByType(type: TransactionType): Flow<Double> =
        transactionsFlow.map { list -> list.filter { it.type == type }.sumOf { it.amount } }
    override fun observeTotalByTypeInRange(type: TransactionType, startMillis: Long, endMillis: Long): Flow<Double> =
        transactionsFlow.map { list ->
            list.filter { it.type == type && it.dateMillis in startMillis until endMillis }.sumOf { it.amount }
        }
    override suspend fun getById(id: Long): Transaction? = transactionsFlow.value.firstOrNull { it.id == id }
    override suspend fun insertTransaction(
        id: Long,
        description: String,
        amount: Double,
        type: TransactionType,
        categoryId: Long,
        dateMillis: Long,
        note: String
    ): Long {
        val category = requireNotNull(categoryRepository.getById(categoryId))
        val targetId = if (id == 0L) nextId++ else id
        val tx = Transaction(targetId, description, amount, type, category, dateMillis, note)
        transactionsFlow.update { current -> current.filterNot { it.id == targetId } + tx }
        return targetId
    }
    override suspend fun saveTransaction(transaction: Transaction): Long =
        insertTransaction(
            transaction.id,
            transaction.description,
            transaction.amount,
            transaction.type,
            transaction.category.id,
            transaction.dateMillis,
            transaction.note
        )
    override suspend fun deleteTransaction(id: Long) {
        transactionsFlow.update { current -> current.filterNot { it.id == id } }
    }
    override suspend fun reassignCategory(fromCategoryId: Long, toCategoryId: Long) = Unit
}

private class DashboardTestBudgetRepository(
    private val categoryRepository: DashboardTestCategoryRepository
) : BudgetRepository {
    private var nextId = 1L
    private val budgetsFlow = MutableStateFlow<List<Budget>>(emptyList())

    override fun observeByMonthAndYear(month: Int, year: Int): Flow<List<Budget>> =
        budgetsFlow.map { list -> list.filter { it.month == month && it.year == year } }
    override fun observeAll(): Flow<List<Budget>> = budgetsFlow
    override suspend fun saveBudget(
        id: Long,
        categoryId: Long?,
        limitAmount: Double,
        month: Int,
        year: Int
    ): Long {
        val targetId = if (id == 0L) nextId++ else id
        val category = categoryId?.let { categoryRepository.getById(it) }
        val budget = Budget(targetId, category, limitAmount, month, year)
        budgetsFlow.update { current -> current.filterNot { it.id == targetId } + budget }
        return targetId
    }
    override suspend fun deleteBudget(id: Long) {
        budgetsFlow.update { current -> current.filterNot { it.id == id } }
    }
}
