package com.moneytrack.app

import com.moneytrack.app.data.repository.BudgetRepository
import com.moneytrack.app.data.repository.CategoryRepository
import com.moneytrack.app.data.repository.TransactionRepository
import com.moneytrack.app.domain.model.Budget
import com.moneytrack.app.domain.model.Category
import com.moneytrack.app.domain.model.Transaction
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.ui.dashboard.DashboardViewModel
import com.moneytrack.app.ui.model.Formatters
import com.moneytrack.app.ui.transactions.AddEditTransactionViewModel
import com.moneytrack.app.ui.transactions.TransactionSortOption
import com.moneytrack.app.ui.transactions.TransactionTypeFilter
import com.moneytrack.app.ui.transactions.TransactionsViewModel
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
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionsModuleTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var categoryRepository: FakeCategoryRepository
    private lateinit var transactionRepository: FakeTransactionRepository
    private lateinit var budgetRepository: FakeBudgetRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        categoryRepository = FakeCategoryRepository()
        transactionRepository = FakeTransactionRepository(categoryRepository)
        budgetRepository = FakeBudgetRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun sanitizeAmountInputEnforcesSingleDecimalAndPrecision() {
        assertEquals("1234.56", AddEditTransactionViewModel.sanitizeAmountInput("1234,567"))
        assertEquals("0.5", AddEditTransactionViewModel.sanitizeAmountInput(".5"))
        assertEquals("0.75", AddEditTransactionViewModel.sanitizeAmountInput(",75"))
        assertEquals("12500.49", AddEditTransactionViewModel.sanitizeAmountInput("12a500..4.9"))
        assertEquals("12500.49", AddEditTransactionViewModel.sanitizeAmountInput("12500.498"))
        assertEquals("15000000", AddEditTransactionViewModel.formatEditableAmount(15_000_000.0))
        assertEquals("1500.5", AddEditTransactionViewModel.formatEditableAmount(1500.5))
    }

    @Test
    fun utcDatePickerConversionPreservesSelectedCalendarDay() {
        val selectedDay = LocalDate.of(2026, 11, 15)
        val utcMidnightMillis = selectedDay.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

        val localMillis = Formatters.utcDatePickerMillisToLocalMillis(utcMidnightMillis)
        assertEquals(selectedDay, Formatters.millisToLocalDate(localMillis))

        val roundTrippedUtc = Formatters.localMillisToUtcDatePickerMillis(localMillis)
        assertEquals(utcMidnightMillis, roundTrippedUtc)
    }

    @Test
    fun addEditViewModelValidatesFormFieldsBeforeSaving() = runTest {
        val viewModel = AddEditTransactionViewModel(transactionRepository, categoryRepository)
        val collectJob = backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }

        viewModel.initialize(transactionId = null, initialTypeName = TransactionType.EXPENSE.name)

        // Empty form triggers amount and description validation errors
        viewModel.saveTransaction()
        assertNotNull(viewModel.uiState.value.amountError)
        assertNotNull(viewModel.uiState.value.descriptionError)
        assertTrue(transactionRepository.currentTransactions().isEmpty())

        // Zero amount and short description remain invalid
        viewModel.updateAmount("0")
        viewModel.updateDescription("A")
        viewModel.saveTransaction()
        assertEquals("Ingresa un monto válido mayor a 0", viewModel.uiState.value.amountError)
        assertNotNull(viewModel.uiState.value.descriptionError)

        // Valid expense saves cleanly
        viewModel.updateAmount("45000")
        viewModel.updateDescription("Almuerzo")
        viewModel.updateNote("Menú ejecutivo")
        viewModel.saveTransaction()

        assertTrue(viewModel.uiState.value.savedSuccess)
        val saved = transactionRepository.currentTransactions()
        assertEquals(1, saved.size)
        assertEquals("Almuerzo", saved.first().description)
        assertEquals(45_000.0, saved.first().amount, 0.0)
        assertEquals(TransactionType.EXPENSE, saved.first().type)
        assertEquals("Menú ejecutivo", saved.first().note)

        collectJob.cancel()
    }

    @Test
    fun addEditViewModelSupportsRegisteringIncomeEditingAndDeleting() = runTest {
        val addVm = AddEditTransactionViewModel(transactionRepository, categoryRepository)
        val collectAdd = backgroundScope.launch(testDispatcher) { addVm.uiState.collect {} }

        addVm.initialize(transactionId = null, initialTypeName = TransactionType.INCOME.name)
        addVm.updateAmount("2500000")
        addVm.updateDescription("Salario mensual")
        addVm.saveTransaction()
        assertTrue(addVm.uiState.value.savedSuccess)
        collectAdd.cancel()

        val created = transactionRepository.currentTransactions().single()
        assertEquals(TransactionType.INCOME, created.type)

        // Edit the created transaction
        val editVm = AddEditTransactionViewModel(transactionRepository, categoryRepository)
        val collectEdit = backgroundScope.launch(testDispatcher) { editVm.uiState.collect {} }

        editVm.initialize(transactionId = created.id, initialTypeName = null)
        assertTrue(editVm.uiState.value.isEditMode)
        assertEquals("2500000", editVm.uiState.value.amountText)
        assertEquals("Salario mensual", editVm.uiState.value.description)

        editVm.updateAmount("2800000")
        editVm.updateDescription("Salario con bono")
        editVm.saveTransaction()

        val updated = transactionRepository.currentTransactions().single()
        assertEquals(2_800_000.0, updated.amount, 0.0)
        assertEquals("Salario con bono", updated.description)

        // Delete the transaction
        editVm.deleteTransaction()
        assertTrue(transactionRepository.currentTransactions().isEmpty())
        collectEdit.cancel()
    }

    @Test
    fun transactionsViewModelFiltersSortsDeletesAndUpdatesTotals() = runTest {
        val now = LocalDate.now()
        val prevMonth = now.minusMonths(1)

        transactionRepository.insertTransaction(
            description = "Salario",
            amount = 3_000_000.0,
            type = TransactionType.INCOME,
            categoryId = categoryRepository.incomeSalaryId,
            dateMillis = Formatters.localDateToMillis(now),
            note = "Nómina"
        )
        transactionRepository.insertTransaction(
            description = "Mercado",
            amount = 350_000.0,
            type = TransactionType.EXPENSE,
            categoryId = categoryRepository.expenseFoodId,
            dateMillis = Formatters.localDateToMillis(now.minusDays(1)),
            note = "Supermercado"
        )
        val busId = transactionRepository.insertTransaction(
            description = "Bus",
            amount = 50_000.0,
            type = TransactionType.EXPENSE,
            categoryId = categoryRepository.expenseTransportId,
            dateMillis = Formatters.localDateToMillis(prevMonth),
            note = "Recarga tarjeta"
        )

        val vm = TransactionsViewModel(
            transactionRepository = transactionRepository,
            categoryRepository = categoryRepository,
            computeDispatcher = testDispatcher
        )
        val collectJob = backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        // Default state: all 3 sorted by DATE_DESC
        assertEquals(3, vm.uiState.value.filteredTransactions.size)
        assertEquals("Salario", vm.uiState.value.filteredTransactions.first().description)
        assertEquals(3_000_000.0, vm.uiState.value.filteredIncome, 0.0)
        assertEquals(400_000.0, vm.uiState.value.filteredExpense, 0.0)
        assertEquals(2_600_000.0, vm.uiState.value.filteredBalance, 0.0)

        // Sorting by AMOUNT_ASC
        vm.selectSortOption(TransactionSortOption.AMOUNT_ASC)
        assertEquals(
            listOf("Bus", "Mercado", "Salario"),
            vm.uiState.value.filteredTransactions.map { it.description }
        )

        // Sorting by AMOUNT_DESC
        vm.selectSortOption(TransactionSortOption.AMOUNT_DESC)
        assertEquals(
            listOf("Salario", "Mercado", "Bus"),
            vm.uiState.value.filteredTransactions.map { it.description }
        )

        // Sorting by DATE_ASC
        vm.selectSortOption(TransactionSortOption.DATE_ASC)
        assertEquals("Bus", vm.uiState.value.filteredTransactions.first().description)

        // Filter by type EXPENSE
        vm.selectTypeFilter(TransactionTypeFilter.EXPENSE)
        assertEquals(2, vm.uiState.value.filteredTransactions.size)
        assertTrue(vm.uiState.value.filterableCategories.all { it.type == TransactionType.EXPENSE })

        // Filter by category Alimentación
        vm.selectCategoryFilter(categoryRepository.expenseFoodId)
        assertEquals(1, vm.uiState.value.filteredTransactions.size)
        assertEquals("Mercado", vm.uiState.value.filteredTransactions.single().description)

        // Clear filters resets everything
        vm.clearFilters()
        assertFalse(vm.uiState.value.hasActiveFilters)
        assertEquals(TransactionSortOption.DATE_DESC, vm.uiState.value.sortOption)
        assertEquals(3, vm.uiState.value.filteredTransactions.size)

        // Filter by month & year
        vm.selectMonthYear(prevMonth.monthValue, prevMonth.year)
        assertEquals(1, vm.uiState.value.filteredTransactions.size)
        assertEquals("Bus", vm.uiState.value.filteredTransactions.single().description)

        // Clear and filter by search query (note)
        vm.clearFilters()
        vm.updateSearchQuery("Supermercado")
        assertEquals(1, vm.uiState.value.filteredTransactions.size)
        assertEquals("Mercado", vm.uiState.value.filteredTransactions.single().description)

        // Clear and delete one transaction
        vm.clearFilters()
        vm.deleteTransaction(busId)
        assertEquals("Transacción eliminada", vm.uiState.value.statusMessage)
        assertEquals(2, vm.uiState.value.filteredTransactions.size)
        assertEquals(350_000.0, vm.uiState.value.filteredExpense, 0.0)
        assertEquals(2_650_000.0, vm.uiState.value.filteredBalance, 0.0)

        vm.consumeStatusMessage()
        assertNull(vm.uiState.value.statusMessage)

        collectJob.cancel()
    }

    @Test
    fun exactDateFilterUsesUtcDatePickerMillisAndSupportsNegativeBalance() = runTest {
        val targetDay = LocalDate.of(2026, 10, 14)
        val otherDay = LocalDate.of(2026, 10, 15)

        transactionRepository.insertTransaction(
            description = "Ingreso pequeño",
            amount = 100_000.0,
            type = TransactionType.INCOME,
            categoryId = categoryRepository.incomeSalaryId,
            dateMillis = Formatters.localDateToMillis(targetDay),
            note = ""
        )
        transactionRepository.insertTransaction(
            description = "Gasto mayor",
            amount = 250_000.0,
            type = TransactionType.EXPENSE,
            categoryId = categoryRepository.expenseFoodId,
            dateMillis = Formatters.localDateToMillis(targetDay),
            note = ""
        )
        transactionRepository.insertTransaction(
            description = "Otro día",
            amount = 50_000.0,
            type = TransactionType.EXPENSE,
            categoryId = categoryRepository.expenseTransportId,
            dateMillis = Formatters.localDateToMillis(otherDay),
            note = ""
        )

        val vm = TransactionsViewModel(
            transactionRepository = transactionRepository,
            categoryRepository = categoryRepository,
            computeDispatcher = testDispatcher
        )
        val collectJob = backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        // Select month first, then selecting an exact date clears the month filter
        vm.selectMonthYear(10, 2026)
        assertEquals(3, vm.uiState.value.filteredTransactions.size)

        val utcMidnight = targetDay.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val localDayMillis = Formatters.utcDatePickerMillisToLocalMillis(utcMidnight)
        vm.selectDateFilter(localDayMillis)

        assertNull(vm.uiState.value.selectedMonth)
        assertNull(vm.uiState.value.selectedYear)
        assertEquals(2, vm.uiState.value.filteredTransactions.size)
        assertEquals(100_000.0, vm.uiState.value.filteredIncome, 0.0)
        assertEquals(250_000.0, vm.uiState.value.filteredExpense, 0.0)
        assertEquals(-150_000.0, vm.uiState.value.filteredBalance, 0.0)

        collectJob.cancel()
    }

    @Test
    fun dashboardTotalsUpdateAutomaticallyAfterTransactionCrud() = runTest {
        val dashboardVm = DashboardViewModel(
            transactionRepository = transactionRepository,
            budgetRepository = budgetRepository,
            categoryRepository = categoryRepository,
            computeDispatcher = testDispatcher
        )
        val collectJob = backgroundScope.launch(testDispatcher) { dashboardVm.uiState.collect {} }

        val today = LocalDate.now()
        val lastMonth = today.minusMonths(1)

        // Previous month income affects totalBalance, not current monthly totals
        transactionRepository.insertTransaction(
            description = "Ahorro previo",
            amount = 1_000_000.0,
            type = TransactionType.INCOME,
            categoryId = categoryRepository.incomeSalaryId,
            dateMillis = Formatters.localDateToMillis(lastMonth),
            note = ""
        )
        assertEquals(1_000_000.0, dashboardVm.uiState.value.totalBalance, 0.0)
        assertEquals(0.0, dashboardVm.uiState.value.monthlyIncome, 0.0)
        assertEquals(0.0, dashboardVm.uiState.value.monthlyExpense, 0.0)

        // Register current month income & expense
        transactionRepository.insertTransaction(
            description = "Salario actual",
            amount = 2_000_000.0,
            type = TransactionType.INCOME,
            categoryId = categoryRepository.incomeSalaryId,
            dateMillis = Formatters.localDateToMillis(today),
            note = ""
        )
        val expenseId = transactionRepository.insertTransaction(
            description = "Cena",
            amount = 150_000.0,
            type = TransactionType.EXPENSE,
            categoryId = categoryRepository.expenseFoodId,
            dateMillis = Formatters.localDateToMillis(today),
            note = ""
        )

        assertEquals(2_850_000.0, dashboardVm.uiState.value.totalBalance, 0.0)
        assertEquals(2_000_000.0, dashboardVm.uiState.value.monthlyIncome, 0.0)
        assertEquals(150_000.0, dashboardVm.uiState.value.monthlyExpense, 0.0)
        assertEquals(1_850_000.0, dashboardVm.uiState.value.monthlyBalance, 0.0)

        // Update expense amount
        transactionRepository.insertTransaction(
            id = expenseId,
            description = "Cena",
            amount = 250_000.0,
            type = TransactionType.EXPENSE,
            categoryId = categoryRepository.expenseFoodId,
            dateMillis = Formatters.localDateToMillis(today),
            note = ""
        )
        assertEquals(2_750_000.0, dashboardVm.uiState.value.totalBalance, 0.0)
        assertEquals(250_000.0, dashboardVm.uiState.value.monthlyExpense, 0.0)
        assertEquals(1_750_000.0, dashboardVm.uiState.value.monthlyBalance, 0.0)

        // Delete expense
        transactionRepository.deleteTransaction(expenseId)
        assertEquals(3_000_000.0, dashboardVm.uiState.value.totalBalance, 0.0)
        assertEquals(0.0, dashboardVm.uiState.value.monthlyExpense, 0.0)
        assertEquals(2_000_000.0, dashboardVm.uiState.value.monthlyBalance, 0.0)

        collectJob.cancel()
    }
}

