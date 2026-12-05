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
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.R
import com.moneytrack.app.domain.model.CurrencyCode
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.ui.MoneyTrackViewModelFactory
import com.moneytrack.app.ui.components.BudgetProgressCard
import com.moneytrack.app.ui.components.EmptyStateCard
import com.moneytrack.app.ui.components.ExpenseDonutChart
import com.moneytrack.app.ui.components.MetricSummaryCard
import com.moneytrack.app.ui.components.MoneyTrackCard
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
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshCurrentDate()
        onPauseOrDispose {}
    }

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
                    title = stringResource(R.string.dashboard_monthly_income),
                    amountText = Formatters.formatCurrency(uiState.monthlyIncome, currency),
                    icon = Icons.Outlined.ArrowDownward,
                    accentColor = financeColors.income,
                    containerColor = financeColors.incomeContainer,
                    modifier = Modifier.weight(1f)
                )
                MetricSummaryCard(
                    title = stringResource(R.string.dashboard_monthly_expense),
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
                title = stringResource(R.string.dashboard_expense_summary),
                actionLabel = stringResource(R.string.nav_statistics),
                onActionClick = onViewStatisticsClick
            )
        }

        item {
            MoneyTrackCard(cornerRadius = 22.dp) {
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
                title = stringResource(R.string.dashboard_budgets_summary),
                actionLabel = if (uiState.highlightedBudgets.isNotEmpty()) {
                    stringResource(R.string.action_view_all_budgets)
                } else {
                    stringResource(R.string.action_configure)
                },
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
                            contentDescription = stringResource(R.string.budgets_alerts_title),
                            tint = financeColors.warning,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (uiState.activeBudgetAlertsCount == 1) {
                                stringResource(R.string.dashboard_alert_single)
                            } else {
                                stringResource(R.string.dashboard_alert_multiple, uiState.activeBudgetAlertsCount)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        if (!uiState.isLoading && uiState.highlightedBudgets.isEmpty()) {
            item {
                MoneyTrackCard(cornerRadius = 18.dp) {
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
                                text = stringResource(R.string.dashboard_no_budgets_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.dashboard_no_budgets_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(onClick = onViewBudgetsClick) {
                            Text(stringResource(R.string.action_create))
                        }
                    }
                }
            }
        } else {
            items(
                items = uiState.highlightedBudgets,
                key = { "budget_${it.id}" },
                contentType = { "budget" }
            ) { budget ->
                BudgetProgressCard(
                    budget = budget,
                    currency = currency,
                    onClick = onViewBudgetsClick
                )
            }
        }

        item {
            SectionHeader(
                title = stringResource(R.string.dashboard_recent_transactions),
                actionLabel = stringResource(R.string.action_view_all),
                onActionClick = onViewAllTransactionsClick
            )
        }

        if (!uiState.isLoading && uiState.recentTransactions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    title = stringResource(R.string.dashboard_no_transactions_title),
                    subtitle = stringResource(R.string.dashboard_no_transactions_subtitle),
                    actionLabel = stringResource(R.string.dashboard_register_expense),
                    onActionClick = { onAddTransactionClick(TransactionType.EXPENSE) }
                )
            }
        } else {
            items(
                items = uiState.recentTransactions,
                key = { "transaction_${it.id}" },
                contentType = { "transaction" }
            ) { transaction ->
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
    val isDark = MoneyTrackTheme.isDark
    val gradientStart = if (isDark) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.primary
    }
    val gradientEnd = if (isDark) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.tertiary
    }
    val contentColor = if (isDark) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimary
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 2.dp),
        border = if (isDark) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
        } else {
            null
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(gradientStart, gradientEnd)
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.dashboard_total_balance),
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor.copy(alpha = 0.86f)
                )
                Text(
                    text = Formatters.formatCurrency(totalBalance, currency),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = contentColor.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.dashboard_monthly_balance,
                                Formatters.formatCurrency(
                                    monthlyBalance,
                                    currency,
                                    showPositiveSign = true
                                )
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor,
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
                text = stringResource(R.string.type_income),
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
                text = stringResource(R.string.type_expense),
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
