package com.moneytrack.app.ui.statistics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.R
import com.moneytrack.app.domain.model.CurrencyCode
import com.moneytrack.app.ui.MoneyTrackViewModelFactory
import com.moneytrack.app.ui.components.CategoryIconBadge
import com.moneytrack.app.ui.components.ExpenseDonutChart
import com.moneytrack.app.ui.components.ExpenseEvolutionLineChart
import com.moneytrack.app.ui.components.IncomeVsExpenseBarChart
import com.moneytrack.app.ui.components.MetricSummaryCard
import com.moneytrack.app.ui.components.MoneyTrackCard
import com.moneytrack.app.ui.components.SectionHeader
import com.moneytrack.app.ui.model.Formatters
import com.moneytrack.app.ui.model.SampleFinanceData
import com.moneytrack.app.ui.model.StatisticsPeriod
import com.moneytrack.app.ui.theme.MoneyTrackTheme
import java.util.Locale
import kotlin.math.abs

@Composable
fun StatisticsScreen(
    currency: CurrencyCode,
    modifier: Modifier = Modifier,
    viewModel: StatisticsViewModel = viewModel(factory = MoneyTrackViewModelFactory.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    StatisticsContent(
        uiState = uiState,
        currency = currency,
        onPeriodSelect = viewModel::selectPeriod,
        modifier = modifier
    )
}

@Composable
internal fun StatisticsContent(
    uiState: StatisticsUiState,
    currency: CurrencyCode,
    onPeriodSelect: (StatisticsPeriod) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = MoneyTrackTheme.financeColors

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.stats_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatisticsPeriod.entries.forEach { period ->
                    val periodLabel = when (period) {
                        StatisticsPeriod.THIS_MONTH -> stringResource(R.string.stats_period_this_month)
                        StatisticsPeriod.LAST_3_MONTHS -> stringResource(R.string.stats_period_3_months)
                        StatisticsPeriod.LAST_6_MONTHS -> stringResource(R.string.stats_period_6_months)
                        StatisticsPeriod.THIS_YEAR -> stringResource(R.string.stats_period_this_year)
                        StatisticsPeriod.ALL_TIME -> stringResource(R.string.stats_period_all_time)
                    }
                    FilterChip(
                        selected = uiState.selectedPeriod == period,
                        onClick = { onPeriodSelect(period) },
                        label = { Text(periodLabel) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricSummaryCard(
                    title = stringResource(R.string.type_incomes),
                    amountText = Formatters.formatCompactCurrency(uiState.totalIncome, currency),
                    icon = Icons.Outlined.ArrowDownward,
                    accentColor = financeColors.income,
                    containerColor = financeColors.incomeContainer,
                    modifier = Modifier.weight(1f)
                )
                MetricSummaryCard(
                    title = stringResource(R.string.type_expenses),
                    amountText = Formatters.formatCompactCurrency(uiState.totalExpense, currency),
                    icon = Icons.Outlined.ArrowUpward,
                    accentColor = financeColors.expense,
                    containerColor = financeColors.expenseContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            MoneyTrackCard(cornerRadius = 20.dp) {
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
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.stats_period_balance),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = Formatters.formatCurrency(uiState.balance, currency, showPositiveSign = true),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (uiState.balance >= 0) financeColors.income else financeColors.expense,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val (deltaColor, deltaText) = when {
                        !uiState.hasPreviousMonthComparison && uiState.currentMonthExpense > 0.0 -> {
                            financeColors.expense to stringResource(R.string.stats_no_prev_expense)
                        }
                        !uiState.hasPreviousMonthComparison -> {
                            MaterialTheme.colorScheme.onSurfaceVariant to stringResource(R.string.stats_no_changes)
                        }
                        uiState.expenseChangePercentVsPrevious > 0.0 -> {
                            financeColors.expense to stringResource(
                                R.string.stats_vs_prev_month,
                                String.format(Locale.US, "+%.1f%%", abs(uiState.expenseChangePercentVsPrevious))
                            )
                        }
                        uiState.expenseChangePercentVsPrevious < 0.0 -> {
                            financeColors.income to stringResource(
                                R.string.stats_vs_prev_month,
                                String.format(Locale.US, "-%.1f%%", abs(uiState.expenseChangePercentVsPrevious))
                            )
                        }
                        else -> {
                            MaterialTheme.colorScheme.onSurfaceVariant to stringResource(
                                R.string.stats_vs_prev_month,
                                "0.0%"
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = deltaColor.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.CompareArrows,
                                contentDescription = null,
                                tint = deltaColor
                            )
                            Text(
                                text = deltaText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = deltaColor
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = stringResource(R.string.stats_income_vs_expense))
        }
        item {
            ChartCardContainer {
                IncomeVsExpenseBarChart(
                    points = uiState.monthlySeries,
                    currency = currency
                )
            }
        }

        item {
            val evolutionTitle = if (uiState.selectedPeriod == StatisticsPeriod.THIS_MONTH) {
                stringResource(R.string.stats_weekly_evolution)
            } else {
                stringResource(R.string.stats_monthly_evolution)
            }
            SectionHeader(title = evolutionTitle)
        }
        item {
            ChartCardContainer {
                ExpenseEvolutionLineChart(
                    points = uiState.expenseEvolutionSeries,
                    currency = currency
                )
            }
        }

        item {
            SectionHeader(title = stringResource(R.string.stats_expense_distribution))
        }
        item {
            ChartCardContainer {
                ExpenseDonutChart(
                    slices = uiState.expenseSlices,
                    currency = currency
                )
            }
        }

        item {
            SectionHeader(title = stringResource(R.string.stats_top_categories))
        }
        item {
            MoneyTrackCard(cornerRadius = 22.dp) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (uiState.expenseSlices.isEmpty()) {
                        Text(
                            text = stringResource(R.string.stats_no_expenses_period),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        uiState.expenseSlices.forEach { slice ->
                            val catColor = Color(slice.category.colorHex)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CategoryIconBadge(
                                            category = slice.category,
                                            size = 34.dp,
                                            iconSize = 18.dp
                                        )
                                        Text(
                                            text = slice.category.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${Formatters.formatCurrency(slice.amount, currency)} (${String.format(Locale.US, "%.1f%%", slice.percentage)})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (slice.percentage / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = catColor,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    strokeCap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }
        }

        if (uiState.monthlySeries.isNotEmpty()) {
            item {
                SectionHeader(title = stringResource(R.string.stats_monthly_detail))
            }
            item {
                MoneyTrackCard(cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        uiState.monthlySeries.reversed().forEachIndexed { index, point ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = point.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(0.9f)
                                )
                                Column(
                                    modifier = Modifier.weight(1.4f),
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.stats_income_expense_compact,
                                            Formatters.formatCompactCurrency(point.income, currency),
                                            Formatters.formatCompactCurrency(point.expense, currency)
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.transactions_balance_label,
                                            Formatters.formatCurrency(
                                                amount = point.balance,
                                                currency = currency,
                                                showPositiveSign = true
                                            )
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (point.balance >= 0) financeColors.income else financeColors.expense
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ChartCardContainer(
    content: @Composable () -> Unit
) {
    MoneyTrackCard(cornerRadius = 22.dp) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun StatisticsScreenPreview() {
    val totalIncome = SampleFinanceData.monthlySeries.sumOf { it.income }
    val totalExpense = SampleFinanceData.monthlySeries.sumOf { it.expense }
    MoneyTrackTheme {
        StatisticsContent(
            uiState = StatisticsUiState(
                totalIncome = totalIncome,
                totalExpense = totalExpense,
                balance = totalIncome - totalExpense,
                monthlySeries = SampleFinanceData.monthlySeries,
                expenseEvolutionSeries = SampleFinanceData.monthlySeries,
                expenseSlices = SampleFinanceData.expenseSlices
            ),
            currency = CurrencyCode.COP,
            onPeriodSelect = {}
        )
    }
}
