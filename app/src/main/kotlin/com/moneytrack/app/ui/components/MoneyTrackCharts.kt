package com.moneytrack.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moneytrack.app.R
import com.moneytrack.app.domain.model.CurrencyCode
import com.moneytrack.app.ui.model.CategoryExpenseSlice
import com.moneytrack.app.ui.model.Formatters
import com.moneytrack.app.ui.model.MonthlyComparisonPoint
import com.moneytrack.app.ui.theme.MoneyTrackTheme
import com.moneytrack.app.ui.theme.resolveCategoryColor
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModel
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.ColumnCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.data.LineCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import java.util.Locale

@Composable
fun ExpenseDonutChart(
    slices: List<CategoryExpenseSlice>,
    currency: CurrencyCode,
    modifier: Modifier = Modifier
) {
    val isDark = MoneyTrackTheme.isDark
    val totalAmount = remember(slices) { slices.sumOf { it.amount } }
    val sliceColors = remember(slices, isDark) {
        slices.map { resolveCategoryColor(it.category.colorHex, isDark) }
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val sweepAnimation = remember { Animatable(0f) }
    var hasAnimated by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(slices.isNotEmpty()) {
        if (slices.isNotEmpty() && !hasAnimated) {
            sweepAnimation.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
            )
            hasAnimated = true
        } else if (slices.isNotEmpty()) {
            sweepAnimation.snapTo(1f)
        }
    }

    val chartDescription = if (slices.isEmpty() || totalAmount <= 0.0) {
        stringResource(R.string.chart_empty_expenses)
    } else {
        stringResource(
            R.string.chart_donut_content_description,
            Formatters.formatCurrency(totalAmount, currency),
            slices.size
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = chartDescription
                }
                .drawWithCache {
                    val strokeWidth = 28.dp.toPx()
                    val diameter = 168.dp.toPx().coerceAtMost(size.minDimension)
                    val arcDiameter = (diameter - strokeWidth).coerceAtLeast(0f)
                    val arcSize = Size(arcDiameter, arcDiameter)
                    val topLeft = Offset(
                        x = (size.width - arcDiameter) / 2f,
                        y = (size.height - arcDiameter) / 2f
                    )
                    val emptyStroke = Stroke(width = strokeWidth)
                    val sliceStroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)

                    onDrawBehind {
                        if (slices.isEmpty() || totalAmount <= 0.0) {
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = emptyStroke
                            )
                        } else {
                            var startAngle = -90f
                            val gapDegrees = if (slices.size > 1) 2.5f else 0f
                            val animFactor = sweepAnimation.value
                            for (index in slices.indices) {
                                val slice = slices[index]
                                val ratio = (slice.amount / totalAmount).toFloat()
                                val rawSweep = ratio * 360f * animFactor
                                val effectiveGap = if (rawSweep > gapDegrees * 2f) gapDegrees else 0f
                                val sweep = (rawSweep - effectiveGap).coerceAtLeast(0f)
                                if (sweep > 0.2f) {
                                    drawArc(
                                        color = sliceColors[index],
                                        startAngle = startAngle,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = sliceStroke
                                    )
                                }
                                startAngle += rawSweep
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.chart_total_expenses),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = Formatters.formatCompactCurrency(totalAmount, currency),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if (slices.isEmpty() || totalAmount <= 0.0) {
            Text(
                text = stringResource(R.string.chart_empty_expenses),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                slices.forEachIndexed { index, slice ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) {},
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(sliceColors[index])
                            )
                            Text(
                                text = slice.category.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f%%", slice.percentage),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = Formatters.formatCurrency(slice.amount, currency),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IncomeVsExpenseBarChart(
    points: List<MonthlyComparisonPoint>,
    currency: CurrencyCode,
    modifier: Modifier = Modifier
) {
    val hasValues = points.isNotEmpty() && points.any { it.income > 0.0 || it.expense > 0.0 }
    if (!hasValues) {
        EmptyChartState(
            message = stringResource(R.string.chart_empty_bar),
            modifier = modifier
        )
        return
    }

    val financeColors = MoneyTrackTheme.financeColors
    val chartDescription = stringResource(R.string.chart_bar_content_description, points.size)
    val chartModel = remember(points) {
        CartesianChartModel(
            ColumnCartesianLayerModel.build {
                series(points.map { it.income })
                series(points.map { it.expense })
            }
        )
    }

    val xFormatter = remember(points) {
        CartesianValueFormatter { _, value, _ ->
            points.getOrNull(value.toInt())?.label ?: ""
        }
    }
    val yFormatter = remember(currency) {
        CartesianValueFormatter { _, value, _ ->
            Formatters.formatCompactCurrency(value, currency)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ProvideVicoTheme(
            rememberM3VicoTheme(
                columnCartesianLayerColors = listOf(financeColors.income, financeColors.expense)
            )
        ) {
            val incomeBar = rememberLineComponent(
                fill = Fill(financeColors.income),
                thickness = 12.dp
            )
            val expenseBar = rememberLineComponent(
                fill = Fill(financeColors.expense),
                thickness = 12.dp
            )
            val columnLayer = rememberColumnCartesianLayer(
                columnProvider = ColumnCartesianLayer.ColumnProvider.series(incomeBar, expenseBar),
                mergeMode = { ColumnCartesianLayer.MergeMode.Grouped() }
            )
            val chart = rememberCartesianChart(
                columnLayer,
                startAxis = VerticalAxis.rememberStart(valueFormatter = yFormatter),
                bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = xFormatter)
            )
            CartesianChartHost(
                chart = chart,
                model = chartModel,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .semantics { contentDescription = chartDescription }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChartLegendDot(color = financeColors.income, label = stringResource(R.string.type_incomes))
            Spacer(modifier = Modifier.width(20.dp))
            ChartLegendDot(color = financeColors.expense, label = stringResource(R.string.type_expenses))
        }
    }
}

@Composable
fun ExpenseEvolutionLineChart(
    points: List<MonthlyComparisonPoint>,
    currency: CurrencyCode,
    modifier: Modifier = Modifier
) {
    val hasValues = points.isNotEmpty() && points.any { it.expense > 0.0 }
    if (!hasValues) {
        EmptyChartState(
            message = stringResource(R.string.chart_empty_line),
            modifier = modifier
        )
        return
    }

    val financeColors = MoneyTrackTheme.financeColors
    val chartDescription = stringResource(R.string.chart_line_content_description, points.size)
    val chartModel = remember(points) {
        CartesianChartModel(
            LineCartesianLayerModel.build {
                series(points.map { it.expense })
            }
        )
    }

    val xFormatter = remember(points) {
        CartesianValueFormatter { _, value, _ ->
            points.getOrNull(value.toInt())?.label ?: ""
        }
    }
    val yFormatter = remember(currency) {
        CartesianValueFormatter { _, value, _ ->
            Formatters.formatCompactCurrency(value, currency)
        }
    }

    ProvideVicoTheme(
        rememberM3VicoTheme(
            lineCartesianLayerColors = listOf(financeColors.expense)
        )
    ) {
        val line = LineCartesianLayer.rememberLine(
            fill = LineCartesianLayer.LineFill.single(Fill(financeColors.expense)),
            areaFill = LineCartesianLayer.AreaFill.single(
                Fill(financeColors.expense.copy(alpha = 0.18f))
            )
        )
        val lineLayer = rememberLineCartesianLayer(
            lineProvider = LineCartesianLayer.LineProvider.series(line)
        )
        val chart = rememberCartesianChart(
            lineLayer,
            startAxis = VerticalAxis.rememberStart(valueFormatter = yFormatter),
            bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = xFormatter)
        )
        CartesianChartHost(
            chart = chart,
            model = chartModel,
            modifier = modifier
                .fillMaxWidth()
                .height(200.dp)
                .padding(top = 4.dp)
                .semantics { contentDescription = chartDescription }
        )
    }
}

@Composable
private fun EmptyChartState(
    message: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ChartLegendDot(
    color: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