private class FakeCategoryRepository : CategoryRepository {
    val expenseFoodId = 1L
    val expenseTransportId = 2L
    val incomeSalaryId = 3L

    private val categoriesFlow = MutableStateFlow(
        listOf(
            Category(
                id = expenseFoodId,
                name = "Alimentación",
                type = TransactionType.EXPENSE,
                iconKey = "restaurant",
                colorHex = 0xFFEA580C,
                isDefault = true
            ),
            Category(
                id = expenseTransportId,
                name = "Transporte",
                type = TransactionType.EXPENSE,
                iconKey = "directions_car",
                colorHex = 0xFF2563EB,
                isDefault = true
            ),
            Category(
                id = incomeSalaryId,
                name = "Salario",
                type = TransactionType.INCOME,
                iconKey = "payments",
                colorHex = 0xFF16A34A,
                isDefault = true
            )
        )
    )

    override fun observeAll(): Flow<List<Category>> = categoriesFlow

    override fun observeByType(type: TransactionType): Flow<List<Category>> =
        categoriesFlow.map { list -> list.filter { it.type == type } }

    override suspend fun getById(id: Long): Category? =
        categoriesFlow.value.firstOrNull { it.id == id }

    override suspend fun getAssociatedTransactionCount(categoryId: Long): Int = 0

