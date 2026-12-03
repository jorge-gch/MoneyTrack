package com.moneytrack.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.moneytrack.app.data.local.MoneyTrackDatabase
import com.moneytrack.app.data.local.seed.DefaultCategoriesSeeder
import com.moneytrack.app.data.repository.RoomBudgetRepository
import com.moneytrack.app.data.repository.RoomCategoryRepository
import com.moneytrack.app.data.repository.RoomTransactionRepository
import com.moneytrack.app.domain.model.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MoneyTrackDatabaseTest {

    private lateinit var database: MoneyTrackDatabase
    private lateinit var categoryRepository: RoomCategoryRepository
    private lateinit var transactionRepository: RoomTransactionRepository
    private lateinit var budgetRepository: RoomBudgetRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, MoneyTrackDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        categoryRepository = RoomCategoryRepository(database.categoryDao())
        transactionRepository = RoomTransactionRepository(database.transactionDao())
        budgetRepository = RoomBudgetRepository(database.budgetDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertAndQueryTransactionsCategoriesAndBudgets() = runTest {
        database.categoryDao().insertAll(DefaultCategoriesSeeder.getDefaultCategories())
        val categories = categoryRepository.observeAll().first()
        assertEquals(14, categories.size)

        val foodCategory = categories.first { it.name == "Alimentación" }
        val txId = transactionRepository.insertTransaction(
            description = "Almuerzo",
            amount = 35_000.0,
            type = TransactionType.EXPENSE,
            categoryId = foodCategory.id,
            dateMillis = 1_700_000_000_000L,
            note = "Corrientazo"
        )
        assertTrue(txId > 0L)

        val transactions = transactionRepository.observeAll().first()
        assertEquals(1, transactions.size)
        assertEquals("Alimentación", transactions.first().category.name)

        // No debe permitir eliminar una categoría con transacciones asociadas ni una predeterminada
        assertFalse(categoryRepository.deleteCategory(foodCategory.id))

        val customCategoryId = categoryRepository.saveCategory(
            com.moneytrack.app.domain.model.Category(
                name = "Café",
                type = TransactionType.EXPENSE,
                iconKey = "local_cafe",
                colorHex = 0xFFEA580C,
                isDefault = false
            )
        )
        transactionRepository.insertTransaction(
            description = "Espresso",
            amount = 8_000.0,
            type = TransactionType.EXPENSE,
            categoryId = customCategoryId,
            dateMillis = 1_700_000_100_000L,
            note = ""
        )
        assertFalse(categoryRepository.deleteCategory(customCategoryId))

        // Al reasignar las transacciones asociadas, sí permite eliminar la categoría personalizada
        transactionRepository.reassignCategory(customCategoryId, foodCategory.id)
        assertTrue(categoryRepository.deleteCategory(customCategoryId))

        val budgetId = budgetRepository.saveBudget(
            categoryId = foodCategory.id,
            limitAmount = 500_000.0,
            month = 12,
            year = 2026
        )
        assertTrue(budgetId > 0L)
        val budgets = budgetRepository.observeByMonthAndYear(12, 2026).first()
        assertEquals(1, budgets.size)
        assertEquals(500_000.0, budgets.first().limitAmount, 0.0)
    }
}
