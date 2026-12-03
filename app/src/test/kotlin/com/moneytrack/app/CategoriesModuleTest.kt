package com.moneytrack.app

import com.moneytrack.app.data.local.seed.DefaultCategoriesSeeder
import com.moneytrack.app.data.mapper.toDomain
import com.moneytrack.app.data.repository.CategoryRepository
import com.moneytrack.app.data.repository.TransactionRepository
import com.moneytrack.app.domain.model.Category
import com.moneytrack.app.domain.model.Transaction
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.ui.categories.CategoriesViewModel
import com.moneytrack.app.ui.categories.DeleteCategoryPrompt
import com.moneytrack.app.ui.model.CategoryIconMapper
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

@OptIn(ExperimentalCoroutinesApi::class)
class CategoriesModuleTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var categoryRepository: InMemoryCategoryRepository
    private lateinit var transactionRepository: InMemoryTransactionRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        categoryRepository = InMemoryCategoryRepository()
        transactionRepository = InMemoryTransactionRepository(categoryRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun seedsDefaultCategoriesAndBlocksDeletingDefaults() = runTest {
        val vm = CategoriesViewModel(categoryRepository, transactionRepository)
        val collectJob = backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        assertEquals(9, vm.uiState.value.expenseCount)
        assertEquals(5, vm.uiState.value.incomeCount)

        val defaultFood = vm.uiState.value.categories.first { it.name == "Alimentación" }
        vm.requestDeleteCategory(defaultFood)

        assertNull(vm.uiState.value.deletePrompt)
        assertEquals(
            "Las categorías predeterminadas no se pueden eliminar",
            vm.uiState.value.statusMessage
        )
        assertFalse(categoryRepository.deleteCategory(defaultFood.id))

        collectJob.cancel()
    }

    @Test
    fun createsEditsAndValidatesCustomCategoriesWithIconsAndColors() = runTest {
        val vm = CategoriesViewModel(categoryRepository, transactionRepository)
        val collectJob = backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        // Blank name validation
        vm.openCreateDialog()
        vm.saveCategory()
        assertNotNull(vm.uiState.value.nameError)

        // Duplicate name in same type (case-insensitive)
        vm.updateDraftName("alimentación")
        vm.saveCategory()
        assertEquals("Ya existe una categoría con ese nombre", vm.uiState.value.nameError)

        // Valid custom category creation with icon and color
        vm.updateDraftName("Mascotas")
        vm.updateDraftType(TransactionType.EXPENSE)
        vm.updateDraftIcon("pets")
        vm.updateDraftColor(CategoryIconMapper.availableColorHexes[2])
        vm.saveCategory()

        assertFalse(vm.uiState.value.isDialogOpen)
        assertEquals("Categoría creada", vm.uiState.value.statusMessage)
        val created = vm.uiState.value.categories.first { it.name == "Mascotas" }
        assertFalse(created.isDefault)
        assertEquals("pets", created.iconKey)
        assertEquals(CategoryIconMapper.availableColorHexes[2], created.colorHex)

        // Edit custom category name, icon, and color
        vm.openEditDialog(created)
        vm.updateDraftName("Veterinaria")
        vm.updateDraftIcon("medical_services")
        vm.updateDraftColor(CategoryIconMapper.availableColorHexes[5])
        vm.saveCategory()

        assertEquals("Categoría actualizada", vm.uiState.value.statusMessage)
        val updated = vm.uiState.value.categories.first { it.id == created.id }
        assertEquals("Veterinaria", updated.name)
        assertEquals("medical_services", updated.iconKey)
        assertEquals(CategoryIconMapper.availableColorHexes[5], updated.colorHex)

        collectJob.cancel()
    }

    @Test
    fun locksTypeChangeWhenCategoryHasAssociatedTransactions() = runTest {
        val vm = CategoriesViewModel(categoryRepository, transactionRepository)
        val collectJob = backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        val customId = categoryRepository.saveCategory(
            Category(
                name = "Suscripciones",
                type = TransactionType.EXPENSE,
                iconKey = "wifi",
                colorHex = 0xFF0284C7,
                isDefault = false
            )
        )
        transactionRepository.insertTransaction(
            description = "Streaming",
            amount = 45_000.0,
            type = TransactionType.EXPENSE,
            categoryId = customId,
            dateMillis = 1_700_000_000_000L,
            note = ""
        )

        val customUi = vm.uiState.value.categories.first { it.id == customId }
        assertEquals(1, vm.uiState.value.transactionCountsByCategoryId[customId])

        vm.openEditDialog(customUi)
        assertFalse(vm.uiState.value.canEditType)

        // Attempting to switch type should be ignored
        vm.updateDraftType(TransactionType.INCOME)
        assertEquals(TransactionType.EXPENSE, vm.uiState.value.draftType)

        collectJob.cancel()
    }

    @Test
    fun deletingCustomCategoryWithoutTransactionsConfirmsAndDeletes() = runTest {
        val vm = CategoriesViewModel(categoryRepository, transactionRepository)
        val collectJob = backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        val customId = categoryRepository.saveCategory(
            Category(
                name = "Regalos",
                type = TransactionType.EXPENSE,
                iconKey = "card_giftcard",
                colorHex = 0xFFDB2777,
                isDefault = false
            )
        )
        val customUi = vm.uiState.value.categories.first { it.id == customId }

        vm.requestDeleteCategory(customUi)
        assertTrue(vm.uiState.value.deletePrompt is DeleteCategoryPrompt.ConfirmSimple)

        vm.confirmDeleteCategory()
        assertNull(vm.uiState.value.deletePrompt)
        assertTrue(vm.uiState.value.categories.none { it.id == customId })
        assertEquals("Categoría \"Regalos\" eliminada", vm.uiState.value.statusMessage)

        collectJob.cancel()
    }

    @Test
    fun deletingCustomCategoryWithTransactionsRequiresReassignmentFirst() = runTest {
        val vm = CategoriesViewModel(categoryRepository, transactionRepository)
        val collectJob = backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        val customId = categoryRepository.saveCategory(
            Category(
                name = "Cafetería",
                type = TransactionType.EXPENSE,
                iconKey = "local_cafe",
                colorHex = 0xFFEA580C,
                isDefault = false
            )
        )
        val foodCategory = vm.uiState.value.categories.first { it.name == "Alimentación" }

        transactionRepository.insertTransaction(
            description = "Café con leche",
            amount = 12_000.0,
            type = TransactionType.EXPENSE,
            categoryId = customId,
            dateMillis = 1_700_000_000_000L,
            note = ""
        )
        transactionRepository.insertTransaction(
            description = "Panadería",
            amount = 18_000.0,
            type = TransactionType.EXPENSE,
            categoryId = customId,
            dateMillis = 1_700_000_100_000L,
            note = ""
        )

        // Direct repository delete must refuse while transactions exist
        assertFalse(categoryRepository.deleteCategory(customId))

        val customUi = vm.uiState.value.categories.first { it.id == customId }
        vm.requestDeleteCategory(customUi)

        val prompt = vm.uiState.value.deletePrompt as? DeleteCategoryPrompt.ReassignTransactions
        assertNotNull(prompt)
        assertEquals(2, prompt?.associatedCount)
        assertTrue(prompt?.targetCategories?.all { it.type == TransactionType.EXPENSE && it.id != customId } == true)

        // Select Alimentación as target and confirm reassign + delete
        vm.selectReassignTarget(foodCategory.id)
        vm.confirmDeleteCategory()

        assertNull(vm.uiState.value.deletePrompt)
        assertTrue(vm.uiState.value.categories.none { it.id == customId })
        val allTxs = transactionRepository.currentTransactions()
        assertEquals(2, allTxs.size)
        assertTrue(allTxs.all { it.category.id == foodCategory.id })
        assertEquals(2, vm.uiState.value.transactionCountsByCategoryId[foodCategory.id])

        collectJob.cancel()
    }
}

