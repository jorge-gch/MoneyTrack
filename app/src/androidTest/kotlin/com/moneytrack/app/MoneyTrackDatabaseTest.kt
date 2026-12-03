package com.moneytrack.app

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.moneytrack.app.data.local.MoneyTrackDatabase
import com.moneytrack.app.data.local.seed.DefaultCategoriesSeeder
import com.moneytrack.app.data.repository.RoomBudgetRepository
import com.moneytrack.app.data.repository.RoomCategoryRepository
import com.moneytrack.app.data.repository.RoomTransactionRepository
import com.moneytrack.app.domain.model.Category
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.ui.model.Formatters
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class MoneyTrackDatabaseTest {

    private lateinit var context: Context
    private lateinit var database: MoneyTrackDatabase
    private lateinit var categoryRepository: RoomCategoryRepository
    private lateinit var transactionRepository: RoomTransactionRepository
    private lateinit var budgetRepository: RoomBudgetRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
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
            Category(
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

    @Test
    fun persistsDataAcrossDatabaseReopenAndComputesMonthlyTotals() = runTest {
        val dbName = "moneytrack_persistence_test.db"
        context.deleteDatabase(dbName)

        try {
            val db1 = Room.databaseBuilder(context, MoneyTrackDatabase::class.java, dbName)
                .allowMainThreadQueries()
                .build()
            val catRepo1 = RoomCategoryRepository(db1.categoryDao())
            val txRepo1 = RoomTransactionRepository(db1.transactionDao())
            val budgetRepo1 = RoomBudgetRepository(db1.budgetDao())

            catRepo1.ensureDefaultCategoriesSeeded()
            val categories = catRepo1.observeAll().first()
            val salary = categories.first { it.name == "Salario" }
            val food = categories.first { it.name == "Alimentación" }

            val decStart = Formatters.localDateToMillis(LocalDate.of(2026, 12, 1))
            val janStart = Formatters.localDateToMillis(LocalDate.of(2027, 1, 1))

            txRepo1.insertTransaction(
                description = "Salario Dic",
                amount = 3_000_000.0,
                type = TransactionType.INCOME,
                categoryId = salary.id,
                dateMillis = Formatters.localDateToMillis(LocalDate.of(2026, 12, 5)),
                note = "Nómina"
            )
            txRepo1.insertTransaction(
                description = "Mercado Dic",
                amount = 450_000.0,
                type = TransactionType.EXPENSE,
                categoryId = food.id,
                dateMillis = Formatters.localDateToMillis(LocalDate.of(2026, 12, 10)),
                note = ""
            )
            txRepo1.insertTransaction(
                description = "Cena Ene",
                amount = 100_000.0,
                type = TransactionType.EXPENSE,
                categoryId = food.id,
                dateMillis = Formatters.localDateToMillis(LocalDate.of(2027, 1, 3)),
                note = ""
            )
            budgetRepo1.saveBudget(
                categoryId = null,
                limitAmount = 2_000_000.0,
                month = 12,
                year = 2026
            )
            db1.close()

            // Reopen from disk and verify persistence & calculations
            val db2 = Room.databaseBuilder(context, MoneyTrackDatabase::class.java, dbName)
                .allowMainThreadQueries()
                .build()
            try {
                val txRepo2 = RoomTransactionRepository(db2.transactionDao())
                val budgetRepo2 = RoomBudgetRepository(db2.budgetDao())

                assertEquals(3, txRepo2.observeAll().first().size)
                assertEquals(3_000_000.0, txRepo2.observeTotalByType(TransactionType.INCOME).first(), 0.0)
                assertEquals(550_000.0, txRepo2.observeTotalByType(TransactionType.EXPENSE).first(), 0.0)
                assertEquals(
                    450_000.0,
                    txRepo2.observeTotalByTypeInRange(TransactionType.EXPENSE, decStart, janStart).first(),
                    0.0
                )
                val savedBudget = budgetRepo2.observeByMonthAndYear(12, 2026).first().single()
                assertEquals(2_000_000.0, savedBudget.limitAmount, 0.0)
            } finally {
                db2.close()
            }
        } finally {
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun resetDatabaseKeepsDefaultCategoriesAndClearsUserRecords() = runTest {
        categoryRepository.ensureDefaultCategoriesSeeded()
        val customId = categoryRepository.saveCategory(
            Category(
                name = "Hobbies",
                type = TransactionType.EXPENSE,
                iconKey = "sports_esports",
                colorHex = 0xFF7C3AED,
                isDefault = false
            )
        )
        transactionRepository.insertTransaction(
            description = "Juego",
            amount = 90_000.0,
            type = TransactionType.EXPENSE,
            categoryId = customId,
            dateMillis = 1_700_000_000_000L,
            note = ""
        )
        budgetRepository.saveBudget(
            categoryId = null,
            limitAmount = 1_500_000.0,
            month = 12,
            year = 2026
        )

        database.withTransaction {
            database.transactionDao().deleteAll()
            database.budgetDao().deleteAll()
            database.categoryDao().deleteCustomCategories()
            if (database.categoryDao().countAll() == 0) {
                database.categoryDao().insertAll(DefaultCategoriesSeeder.getDefaultCategories())
            }
        }

        assertTrue(transactionRepository.observeAll().first().isEmpty())
        assertTrue(budgetRepository.observeAll().first().isEmpty())
        val remainingCategories = categoryRepository.observeAll().first()
        assertEquals(14, remainingCategories.size)
        assertTrue(remainingCategories.all { it.isDefault })
    }
}
