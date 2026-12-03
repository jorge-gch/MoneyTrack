package com.moneytrack.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.moneytrack.app.domain.model.CurrencyCode
import com.moneytrack.app.ui.budgets.BudgetsScreen
import com.moneytrack.app.ui.categories.CategoriesScreen
import com.moneytrack.app.ui.dashboard.DashboardScreen
import com.moneytrack.app.ui.settings.SettingsScreen
import com.moneytrack.app.ui.settings.SettingsViewModel
import com.moneytrack.app.ui.statistics.StatisticsScreen
import com.moneytrack.app.ui.transactions.AddEditTransactionScreen
import com.moneytrack.app.ui.transactions.TransactionsScreen

@Composable
fun MoneyTrackNavHost(
    currency: CurrencyCode,
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val showBottomBar = BottomNavDestination.entries.any { destination ->
        currentDestination?.hierarchy?.any { it.hasRoute(destination.route::class) } == true
    }

    fun navigateToTopLevel(route: MoneyTrackRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = modifier,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    BottomNavDestination.entries.forEach { destination ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.hasRoute(destination.route::class)
                        } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTopLevel(destination.route) },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = stringResource(destination.labelRes)
                                )
                            },
                            label = {
                                Text(text = stringResource(destination.labelRes))
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = MoneyTrackRoute.Dashboard,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable<MoneyTrackRoute.Dashboard> {
                DashboardScreen(
                    currency = currency,
                    onAddTransactionClick = { type ->
                        navController.navigate(
                            MoneyTrackRoute.AddEditTransaction(
                                transactionId = null,
                                initialTypeName = type.name
                            )
                        )
                    },
                    onTransactionClick = { id ->
                        navController.navigate(MoneyTrackRoute.AddEditTransaction(transactionId = id))
                    },
                    onViewAllTransactionsClick = {
                        navigateToTopLevel(MoneyTrackRoute.Transactions)
                    },
                    onViewBudgetsClick = {
                        navigateToTopLevel(MoneyTrackRoute.Budgets)
                    }
                )
            }
            composable<MoneyTrackRoute.Transactions> {
                TransactionsScreen(
                    currency = currency,
                    onAddTransactionClick = {
                        navController.navigate(MoneyTrackRoute.AddEditTransaction())
                    },
                    onTransactionClick = { id ->
                        navController.navigate(MoneyTrackRoute.AddEditTransaction(transactionId = id))
                    }
                )
            }
            composable<MoneyTrackRoute.AddEditTransaction> { backStackEntry ->
                val route = backStackEntry.toRoute<MoneyTrackRoute.AddEditTransaction>()
                AddEditTransactionScreen(
                    transactionId = route.transactionId,
                    initialTypeName = route.initialTypeName,
                    currency = currency,
                    onNavigateBack = { navController.popBackStack() },
                    onManageCategoriesClick = {
                        navController.navigate(MoneyTrackRoute.Categories)
                    }
                )
            }
            composable<MoneyTrackRoute.Budgets> {
                BudgetsScreen(currency = currency)
            }
            composable<MoneyTrackRoute.Statistics> {
                StatisticsScreen(currency = currency)
            }
            composable<MoneyTrackRoute.Settings> {
                SettingsScreen(
                    settingsViewModel = settingsViewModel,
                    onManageCategoriesClick = {
                        navController.navigate(MoneyTrackRoute.Categories)
                    }
                )
            }
            composable<MoneyTrackRoute.Categories> {
                CategoriesScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
