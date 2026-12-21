package com.moneytrack.app

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.domain.util.runCatchingCancellable
import com.moneytrack.app.ui.budgets.BudgetsUiState
import com.moneytrack.app.ui.categories.CategoriesUiState
import com.moneytrack.app.ui.model.BudgetUiModel
import com.moneytrack.app.ui.model.CategoryIconMapper
import com.moneytrack.app.ui.model.CategoryUiModel
import com.moneytrack.app.ui.model.Formatters
import kotlinx.coroutines.CancellationException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.util.Locale

class QualityAndPerformanceImprovementsTest {

    private lateinit var originalLocale: Locale

    @Before
    fun setUp() {
        originalLocale = Formatters.currentDisplayLocale()
    }

    @After
    fun tearDown() {
        Formatters.setDisplayLocale(originalLocale)
    }

    @Test
    fun runCatchingCancellableRethrowsCancellationException() {
        try {
            runCatchingCancellable<Unit> {
                throw CancellationException("cancelled")
            }
            fail("Expected CancellationException to be rethrown")
        } catch (_: CancellationException) {
            // Expected
        }
    }

    @Test
    fun runCatchingCancellableCapturesSuccessAndNonCancellationFailures() {
        val success = runCatchingCancellable { 42 }
        assertTrue(success.isSuccess)
        assertEquals(42, success.getOrNull())

        val failure = runCatchingCancellable<Int> {
            throw IllegalStateException("boom")
        }
        assertTrue(failure.isFailure)
        assertTrue(failure.exceptionOrNull() is IllegalStateException)
    }

    @Test
    fun categoryIconMapperResolvesAllKnownKeysAndFallsBackForUnknown() {
        CategoryIconMapper.availableIcons.forEach { option ->
            assertEquals(option.icon, CategoryIconMapper.iconForKey(option.key))
        }
        assertEquals(Icons.Outlined.Category, CategoryIconMapper.iconForKey("non_existent_icon"))
    }

    @Test
    fun formatWeekLabelFollowsActiveDisplayLocale() {
        Formatters.setDisplayLocale(Locale.forLanguageTag("es-CO"))
        assertEquals(listOf("Sem 1", "Sem 2", "Sem 3", "Sem 4"), (1..4).map(Formatters::formatWeekLabel))

        Formatters.setDisplayLocale(Locale.forLanguageTag("en-US"))
        assertEquals(listOf("Week 1", "Week 2", "Week 3", "Week 4"), (1..4).map(Formatters::formatWeekLabel))
    }

    @Test
    fun budgetsUiStatePrecomputesSectionsAndAlertThresholds() {
        val food = CategoryUiModel(1L, "Alimentación", TransactionType.EXPENSE, "restaurant", 0xFFEA580C)
        val transport = CategoryUiModel(2L, "Transporte", TransactionType.EXPENSE, "directions_car", 0xFF0284C7)
        val health = CategoryUiModel(3L, "Salud", TransactionType.EXPENSE, "medical_services", 0xFFDC2626)

        val general = BudgetUiModel(10L, null, limitAmount = 1_000.0, spentAmount = 500.0, month = 12, year = 2026)
        val warning80 = BudgetUiModel(11L, food, limitAmount = 100.0, spentAmount = 80.0, month = 12, year = 2026)
        val alert90 = BudgetUiModel(12L, transport, limitAmount = 100.0, spentAmount = 92.0, month = 12, year = 2026)
        val exceeded100 = BudgetUiModel(13L, health, limitAmount = 100.0, spentAmount = 115.0, month = 12, year = 2026)

        val state = BudgetsUiState(
            budgets = listOf(general, warning80, alert90, exceeded100),
            draftCategoryId = food.id
        )

        assertEquals(general, state.generalBudget)
        assertEquals(listOf(warning80, alert90, exceeded100), state.categoryBudgets)
        assertEquals(1, state.warning80Count)
        assertEquals(1, state.alert90Count)
        assertEquals(1, state.exceededCount)
        assertTrue(state.hasAnyAlert)
        assertTrue(state.willUpdateExistingSlot)

        val emptyState = BudgetsUiState()
        assertNull(emptyState.generalBudget)
        assertFalse(emptyState.hasAnyAlert)
        assertFalse(emptyState.willUpdateExistingSlot)
    }

    @Test
    fun categoriesUiStatePrecomputesCountsFilteredListAndEditLock() {
        val defaultExpense = CategoryUiModel(1L, "Alimentación", TransactionType.EXPENSE, "restaurant", 0xFFEA580C, isDefault = true)
        val customExpense = CategoryUiModel(2L, "Mascotas", TransactionType.EXPENSE, "pets", 0xFF16A34A, isDefault = false)
        val income = CategoryUiModel(3L, "Salario", TransactionType.INCOME, "payments", 0xFF0F766E, isDefault = true)

        val stateDefaultEditing = CategoriesUiState(
            selectedTab = TransactionType.EXPENSE,
            categories = listOf(defaultExpense, customExpense, income),
            editingCategory = defaultExpense,
            editingAssociatedCount = 0
        )
        assertEquals(listOf(defaultExpense, customExpense), stateDefaultEditing.visibleCategories)
        assertEquals(2, stateDefaultEditing.expenseCount)
        assertEquals(1, stateDefaultEditing.incomeCount)
        assertFalse(stateDefaultEditing.canEditType)

        val stateCustomUnused = stateDefaultEditing.copy(
            selectedTab = TransactionType.INCOME,
            editingCategory = customExpense,
            editingAssociatedCount = 0
        )
        assertEquals(listOf(income), stateCustomUnused.visibleCategories)
        assertTrue(stateCustomUnused.canEditType)

        val stateCustomInUse = stateCustomUnused.copy(editingAssociatedCount = 2)
        assertFalse(stateCustomInUse.canEditType)
    }
}