    override suspend fun ensureDefaultCategoriesSeeded() = Unit

    override suspend fun saveCategory(category: Category): Long {
        val nextId = if (category.id == 0L) (categoriesFlow.value.maxOfOrNull { it.id } ?: 0L) + 1L else category.id
        val saved = category.copy(id = nextId)
        categoriesFlow.update { current ->
            current.filterNot { it.id == nextId } + saved
        }
        return nextId
    }

    override suspend fun deleteCategory(categoryId: Long): Boolean {
        categoriesFlow.update { current -> current.filterNot { it.id == categoryId } }
        return true
    }
}

private class FakeTransactionRepository(
    private val categoryRepository: FakeCategoryRepository
) : TransactionRepository {

    private var nextId = 1L
    private val transactionsFlow = MutableStateFlow<List<Transaction>>(emptyList())

    fun currentTransactions(): List<Transaction> = transactionsFlow.value

    override fun observeAll(): Flow<List<Transaction>> = transactionsFlow

    override fun observeRecent(limit: Int): Flow<List<Transaction>> =
        transactionsFlow.map { it.take(limit) }

    override fun observeBetweenDates(startMillis: Long, endMillis: Long): Flow<List<Transaction>> =
        transactionsFlow.map { list ->
            list.filter { it.dateMillis in startMillis until endMillis }
        }

    override fun observeTotalByType(type: TransactionType): Flow<Double> =
        transactionsFlow.map { list ->
            list.filter { it.type == type }.sumOf { it.amount }
        }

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
        val item = Transaction(
            id = targetId,
            description = description,
            amount = amount,
            type = type,
            category = category,
            dateMillis = dateMillis,
            note = note
        )
        transactionsFlow.update { current ->
            (current.filterNot { it.id == targetId } + item)
                .sortedWith(
                    compareByDescending<Transaction> { it.dateMillis }
                        .thenByDescending { it.id }
                )
        }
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

    override suspend fun reassignCategory(fromCategoryId: Long, toCategoryId: Long) {
        val targetCategory = requireNotNull(categoryRepository.getById(toCategoryId))
        transactionsFlow.update { current ->
            current.map { tx ->
                if (tx.category.id == fromCategoryId) tx.copy(category = targetCategory) else tx
            }
        }
    }
}

private class FakeBudgetRepository : BudgetRepository {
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
    ): Long = id

    override suspend fun deleteBudget(id: Long) = Unit
}
