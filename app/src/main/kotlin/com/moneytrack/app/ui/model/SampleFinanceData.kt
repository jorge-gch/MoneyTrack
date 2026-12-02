package com.moneytrack.app.ui.model

import com.moneytrack.app.domain.model.TransactionType
import java.time.LocalDate

/**
 * Datos de prueba exclusivos de la Tarea 2 para visualizar y navegar
 * todas las pantallas antes de conectar Room en las tareas posteriores.
 */
object SampleFinanceData {

    val expenseCategories: List<CategoryUiModel> = listOf(
        CategoryUiModel(1L, "Alimentación", TransactionType.EXPENSE, "restaurant", 0xFFEA580C, isDefault = true),
        CategoryUiModel(2L, "Transporte", TransactionType.EXPENSE, "directions_car", 0xFF0284C7, isDefault = true),
        CategoryUiModel(3L, "Vivienda", TransactionType.EXPENSE, "home", 0xFF0F766E, isDefault = true),
        CategoryUiModel(4L, "Entretenimiento", TransactionType.EXPENSE, "movie", 0xFF7C3AED, isDefault = true),
        CategoryUiModel(5L, "Salud", TransactionType.EXPENSE, "medical_services", 0xFFDC2626, isDefault = true),
        CategoryUiModel(6L, "Educación", TransactionType.EXPENSE, "school", 0xFF2563EB, isDefault = true),
        CategoryUiModel(7L, "Compras", TransactionType.EXPENSE, "shopping_bag", 0xFFDB2777, isDefault = true),
        CategoryUiModel(8L, "Servicios", TransactionType.EXPENSE, "bolt", 0xFFD97706, isDefault = true),
        CategoryUiModel(9L, "Otros", TransactionType.EXPENSE, "category", 0xFF475569, isDefault = true),
        CategoryUiModel(15L, "Mascotas", TransactionType.EXPENSE, "pets", 0xFF16A34A, isDefault = false)
    )

    val incomeCategories: List<CategoryUiModel> = listOf(
        CategoryUiModel(10L, "Salario", TransactionType.INCOME, "payments", 0xFF16A34A, isDefault = true),
        CategoryUiModel(11L, "Freelance", TransactionType.INCOME, "laptop_mac", 0xFF0F766E, isDefault = true),
        CategoryUiModel(12L, "Inversiones", TransactionType.INCOME, "trending_up", 0xFF0284C7, isDefault = true),
        CategoryUiModel(13L, "Negocios", TransactionType.INCOME, "storefront", 0xFF7C3AED, isDefault = true),
        CategoryUiModel(14L, "Otros", TransactionType.INCOME, "attach_money", 0xFF475569, isDefault = true)
    )

    val allCategories: List<CategoryUiModel> = expenseCategories + incomeCategories

    private fun cat(id: Long): CategoryUiModel = allCategories.first { it.id == id }

    private fun daysAgo(days: Long): Long {
        return Formatters.localDateToMillis(LocalDate.now().minusDays(days))
    }

