package com.moneytrack.app.ui.model

import androidx.compose.runtime.Immutable
import com.moneytrack.app.domain.model.TransactionType

@Immutable
data class CategoryUiModel(
    val id: Long,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val colorHex: Long,
    val isDefault: Boolean = false
)

@Immutable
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

@Immutable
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

    private val progressRatio: Double
        get() = if (limitAmount <= 0.0) 0.0 else (spentAmount / limitAmount)

    val clampedProgress: Float
        get() = progressRatio.toFloat().coerceIn(0f, 1f)

    val percentageInt: Int
        get() = ((progressRatio * 100.0) + 1e-9).toInt()

    val alertLevel: BudgetAlertLevel
        get() = when {
            progressRatio >= 1.0 -> BudgetAlertLevel.EXCEEDED_100
            progressRatio >= 0.9 -> BudgetAlertLevel.ALERT_90
            progressRatio >= 0.8 -> BudgetAlertLevel.WARNING_80
            else -> BudgetAlertLevel.NORMAL
        }
}

@Immutable
data class MonthlyComparisonPoint(
    val label: String,
    val income: Double,
    val expense: Double
) {
    val balance: Double
        get() = income - expense
}

@Immutable
data class CategoryExpenseSlice(
    val category: CategoryUiModel,
    val amount: Double,
    val percentage: Float
)

enum class StatisticsPeriod(val label: String) {
    THIS_MONTH("Este mes"),
    LAST_3_MONTHS("3 meses"),
    LAST_6_MONTHS("6 meses"),
    THIS_YEAR("Este año"),
    ALL_TIME("Todo")
}
