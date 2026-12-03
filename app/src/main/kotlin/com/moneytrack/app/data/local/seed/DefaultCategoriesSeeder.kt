package com.moneytrack.app.data.local.seed

import com.moneytrack.app.data.local.entity.CategoryEntity
import com.moneytrack.app.domain.model.TransactionType

object DefaultCategoriesSeeder {
    fun getDefaultCategories(): List<CategoryEntity> = listOf(
        // Gastos predeterminados
        CategoryEntity(
            name = "Alimentación",
            type = TransactionType.EXPENSE,
            iconKey = "restaurant",
            colorHex = 0xFFEA580C,
            isDefault = true
        ),
        CategoryEntity(
            name = "Transporte",
            type = TransactionType.EXPENSE,
            iconKey = "directions_car",
            colorHex = 0xFF0284C7,
            isDefault = true
        ),
        CategoryEntity(
            name = "Vivienda",
            type = TransactionType.EXPENSE,
            iconKey = "home",
            colorHex = 0xFF0F766E,
            isDefault = true
        ),
        CategoryEntity(
            name = "Entretenimiento",
            type = TransactionType.EXPENSE,
            iconKey = "movie",
            colorHex = 0xFF7C3AED,
            isDefault = true
        ),
        CategoryEntity(
            name = "Salud",
            type = TransactionType.EXPENSE,
            iconKey = "medical_services",
            colorHex = 0xFFDC2626,
            isDefault = true
        ),
        CategoryEntity(
            name = "Educación",
            type = TransactionType.EXPENSE,
            iconKey = "school",
            colorHex = 0xFF2563EB,
            isDefault = true
        ),
        CategoryEntity(
            name = "Compras",
            type = TransactionType.EXPENSE,
            iconKey = "shopping_bag",
            colorHex = 0xFFDB2777,
            isDefault = true
        ),
        CategoryEntity(
            name = "Servicios",
            type = TransactionType.EXPENSE,
            iconKey = "bolt",
            colorHex = 0xFFD97706,
            isDefault = true
        ),
        CategoryEntity(
            name = "Otros",
            type = TransactionType.EXPENSE,
            iconKey = "category",
            colorHex = 0xFF475569,
            isDefault = true
        ),

        // Ingresos predeterminados
        CategoryEntity(
            name = "Salario",
            type = TransactionType.INCOME,
            iconKey = "payments",
            colorHex = 0xFF16A34A,
            isDefault = true
        ),
        CategoryEntity(
            name = "Freelance",
            type = TransactionType.INCOME,
            iconKey = "laptop_mac",
            colorHex = 0xFF0F766E,
            isDefault = true
        ),
        CategoryEntity(
            name = "Inversiones",
            type = TransactionType.INCOME,
            iconKey = "trending_up",
            colorHex = 0xFF0284C7,
            isDefault = true
        ),
        CategoryEntity(
            name = "Negocios",
            type = TransactionType.INCOME,
            iconKey = "storefront",
            colorHex = 0xFF7C3AED,
            isDefault = true
        ),
        CategoryEntity(
            name = "Otros",
            type = TransactionType.INCOME,
            iconKey = "attach_money",
            colorHex = 0xFF475569,
            isDefault = true
        )
    )
}
