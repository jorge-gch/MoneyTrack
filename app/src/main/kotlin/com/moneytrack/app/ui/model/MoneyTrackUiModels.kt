package com.moneytrack.app.ui.model

import com.moneytrack.app.domain.model.TransactionType

data class CategoryUiModel(
    val id: Long,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val colorHex: Long,
    val isDefault: Boolean = false
)

data class TransactionUiModel(
    val id: Long,
    val description: String,
    val amount: Double,
    val type: TransactionType,
    val category: CategoryUiModel,
    val dateMillis: Long,
    val note: String = ""
)

enum class BudgetAlertLevel {
    NORMAL,
    WARNING_80,
    ALERT_90,
    EXCEEDED_100
}

data class BudgetUiModel(
    val id: Long,
    val category: CategoryUiModel?, // null = presupuesto general mensual
    val limitAmount: Double,
    val spentAmount: Double,
    val month: Int,
    val year: Int
) {
    val isGeneral: Boolean
        get() = category == null

    val title: String
        get() = category?.name ?: "Presupuesto general mensual"

    val remainingAmount: Double
        get() = limitAmount - spentAmount

    val rawProgress: Float
        get() = if (limitAmount <= 0.0) 0f else (spentAmount / limitAmount).toFloat()

    val clampedProgress: Float
        get() = rawProgress.coerceIn(0f, 1f)

    val percentageInt: Int
        get() = (rawProgress * 100f).toInt()

    val alertLevel: BudgetAlertLevel
        get() = when {
            rawProgress >= 1.0f -> BudgetAlertLevel.EXCEEDED_100
            rawProgress >= 0.9f -> BudgetAlertLevel.ALERT_90
            rawProgress >= 0.8f -> BudgetAlertLevel.WARNING_80
            else -> BudgetAlertLevel.NORMAL
        }
}

data class MonthlyComparisonPoint(
    val label: String,
    val income: Double,
    val expense: Double
)

data class CategoryExpenseSlice(
    val category: CategoryUiModel,
    val amount: Double,
    val percentage: Float
)

enum class StatisticsPeriod(val label: String) {
    THIS_MONTH("Este mes"),
    LAST_3_MONTHS("3 meses"),
    LAST_6_MONTHS("6 meses"),
    THIS_YEAR("Este año")
}
