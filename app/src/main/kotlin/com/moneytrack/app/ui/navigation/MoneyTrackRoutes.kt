package com.moneytrack.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.moneytrack.app.R
import kotlinx.serialization.Serializable

/**
 * Destinos type-safe para Navigation Compose.
 */
sealed interface MoneyTrackRoute {
    @Serializable
    data object Dashboard : MoneyTrackRoute

    @Serializable
    data object Transactions : MoneyTrackRoute

    @Serializable
    data class AddEditTransaction(
        val transactionId: Long? = null,
        val initialTypeName: String? = null
    ) : MoneyTrackRoute

    @Serializable
    data object Budgets : MoneyTrackRoute

    @Serializable
    data object Statistics : MoneyTrackRoute

    @Serializable
    data object Settings : MoneyTrackRoute

    @Serializable
    data object Categories : MoneyTrackRoute
}

enum class BottomNavDestination(
    val route: MoneyTrackRoute,
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD(
        route = MoneyTrackRoute.Dashboard,
        labelRes = R.string.nav_dashboard,
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard
    ),
    TRANSACTIONS(
        route = MoneyTrackRoute.Transactions,
        labelRes = R.string.nav_transactions,
        selectedIcon = Icons.AutoMirrored.Filled.ReceiptLong,
        unselectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong
    ),
    BUDGETS(
        route = MoneyTrackRoute.Budgets,
        labelRes = R.string.nav_budgets,
        selectedIcon = Icons.Filled.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet
    ),
    STATISTICS(
        route = MoneyTrackRoute.Statistics,
        labelRes = R.string.nav_statistics,
        selectedIcon = Icons.Filled.BarChart,
        unselectedIcon = Icons.Outlined.BarChart
    ),
    SETTINGS(
        route = MoneyTrackRoute.Settings,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )
}
