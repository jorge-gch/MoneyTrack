package com.moneytrack.app

import com.moneytrack.app.data.repository.BudgetRepository
import com.moneytrack.app.data.repository.CategoryRepository
import com.moneytrack.app.data.repository.TransactionRepository
import com.moneytrack.app.domain.model.Budget
import com.moneytrack.app.domain.model.Category
import com.moneytrack.app.domain.model.Transaction
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.ui.budgets.BudgetsViewModel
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetsModuleTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var categoryRepository: BudgetTestCategoryRepository
    private lateinit var transactionRepository: BudgetTestTransactionRepository
    private lateinit var budgetRepository: InMemoryBudgetRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        categoryRepository = BudgetTestCategoryRepository()
        transactionRepository = BudgetTestTransactionRepository(categoryRepository)
        budgetRepository = InMemoryBudgetRepository(categoryRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun createsGeneralAndCategoryBudgetsAndValidatesLimit() = runTest {
        val vm = BudgetsViewModel(
            budgetRepository = budgetRepository,
            transactionRepository = transactionRepository,
            categoryRepository = categoryRepository,
            computeDispatcher = testDispatcher
        )
        val collectJob = backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        // Empty and zero limits produce validation errors
        vm.openCreateDialog()
        assertNull(vm.uiState.value.draftCategoryId) // General budget suggested first
        vm.saveBudget()
        assertNotNull(vm.uiState.value.limitError)

        vm.updateDraftLimit("0")
        vm.saveBudget()
        assertEquals("Ingresa un monto límite válido mayor a 0", vm.uiState.value.limitError)

        // Create general budget
        vm.updateDraftLimit("2000000")
        vm.saveBudget()
        assertFalse(vm.uiState.value.isDialogOpen)
        assertNotNull(vm.uiState.value.generalBudget)
        assertEquals(2_000_000.0, vm.uiState.value.generalBudget?.limitAmount ?: 0.0, 0.0)

        // Next create dialog defaults to an unused expense category
        vm.openCreateDialog()
        assertEquals(categoryRepository.foodCategoryId, vm.uiState.value.draftCategoryId)
        vm.updateDraftLimit("500000.50")
        vm.saveBudget()

        assertEquals(1, vm.uiState.value.categoryBudgets.size)
        val foodBudget = vm.uiState.value.categoryBudgets.single()
        assertEquals(500_000.5, foodBudget.limitAmount, 0.0)
        assertEquals("Alimentación", foodBudget.title)

        collectJob.cancel()
    }

    @Test
    fun triggersVisualAlertsAt80_90_And100PercentAndUpdatesOnExpenseCrud() = runTest {
        val vm = BudgetsViewModel(
            budgetRepository = budgetRepository,
            transactionRepository = transactionRepository,
            categoryRepository = categoryRepository,
            computeDispatcher = testDispatcher
        )
        val collectJob = backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        val today = LocalDate.now()
        val lastMonth = today.minusMonths(1)

        // General limit: 1_000_000, Food limit: 100_000, Transport limit: 100_000
        budgetRepository.saveBudget(
            categoryId = null,
            limitAmount = 1_000_000.0,
            month = today.monthValue,
            year = today.year
        )
        budgetRepository.saveBudget(
            categoryId = categoryRepository.foodCategoryId,
            limitAmount = 100_000.0,
            month = today.monthValue,
            year = today.year
        )
        budgetRepository.saveBudget(
            categoryId = categoryRepository.transportCategoryId,
            limitAmount = 100_000.0,
            month = today.monthValue,
            year = today.year
        )

        // Income and previous-month expenses must NOT affect current month budgets
        transactionRepository.insertTransaction(
            description = "Salario",
            amount = 5_000_000.0,
            type = TransactionType.INCOME,
            categoryId = categoryRepository.salaryCategoryId,
            dateMillis = Formatters.localDateToMillis(today),
            note = ""
        )
        transactionRepository.insertTransaction(
            description = "Cena mes pasado",
            amount = 500_000.0,
            type = TransactionType.EXPENSE,
            categoryId = categoryRepository.foodCategoryId,
            dateMillis = Formatters.localDateToMillis(lastMonth),
            note = ""
        )

        assertEquals(0.0, vm.uiState.value.totalMonthlyExpense, 0.0)
        assertEquals(BudgetAlertLevel.NORMAL, vm.uiState.value.generalBudget?.alertLevel)

        // 80% on Food (80_000 / 100_000) -> WARNING_80
        val foodTxId = transactionRepository.insertTransaction(
            description = "Mercado",
            amount = 80_000.0,
            type = TransactionType.EXPENSE,
            categoryId = categoryRepository.foodCategoryId,
            dateMillis = Formatters.localDateToMillis(today),
            note = ""
        )
        val foodBudgetAt80 = vm.uiState.value.categoryBudgets.first {
            it.category?.id == categoryRepository.foodCategoryId
        }
        assertEquals(80, foodBudgetAt80.percentageInt)
        assertEquals(20_000.0, foodBudgetAt80.remainingAmount, 0.0)
        assertEquals(BudgetAlertLevel.WARNING_80, foodBudgetAt80.alertLevel)
        assertEquals(1, vm.uiState.value.warning80Count)

        // 90% on Transport (90_000 / 100_000) -> ALERT_90
        transactionRepository.insertTransaction(
            description = "Gasolina",
            amount = 90_000.0,
            type = TransactionType.EXPENSE,
            categoryId = categoryRepository.transportCategoryId,
            dateMillis = Formatters.localDateToMillis(today),
            note = ""
        )
        val transportBudgetAt90 = vm.uiState.value.categoryBudgets.first {
            it.category?.id == categoryRepository.transportCategoryId
        }
        assertEquals(90, transportBudgetAt90.percentageInt)
        assertEquals(10_000.0, transportBudgetAt90.remainingAmount, 0.0)
        assertEquals(BudgetAlertLevel.ALERT_90, transportBudgetAt90.alertLevel)
        assertEquals(1, vm.uiState.value.alert90Count)

        // Update Food expense to 120_000 -> 120% EXCEEDED_100
        transactionRepository.insertTransaction(
            id = foodTxId,
            description = "Mercado",
            amount = 120_000.0,
            type = TransactionType.EXPENSE,
            categoryId = categoryRepository.foodCategoryId,
            dateMillis = Formatters.localDateToMillis(today),
            note = ""
        )
        val foodBudgetExceeded = vm.uiState.value.categoryBudgets.first {
            it.category?.id == categoryRepository.foodCategoryId
        }
        assertEquals(120, foodBudgetExceeded.percentageInt)
        assertEquals(1.0f, foodBudgetExceeded.clampedProgress, 0.0001f)
        assertEquals(-20_000.0, foodBudgetExceeded.remainingAmount, 0.0)
        assertEquals(BudgetAlertLevel.EXCEEDED_100, foodBudgetExceeded.alertLevel)
        assertEquals(1, vm.uiState.value.exceededCount)
        assertEquals(210_000.0, vm.uiState.value.generalBudget?.spentAmount ?: 0.0, 0.0)
        assertEquals(790_000.0, vm.uiState.value.generalBudget?.remainingAmount ?: 0.0, 0.0)

        // Delete Food expense -> Food drops back to 0%, General drops to 90_000
        transactionRepository.deleteTransaction(foodTxId)
        val foodBudgetReset = vm.uiState.value.categoryBudgets.first {
            it.category?.id == categoryRepository.foodCategoryId
        }
        assertEquals(0, foodBudgetReset.percentageInt)
        assertEquals(100_000.0, foodBudgetReset.remainingAmount, 0.0)
        assertEquals(BudgetAlertLevel.NORMAL, foodBudgetReset.alertLevel)
        assertEquals(90_000.0, vm.uiState.value.generalBudget?.spentAmount ?: 0.0, 0.0)

        collectJob.cancel()
    }

    @Test
    fun editsDeletesAndNavigatesBetweenMonths() = runTest {
        val vm = BudgetsViewModel(
            budgetRepository = budgetRepository,
            transactionRepository = transactionRepository,
            categoryRepository = categoryRepository,
            computeDispatcher = testDispatcher
        )
        val collectJob = backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        vm.openCreateGeneralDialog()
        vm.updateDraftLimit("1500000")
        vm.saveBudget()

        val created = requireNotNull(vm.uiState.value.generalBudget)
        vm.openEditDialog(created)
        vm.updateDraftLimit("1800000")
        vm.saveBudget()
        assertEquals(1_800_000.0, vm.uiState.value.generalBudget?.limitAmount ?: 0.0, 0.0)
        assertEquals("Presupuesto actualizado", vm.uiState.value.statusMessage)

        // Previous month starts empty
        vm.previousMonth()
        assertFalse(vm.uiState.value.isCurrentMonth)
        assertNull(vm.uiState.value.generalBudget)

        // Return to current month and delete budget
        vm.goToCurrentMonth()
        assertTrue(vm.uiState.value.isCurrentMonth)
        val toDelete = requireNotNull(vm.uiState.value.generalBudget)
        vm.requestDeleteBudget(toDelete)
        vm.confirmDeleteBudget()

        assertNull(vm.uiState.value.generalBudget)
        assertEquals("Presupuesto \"Presupuesto general mensual\" eliminado", vm.uiState.value.statusMessage)

        collectJob.cancel()
    }
}

