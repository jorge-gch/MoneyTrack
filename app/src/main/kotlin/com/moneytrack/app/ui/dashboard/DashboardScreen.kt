package com.moneytrack.app.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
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
    viewModel: DashboardViewModel = viewModel(factory = MoneyTrackViewModelFactory.Factory),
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
    val isDark = MoneyTrackTheme.isDark

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header", contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = uiState.currentMonthLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = CircleShape,
                    color = if (isDark) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }
        }

        item(key = "hero", contentType = "hero") {
            TotalBalanceHeroCard(
                totalBalance = uiState.totalBalance,
                monthlyBalance = uiState.monthlyBalance,
                currency = currency
            )
        }

        item(key = "metrics", contentType = "metrics") {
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

        item(key = "quick_actions", contentType = "actions") {
            QuickTransactionActions(
                onIncomeClick = { onAddTransactionClick(TransactionType.INCOME) },
                onExpenseClick = { onAddTransactionClick(TransactionType.EXPENSE) }
            )
        }

        item(key = "expense_section", contentType = "section") {
            SectionHeader(
                title = stringResource(R.string.dashboard_expense_summary),
                actionLabel = stringResource(R.string.nav_statistics),
                onActionClick = onViewStatisticsClick
            )
        }

        item(key = "expense_chart", contentType = "chart") {
            MoneyTrackCard(shape = MaterialTheme.shapes.large) {
                Box(modifier = Modifier.padding(16.dp)) {
                    ExpenseDonutChart(
                        slices = uiState.expenseSummarySlices,
                        currency = currency
                    )
                }
            }
        }

        item(key = "budgets_section", contentType = "section") {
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
            item(key = "budget_alerts", contentType = "alert") {
                Surface(
                    modifier = Modifier.semantics(mergeDescendants = true) {},
                    shape = MaterialTheme.shapes.medium,
                    color = financeColors.warningContainer,
                    border = BorderStroke(1.dp, financeColors.warning.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = financeColors.onWarningContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (uiState.activeBudgetAlertsCount == 1) {
                                stringResource(R.string.dashboard_alert_single)
                            } else {
                                stringResource(R.string.dashboard_alert_multiple, uiState.activeBudgetAlertsCount)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = financeColors.onWarningContainer
                        )
                    }
                }
            }
        }

        if (!uiState.isLoading && uiState.highlightedBudgets.isEmpty()) {
            item(key = "empty_budgets", contentType = "empty") {
                MoneyTrackCard(shape = MaterialTheme.shapes.large) {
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

        item(key = "recent_section", contentType = "section") {
            SectionHeader(
                title = stringResource(R.string.dashboard_recent_transactions),
                actionLabel = stringResource(R.string.action_view_all),
                onActionClick = onViewAllTransactionsClick
            )
        }

        if (!uiState.isLoading && uiState.recentTransactions.isEmpty()) {
            item(key = "empty_transactions", contentType = "empty") {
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

        item(key = "bottom_spacer", contentType = "spacer") {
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

    val heroBrush = remember(gradientStart, gradientEnd) {
        Brush.linearGradient(colors = listOf(gradientStart, gradientEnd))
    }

    Card(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.extraLarge,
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
                .background(brush = heroBrush)
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.dashboard_total_balance),
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor.copy(alpha = 0.88f)
                )
                Text(
                    text = Formatters.formatCurrency(totalBalance, currency),
                    style = MaterialTheme.typography.displaySmall,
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
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = financeColors.incomeContainer,
                contentColor = financeColors.onIncomeContainer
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
                style = MaterialTheme.typography.labelLarge
            )
        }

        Button(
            onClick = onExpenseClick,
            modifier = Modifier
                .weight(1f)
                .height(50.dp),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = financeColors.expenseContainer,
                contentColor = financeColors.onExpenseContainer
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
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun DashboardScreenPreview() {
    MoneyTrackTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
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
}

private fun previewDashboardState(): DashboardUiState {
    val transactions = SampleFinanceData.sampleTransactions
    val income = transactions.asSequence().filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    val expense = transactions.asSequence().filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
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
