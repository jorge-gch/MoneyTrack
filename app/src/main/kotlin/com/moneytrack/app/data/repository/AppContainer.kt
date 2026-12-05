package com.moneytrack.app.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.moneytrack.app.data.local.MoneyTrackDatabase
import com.moneytrack.app.data.local.seed.DefaultCategoriesSeeder
import com.moneytrack.app.data.preferences.DataStorePreferencesRepository
import com.moneytrack.app.data.preferences.PreferencesRepository

/**
 * Contenedor de dependencias de la aplicación siguiendo el patrón MVVM.
 * Expone la base de datos Room, preferencias persistentes y los repositorios locales.
 */
interface AppContainer {
    val appContext: Context
    val database: MoneyTrackDatabase
    val preferencesRepository: PreferencesRepository
    val categoryRepository: CategoryRepository
    val transactionRepository: TransactionRepository
    val budgetRepository: BudgetRepository
    suspend fun clearAllUserData()
}

class DefaultAppContainer(
    private val context: Context
) : AppContainer {
    override val appContext: Context
        get() = context.applicationContext

    override val database: MoneyTrackDatabase by lazy {
        MoneyTrackDatabase.getInstance(appContext)
    }

    override val preferencesRepository: PreferencesRepository by lazy {
        DataStorePreferencesRepository(appContext)
    }

    override val categoryRepository: CategoryRepository by lazy {
        RoomCategoryRepository(
            categoryDao = database.categoryDao(),
            runInTransaction = { block -> database.withTransaction { block() } }
        )
    }

    override val transactionRepository: TransactionRepository by lazy {
        RoomTransactionRepository(database.transactionDao())
    }

    override val budgetRepository: BudgetRepository by lazy {
        RoomBudgetRepository(
            budgetDao = database.budgetDao(),
            runInTransaction = { block -> database.withTransaction { block() } }
        )
    }

    override suspend fun clearAllUserData() {
        database.withTransaction {
            database.transactionDao().deleteAll()
            database.budgetDao().deleteAll()
            database.categoryDao().deleteCustomCategories()
            if (database.categoryDao().countAll() == 0) {
                database.categoryDao().insertAll(DefaultCategoriesSeeder.getDefaultCategories())
            }
        }
    }
}
