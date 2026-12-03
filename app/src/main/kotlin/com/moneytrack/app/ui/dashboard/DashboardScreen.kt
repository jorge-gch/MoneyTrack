package com.moneytrack.app.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.domain.model.CurrencyCode
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.ui.MoneyTrackViewModelFactory
import com.moneytrack.app.ui.components.BudgetProgressCard
import com.moneytrack.app.ui.components.ExpenseDonutChart
import com.moneytrack.app.ui.components.MetricSummaryCard
import com.moneytrack.app.ui.components.SectionHeader
import com.moneytrack.app.ui.components.TransactionItemCard
import com.moneytrack.app.ui.model.Formatters
import com.moneytrack.app.ui.model.SampleFinanceData
import com.moneytrack.app.ui.theme.MoneyTrackTheme

@Composable
fun DashboardScreen(
    currency: CurrencyCode,
    onAddTransactionClick: (TransactionType) -> Unit,
    onTransactionClick: (Long) -> Unit,
    onViewAllTransactionsClick: () -> Unit,
    onViewBudgetsClick: () -> Unit,
    onViewStatisticsClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = viewModel(factory = MoneyTrackViewModelFactory.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DashboardContent(
        uiState = uiState,
        currency = currency,
        onAddTransactionClick = onAddTransactionClick,
        onTransactionClick = onTransactionClick,
        onViewAllTransactionsClick = onViewAllTransactionsClick,
        onViewBudgetsClick = onViewBudgetsClick,
        onViewStatisticsClick = onViewStatisticsClick,
        modifier = modifier
    )
}

@Composable
internal fun DashboardContent(
    uiState: DashboardUiState,
    currency: CurrencyCode,
    onAddTransactionClick: (TransactionType) -> Unit,
    onTransactionClick: (Long) -> Unit,
    onViewAllTransactionsClick: () -> Unit,
    onViewBudgetsClick: () -> Unit,
    onViewStatisticsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = MoneyTrackTheme.financeColors

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "MoneyTrack",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = uiState.currentMonthLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = "MoneyTrack",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        item {
            TotalBalanceHeroCard(
                totalBalance = uiState.totalBalance,
                monthlyBalance = uiState.monthlyBalance,
                currency = currency
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricSummaryCard(
                    title = "Ingresos del mes",
                    amountText = Formatters.formatCurrency(uiState.monthlyIncome, currency),
                    icon = Icons.Outlined.ArrowDownward,
                    accentColor = financeColors.income,
                    containerColor = financeColors.incomeContainer,
                    modifier = Modifier.weight(1f)
                )
                MetricSummaryCard(
                    title = "Gastos del mes",
                    amountText = Formatters.formatCurrency(uiState.monthlyExpense, currency),
                    icon = Icons.Outlined.ArrowUpward,
                    accentColor = financeColors.expense,
                    containerColor = financeColors.expenseContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            QuickTransactionActions(
                onIncomeClick = { onAddTransactionClick(TransactionType.INCOME) },
                onExpenseClick = { onAddTransactionClick(TransactionType.EXPENSE) }
            )
        }

        item {
            SectionHeader(
                title = "Resumen visual de gastos",
                actionLabel = "Estadísticas",
                onActionClick = onViewStatisticsClick
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
            ) {
                Box(modifier = Modifier.padding(16.dp)) {
                    ExpenseDonutChart(
                        slices = uiState.expenseSummarySlices,
                        currency = currency
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "Resumen de presupuestos",
                actionLabel = if (uiState.highlightedBudgets.isNotEmpty()) "Ver todos" else "Configurar",
                onActionClick = onViewBudgetsClick
            )
        }

        if (uiState.activeBudgetAlertsCount > 0) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = financeColors.warning.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, financeColors.warning.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = "Alerta de presupuestos",
                            tint = financeColors.warning,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (uiState.activeBudgetAlertsCount == 1) {
                                "Tienes 1 presupuesto en nivel de alerta este mes."
                            } else {
                                "Tienes ${uiState.activeBudgetAlertsCount} presupuestos en nivel de alerta este mes."
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        if (uiState.highlightedBudgets.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Sin presupuestos este mes",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Define límites mensuales para controlar tus gastos automáticamente.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(onClick = onViewBudgetsClick) {
                            Text("Crear")
                        }
                    }
                }
            }
        } else {
            items(uiState.highlightedBudgets, key = { it.id }) { budget ->
                BudgetProgressCard(
                    budget = budget,
                    currency = currency,
                    onClick = onViewBudgetsClick
                )
            }
        }

        item {
            SectionHeader(
                title = "Últimas transacciones",
                actionLabel = "Ver todas",
                onActionClick = onViewAllTransactionsClick
            )
        }

        if (uiState.recentTransactions.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Aún no tienes movimientos",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Usa los botones de Ingreso o Gasto para registrar tu primer movimiento local.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(uiState.recentTransactions, key = { it.id }) { transaction ->
                TransactionItemCard(
                    transaction = transaction,
                    currency = currency,
                    onClick = { onTransactionClick(transaction.id) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun TotalBalanceHeroCard(
    totalBalance: Double,
    monthlyBalance: Double,
    currency: CurrencyCode
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(primary, tertiary)
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Saldo total disponible",
                    style = MaterialTheme.typography.bodyMedium,
                    color = onPrimary.copy(alpha = 0.86f)
                )
                Text(
                    text = Formatters.formatCurrency(totalBalance, currency),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = onPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = onPrimary.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                            contentDescription = "Balance mensual",
                            tint = onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Balance del mes: ${
                                Formatters.formatCurrency(
                                    monthlyBalance,
                                    currency,
                                    showPositiveSign = true
                                )
                            }",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickTransactionActions(
    onIncomeClick: () -> Unit,
    onExpenseClick: () -> Unit
) {
    val financeColors = MoneyTrackTheme.financeColors

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onIncomeClick,
            modifier = Modifier
                .weight(1f)
                .height(50.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = financeColors.incomeContainer,
                contentColor = financeColors.income
            )
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Ingreso",
                fontWeight = FontWeight.SemiBold
            )
        }

        Button(
            onClick = onExpenseClick,
            modifier = Modifier
                .weight(1f)
                .height(50.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = financeColors.expenseContainer,
                contentColor = financeColors.expense
            )
        ) {
            Icon(
                imageVector = Icons.Outlined.Remove,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Gasto",
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DashboardScreenLightPreview() {
    MoneyTrackTheme(darkTheme = false) {
        DashboardContent(
            uiState = previewDashboardState(),
            currency = CurrencyCode.COP,
            onAddTransactionClick = {},
            onTransactionClick = {},
            onViewAllTransactionsClick = {},
            onViewBudgetsClick = {},
            onViewStatisticsClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DashboardScreenDarkPreview() {
    MoneyTrackTheme(darkTheme = true) {
        DashboardContent(
            uiState = previewDashboardState(),
            currency = CurrencyCode.COP,
            onAddTransactionClick = {},
            onTransactionClick = {},
            onViewAllTransactionsClick = {},
            onViewBudgetsClick = {},
            onViewStatisticsClick = {}
        )
    }
}

private fun previewDashboardState(): DashboardUiState {
    val transactions = SampleFinanceData.sampleTransactions
    val income = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    val expense = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    return DashboardUiState(
        currentMonthLabel = "Diciembre 2026",
        totalBalance = 8_450_000.0 + (income - expense),
        monthlyIncome = income,
        monthlyExpense = expense,
        monthlyBalance = income - expense,
        recentTransactions = transactions.take(5),
        expenseSummarySlices = SampleFinanceData.expenseSlices.take(4),
        highlightedBudgets = SampleFinanceData.sampleBudgets.take(3),
        activeBudgetAlertsCount = 3
    )
}
