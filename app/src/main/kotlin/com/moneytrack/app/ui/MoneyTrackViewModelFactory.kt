package com.moneytrack.app.ui

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.withTransaction
import com.moneytrack.app.MoneyTrackApp
import com.moneytrack.app.ui.budgets.BudgetsViewModel
import com.moneytrack.app.ui.categories.CategoriesViewModel
import com.moneytrack.app.ui.dashboard.DashboardViewModel
import com.moneytrack.app.ui.settings.SettingsViewModel
import com.moneytrack.app.ui.statistics.StatisticsViewModel
import com.moneytrack.app.ui.transactions.AddEditTransactionViewModel
import com.moneytrack.app.ui.transactions.TransactionsViewModel

object MoneyTrackViewModelFactory {
    val Factory = viewModelFactory {
        initializer {
            val app = this[APPLICATION_KEY] as MoneyTrackApp
            val container = app.container
            DashboardViewModel(
                transactionRepository = container.transactionRepository,
                budgetRepository = container.budgetRepository,
                categoryRepository = container.categoryRepository
            )
        }
        initializer {
            val app = this[APPLICATION_KEY] as MoneyTrackApp
            val container = app.container
            TransactionsViewModel(
                transactionRepository = container.transactionRepository,
                categoryRepository = container.categoryRepository
            )
        }
        initializer {
            val app = this[APPLICATION_KEY] as MoneyTrackApp
            val container = app.container
            AddEditTransactionViewModel(
                transactionRepository = container.transactionRepository,
                categoryRepository = container.categoryRepository
            )
        }
        initializer {
            val app = this[APPLICATION_KEY] as MoneyTrackApp
            val container = app.container
            CategoriesViewModel(
                categoryRepository = container.categoryRepository,
                transactionRepository = container.transactionRepository,
                runInTransaction = { block -> container.database.withTransaction { block() } }
            )
        }
        initializer {
            val app = this[APPLICATION_KEY] as MoneyTrackApp
            val container = app.container
            BudgetsViewModel(
                budgetRepository = container.budgetRepository,
                transactionRepository = container.transactionRepository,
                categoryRepository = container.categoryRepository
            )
        }
        initializer {
            val app = this[APPLICATION_KEY] as MoneyTrackApp
            val container = app.container
            StatisticsViewModel(
                transactionRepository = container.transactionRepository
            )
        }
        initializer {
            val app = this[APPLICATION_KEY] as MoneyTrackApp
            val container = app.container
            SettingsViewModel(
                preferencesRepository = container.preferencesRepository,
                clearAllUserDataAction = { container.clearAllUserData() }
            )
        }
    }
}
