package com.moneytrack.app

import com.moneytrack.app.data.local.converter.RoomConverters
import com.moneytrack.app.data.local.entity.BudgetEntity
import com.moneytrack.app.data.local.entity.CategoryEntity
import com.moneytrack.app.data.local.entity.TransactionEntity
import com.moneytrack.app.data.local.relation.BudgetWithCategory
import com.moneytrack.app.data.local.relation.TransactionWithCategory
import com.moneytrack.app.data.local.seed.DefaultCategoriesSeeder
import com.moneytrack.app.data.mapper.toDomain
import com.moneytrack.app.data.mapper.toEntity
import com.moneytrack.app.data.mapper.toUiModel
import com.moneytrack.app.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DatabaseModelsAndMappersTest {

    @Test
    fun defaultCategoriesSeederContainsRequiredExpenseAndIncomeCategories() {
        val categories = DefaultCategoriesSeeder.getDefaultCategories()
        val expenseNames = categories.filter { it.type == TransactionType.EXPENSE }.map { it.name }
        val incomeNames = categories.filter { it.type == TransactionType.INCOME }.map { it.name }

        assertEquals(9, expenseNames.size)
        assertTrue(
            expenseNames.containsAll(
                listOf(
                    "Alimentación",
                    "Transporte",
                    "Vivienda",
                    "Entretenimiento",
                    "Salud",
                    "Educación",
                    "Compras",
                    "Servicios",
                    "Otros"
                )
            )
        )

        assertEquals(5, incomeNames.size)
        assertTrue(
            incomeNames.containsAll(
                listOf("Salario", "Freelance", "Inversiones", "Negocios", "Otros")
            )
        )
        assertTrue(categories.all { it.isDefault })
    }

    @Test
    fun roomConvertersRoundTripTransactionType() {
        val converters = RoomConverters()
        assertEquals("INCOME", converters.fromTransactionType(TransactionType.INCOME))
        assertEquals("EXPENSE", converters.fromTransactionType(TransactionType.EXPENSE))
        assertEquals(TransactionType.INCOME, converters.toTransactionType("INCOME"))
        assertEquals(TransactionType.EXPENSE, converters.toTransactionType("EXPENSE"))
        assertEquals(TransactionType.EXPENSE, converters.toTransactionType("UNKNOWN"))
    }

    @Test
    fun transactionAndBudgetMappersPreserveFields() {
        val categoryEntity = CategoryEntity(
            id = 3L,
            name = "Vivienda",
            type = TransactionType.EXPENSE,
            iconKey = "home",
            colorHex = 0xFF0F766E,
            isDefault = true
        )
        val txEntity = TransactionEntity(
            id = 12L,
            description = "Arriendo",
            amount = 1_200_000.0,
            type = TransactionType.EXPENSE,
            categoryId = 3L,
            dateMillis = 1_700_000_000_000L,
            note = "Mensual",
            createdAtMillis = 1_700_000_000_123L
        )
        val txDomain = TransactionWithCategory(txEntity, categoryEntity).toDomain()
        assertEquals(12L, txDomain.id)
        assertEquals("Arriendo", txDomain.description)
        assertEquals(1_200_000.0, txDomain.amount, 0.0)
        assertEquals("Vivienda", txDomain.category.name)
        assertEquals(txEntity, txDomain.toEntity())

        val generalBudget = BudgetWithCategory(
            budget = BudgetEntity(id = 1L, categoryId = null, limitAmount = 3_000_000.0, month = 12, year = 2026),
            category = null
        ).toDomain()
        assertTrue(generalBudget.isGeneral)
        assertNull(generalBudget.category)
        assertEquals(2_500_000.0, generalBudget.toUiModel(spentAmount = 500_000.0).remainingAmount, 0.0)
    }
}