private class InMemoryCategoryRepository : CategoryRepository {
    private var nextId = 1L
    private var seeded = false
    private val categoriesFlow = MutableStateFlow<List<Category>>(emptyList())

    override fun observeAll(): Flow<List<Category>> = categoriesFlow

    override fun observeByType(type: TransactionType): Flow<List<Category>> =
        categoriesFlow.map { list -> list.filter { it.type == type } }

    override suspend fun getById(id: Long): Category? =
        categoriesFlow.value.firstOrNull { it.id == id }

    override suspend fun getAssociatedTransactionCount(categoryId: Long): Int =
        associatedTransactionsCounter(categoryId)

    var associatedTransactionsCounter: (Long) -> Int = { 0 }

    override suspend fun ensureDefaultCategoriesSeeded() {
        if (!seeded) {
            seeded = true
            val defaults = DefaultCategoriesSeeder.getDefaultCategories().map { entity ->
                entity.copy(id = nextId++).toDomain()
            }
            categoriesFlow.value = defaults
        }
    }

    override suspend fun saveCategory(category: Category): Long {
        val targetId = if (category.id == 0L) nextId++ else category.id
        val saved = category.copy(id = targetId)
        categoriesFlow.update { current ->
            (current.filterNot { it.id == targetId } + saved)
                .sortedWith(compareByDescending<Category> { it.isDefault }.thenBy { it.name })
        }
        return targetId
    }

    override suspend fun deleteCategory(categoryId: Long): Boolean {
        val existing = getById(categoryId) ?: return false
        if (existing.isDefault) return false
        if (getAssociatedTransactionCount(categoryId) > 0) return false
        categoriesFlow.update { current -> current.filterNot { it.id == categoryId } }
        return true
    }
}

private class InMemoryTransactionRepository(
    private val categoryRepository: InMemoryCategoryRepository
) : TransactionRepository {

    private var nextId = 1L
    private val transactionsFlow = MutableStateFlow<List<Transaction>>(emptyList())

    init {
        categoryRepository.associatedTransactionsCounter = { categoryId ->
            transactionsFlow.value.count { it.category.id == categoryId }
        }
    }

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
        val tx = Transaction(
            id = targetId,
            description = description,
            amount = amount,
            type = type,
            category = category,
            dateMillis = dateMillis,
            note = note
        )
        transactionsFlow.update { current ->
            current.filterNot { it.id == targetId } + tx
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
