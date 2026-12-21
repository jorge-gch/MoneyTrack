package com.moneytrack.app.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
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

private val EXPANDED_NAV_RAIL_BREAKPOINT = 600.dp
private val MAX_CONTENT_WIDTH = 860.dp

@Composable
fun MoneyTrackNavHost(
    currency: CurrencyCode,
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val showTopLevelNav = BottomNavDestination.entries.any { destination ->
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

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= EXPANDED_NAV_RAIL_BREAKPOINT

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                if (showTopLevelNav && !useNavigationRail) {
                    NavigationBar(modifier = Modifier.testTag("bottom_nav_bar")) {
                        BottomNavDestination.entries.forEach { destination ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.hasRoute(destination.route::class)
                            } == true
                            val label = stringResource(destination.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(destination.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = null
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                if (showTopLevelNav && useNavigationRail) {
                    NavigationRail(
                        modifier = Modifier.testTag("nav_rail"),
                        windowInsets = WindowInsets(0, 0, 0, 0)
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        BottomNavDestination.entries.forEach { destination ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.hasRoute(destination.route::class)
                            } == true
                            val label = stringResource(destination.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(destination.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = null
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                    VerticalDivider()
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = MoneyTrackRoute.Dashboard,
                        enterTransition = { fadeIn(animationSpec = tween(220)) },
                        exitTransition = { fadeOut(animationSpec = tween(180)) },
                        popEnterTransition = { fadeIn(animationSpec = tween(220)) },
                        popExitTransition = { fadeOut(animationSpec = tween(180)) },
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = MAX_CONTENT_WIDTH)
                            .fillMaxWidth()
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
                                    navController.navigate(
                                        MoneyTrackRoute.AddEditTransaction(transactionId = id)
                                    )
                                },
                                onViewAllTransactionsClick = {
                                    navigateToTopLevel(MoneyTrackRoute.Transactions)
                                },
                                onViewBudgetsClick = {
                                    navigateToTopLevel(MoneyTrackRoute.Budgets)
                                },
                                onViewStatisticsClick = {
                                    navigateToTopLevel(MoneyTrackRoute.Statistics)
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
                                    navController.navigate(
                                        MoneyTrackRoute.AddEditTransaction(transactionId = id)
                                    )
                                }
                            )
                        }
                        composable<MoneyTrackRoute.AddEditTransaction>(
                            enterTransition = {
                                slideIntoContainer(
                                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                                    animationSpec = tween(260)
                                ) + fadeIn(animationSpec = tween(220))
                            },
                            exitTransition = {
                                slideOutOfContainer(
                                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                                    animationSpec = tween(220)
                                ) + fadeOut(animationSpec = tween(180))
                            },
                            popEnterTransition = {
                                slideIntoContainer(
                                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                                    animationSpec = tween(240)
                                ) + fadeIn(animationSpec = tween(200))
                            },
                            popExitTransition = {
                                slideOutOfContainer(
                                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                                    animationSpec = tween(240)
                                ) + fadeOut(animationSpec = tween(180))
                            }
                        ) { backStackEntry ->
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
                        composable<MoneyTrackRoute.Categories>(
                            enterTransition = {
                                slideIntoContainer(
                                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                                    animationSpec = tween(260)
                                ) + fadeIn(animationSpec = tween(220))
                            },
                            popExitTransition = {
                                slideOutOfContainer(
                                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                                    animationSpec = tween(240)
                                ) + fadeOut(animationSpec = tween(180))
                            }
                        ) {
                            CategoriesScreen(
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
