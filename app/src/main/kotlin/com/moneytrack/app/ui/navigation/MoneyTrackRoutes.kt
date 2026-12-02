package com.moneytrack.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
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
    val icon: ImageVector
) {
    DASHBOARD(
        route = MoneyTrackRoute.Dashboard,
        labelRes = R.string.nav_dashboard,
        icon = Icons.Outlined.Dashboard
    ),
    TRANSACTIONS(
        route = MoneyTrackRoute.Transactions,
        labelRes = R.string.nav_transactions,
        icon = Icons.AutoMirrored.Outlined.ReceiptLong
    ),
    BUDGETS(
        route = MoneyTrackRoute.Budgets,
        labelRes = R.string.nav_budgets,
        icon = Icons.Outlined.AccountBalanceWallet
    ),
    STATISTICS(
        route = MoneyTrackRoute.Statistics,
        labelRes = R.string.nav_statistics,
        icon = Icons.Outlined.BarChart
    ),
    SETTINGS(
        route = MoneyTrackRoute.Settings,
        labelRes = R.string.nav_settings,
        icon = Icons.Outlined.Settings
    )
}