    val sampleTransactions: List<TransactionUiModel> = listOf(
        TransactionUiModel(
            id = 1L,
            description = "Salario mensual",
            amount = 4_200_000.0,
            type = TransactionType.INCOME,
            category = cat(10L),
            dateMillis = daysAgo(1),
            note = "Nómina quincena y cierre de mes"
        ),
        TransactionUiModel(
            id = 2L,
            description = "Mercado semanal",
            amount = 285_000.0,
            type = TransactionType.EXPENSE,
            category = cat(1L),
            dateMillis = daysAgo(1),
            note = "Frutas, verduras y proteínas"
        ),
        TransactionUiModel(
            id = 3L,
            description = "Arriendo apartamento",
            amount = 1_350_000.0,
            type = TransactionType.EXPENSE,
            category = cat(3L),
            dateMillis = daysAgo(2),
            note = "Incluye administración"
        ),
        TransactionUiModel(
            id = 4L,
            description = "Proyecto app móvil",
            amount = 950_000.0,
            type = TransactionType.INCOME,
            category = cat(11L),
            dateMillis = daysAgo(4),
            note = "Diseño UI y prototipo"
        ),
        TransactionUiModel(
            id = 5L,
            description = "Transporte y combustible",
            amount = 165_000.0,
            type = TransactionType.EXPENSE,
            category = cat(2L),
            dateMillis = daysAgo(5),
            note = ""
        ),
        TransactionUiModel(
            id = 6L,
            description = "Energía e Internet",
            amount = 240_000.0,
            type = TransactionType.EXPENSE,
            category = cat(8L),
            dateMillis = daysAgo(7),
            note = "Pago automático"
        ),
        TransactionUiModel(
            id = 7L,
            description = "Cine y cena",
            amount = 148_000.0,
            type = TransactionType.EXPENSE,
            category = cat(4L),
            dateMillis = daysAgo(9),
            note = "Salida fin de semana"
        ),
        TransactionUiModel(
            id = 8L,
            description = "Dividendos CDT",
            amount = 180_000.0,
            type = TransactionType.INCOME,
            category = cat(12L),
            dateMillis = daysAgo(12),
            note = ""
        ),
        TransactionUiModel(
            id = 9L,
            description = "Consulta odontológica",
            amount = 210_000.0,
            type = TransactionType.EXPENSE,
            category = cat(5L),
            dateMillis = daysAgo(15),
            note = "Control semestral"
        ),
        TransactionUiModel(
            id = 10L,
            description = "Ropa deportiva",
            amount = 320_000.0,
            type = TransactionType.EXPENSE,
            category = cat(7L),
            dateMillis = daysAgo(20),
            note = ""
        )
    )

    val sampleBudgets: List<BudgetUiModel> = run {
        val now = LocalDate.now()
        listOf(
            BudgetUiModel(
                id = 1L,
                category = null,
                limitAmount = 3_200_000.0,
                spentAmount = 2_718_000.0, // ~84.9% -> alerta 80%
                month = now.monthValue,
                year = now.year
            ),
            BudgetUiModel(
                id = 2L,
                category = cat(1L), // Alimentación ~82%
                limitAmount = 700_000.0,
                spentAmount = 575_000.0,
                month = now.monthValue,
                year = now.year
            ),
            BudgetUiModel(
                id = 3L,
                category = cat(2L), // Transporte 92%
                limitAmount = 300_000.0,
                spentAmount = 276_000.0,
                month = now.monthValue,
                year = now.year
            ),
            BudgetUiModel(
                id = 4L,
                category = cat(4L), // Entretenimiento 106% -> excedido
                limitAmount = 200_000.0,
                spentAmount = 212_000.0,
                month = now.monthValue,
                year = now.year
            ),
            BudgetUiModel(
                id = 5L,
                category = cat(8L), // Servicios 60% -> normal
                limitAmount = 400_000.0,
                spentAmount = 240_000.0,
                month = now.monthValue,
                year = now.year
            )
        )
    }

    val monthlySeries: List<MonthlyComparisonPoint> = listOf(
        MonthlyComparisonPoint("Jul", 4_400_000.0, 2_850_000.0),
        MonthlyComparisonPoint("Ago", 4_650_000.0, 3_120_000.0),
        MonthlyComparisonPoint("Sep", 4_500_000.0, 2_780_000.0),
        MonthlyComparisonPoint("Oct", 5_100_000.0, 3_050_000.0),
        MonthlyComparisonPoint("Nov", 4_900_000.0, 2_920_000.0),
        MonthlyComparisonPoint("Dic", 5_330_000.0, 2_718_000.0)
    )

    val expenseSlices: List<CategoryExpenseSlice> = run {
        val raw = listOf(
            cat(3L) to 1_350_000.0,
            cat(1L) to 575_000.0,
            cat(7L) to 320_000.0,
            cat(8L) to 240_000.0,
            cat(5L) to 210_000.0,
            cat(4L) to 148_000.0
        )
        val total = raw.sumOf { it.second }.coerceAtLeast(1.0)
        raw.map { (category, amount) ->
            CategoryExpenseSlice(
                category = category,
                amount = amount,
                percentage = ((amount / total) * 100.0).toFloat()
            )
        }
    }
}