private class BudgetTestCategoryRepository : CategoryRepository {
    val foodCategoryId = 1L
    val transportCategoryId = 2L
    val salaryCategoryId = 3L

    private val categoriesFlow = MutableStateFlow(
        listOf(
            Category(foodCategoryId, "Alimentación", TransactionType.EXPENSE, "restaurant", 0xFFEA580C, true),
            Category(transportCategoryId, "Transporte", TransactionType.EXPENSE, "directions_car", 0xFF0284C7, true),
            Category(salaryCategoryId, "Salario", TransactionType.INCOME, "payments", 0xFF16A34A, true)
        )
    )

    override fun observeAll(): Flow<List<Category>> = categoriesFlow

    override fun observeByType(type: TransactionType): Flow<List<Category>> =
        categoriesFlow.map { list -> list.filter { it.type == type } }

    override suspend fun getById(id: Long): Category? =
        categoriesFlow.value.firstOrNull { it.id == id }

    override suspend fun getAssociatedTransactionCount(categoryId: Long): Int = 0

    override suspend fun ensureDefaultCategoriesSeeded() = Unit

    override suspend fun saveCategory(category: Category): Long = category.id

    override suspend fun deleteCategory(categoryId: Long): Boolean = true
}

private class BudgetTestTransactionRepository(
    private val categoryRepository: BudgetTestCategoryRepository
) : TransactionRepository {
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
        val category = requireNotNull(categoryRepository.getById(categoryId))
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

private class InMemoryBudgetRepository(
    private val categoryRepository: BudgetTestCategoryRepository
) : BudgetRepository {
    private var nextId = 1L
    private val budgetsFlow = MutableStateFlow<List<Budget>>(emptyList())

    override fun observeByMonthAndYear(month: Int, year: Int): Flow<List<Budget>> =
        budgetsFlow.map { list ->
            list.filter { it.month == month && it.year == year }
                .sortedWith(compareBy<Budget> { if (it.isGeneral) 0 else 1 }.thenBy { it.id })
        }

    override fun observeAll(): Flow<List<Budget>> = budgetsFlow

    override suspend fun saveBudget(
        id: Long,
        categoryId: Long?,
        limitAmount: Double,
        month: Int,
        year: Int
    ): Long {
        val existingSlot = budgetsFlow.value.firstOrNull {
            it.month == month && it.year == year && it.category?.id == categoryId
        }
        val targetId = when {
            id != 0L && (existingSlot == null || existingSlot.id == id) -> id
            existingSlot != null -> existingSlot.id
            else -> nextId++
        }
        val category = categoryId?.let { categoryRepository.getById(it) }
        val item = Budget(
            id = targetId,
            category = category,
            limitAmount = limitAmount,
            month = month,
            year = year
        )
        budgetsFlow.update { current -> current.filterNot { it.id == targetId } + item }
        return targetId
    }

    override suspend fun deleteBudget(id: Long) {
        budgetsFlow.update { current -> current.filterNot { it.id == id } }
    }
}
