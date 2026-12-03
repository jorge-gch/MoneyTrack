package com.moneytrack.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.moneytrack.app.data.preferences.PreferencesRepository
import com.moneytrack.app.data.preferences.UserPreferences
import com.moneytrack.app.domain.model.CurrencyCode
import com.moneytrack.app.domain.model.ThemeMode
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.ui.components.ExpenseDonutChart
import com.moneytrack.app.ui.components.ExpenseEvolutionLineChart
import com.moneytrack.app.ui.components.IncomeVsExpenseBarChart
import com.moneytrack.app.ui.model.CategoryExpenseSlice
import com.moneytrack.app.ui.model.CategoryUiModel
import com.moneytrack.app.ui.model.MonthlyComparisonPoint
import com.moneytrack.app.ui.navigation.MoneyTrackNavHost
import com.moneytrack.app.ui.settings.SettingsViewModel
import com.moneytrack.app.ui.theme.MoneyTrackTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MoneyTrackUiAndNavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun chartsRenderEmptyAndPopulatedStatesCleanly() {
        val food = CategoryUiModel(
            id = 1L,
            name = "Alimentación",
            type = TransactionType.EXPENSE,
            iconKey = "restaurant",
            colorHex = 0xFFEA580C,
            isDefault = true
        )
        val transport = CategoryUiModel(
            id = 2L,
            name = "Transporte",
            type = TransactionType.EXPENSE,
            iconKey = "directions_car",
            colorHex = 0xFF0284C7,
            isDefault = true
        )
        val slices = listOf(
            CategoryExpenseSlice(food, amount = 300_000.0, percentage = 75f),
            CategoryExpenseSlice(transport, amount = 100_000.0, percentage = 25f)
        )
        val points = listOf(
            MonthlyComparisonPoint(label = "Oct", income = 2_000_000.0, expense = 800_000.0),
            MonthlyComparisonPoint(label = "Nov", income = 2_400_000.0, expense = 950_000.0),
            MonthlyComparisonPoint(label = "Dic", income = 2_500_000.0, expense = 400_000.0)
        )

        composeRule.setContent {
            MoneyTrackTheme {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    ExpenseDonutChart(slices = emptyList(), currency = CurrencyCode.COP)
                    ExpenseDonutChart(slices = slices, currency = CurrencyCode.COP)
                    IncomeVsExpenseBarChart(points = emptyList(), currency = CurrencyCode.COP)
                    IncomeVsExpenseBarChart(points = points, currency = CurrencyCode.COP)
                    ExpenseEvolutionLineChart(points = emptyList(), currency = CurrencyCode.COP)
                    ExpenseEvolutionLineChart(points = points, currency = CurrencyCode.COP)
                }
            }
        }

        composeRule.onNodeWithText("Sin gastos registrados en este período.")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Alimentación")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Transporte")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Registra ingresos o gastos para ver la comparativa mensual.")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Ingresos")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Gastos")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Aún no hay gastos registrados para mostrar la evolución.")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun compactPhoneLayoutShowsBottomBarAndNavigatesAllRoutes() {
        val settingsVm = SettingsViewModel(
            preferencesRepository = FakeUiPreferencesRepository(),
            clearAllUserDataAction = {}
        )

        composeRule.setContent {
            MoneyTrackTheme {
                Box(
                    modifier = Modifier
                        .width(360.dp)
                        .fillMaxHeight()
                ) {
                    MoneyTrackNavHost(
                        currency = CurrencyCode.COP,
                        settingsViewModel = settingsVm
                    )
                }
            }
        }

        composeRule.onNodeWithTag("bottom_nav_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_rail").assertDoesNotExist()
        composeRule.onNodeWithText("Saldo total disponible").assertIsDisplayed()

        // Movimientos -> Nueva transacción -> Volver
        clickNavDestination("bottom_nav_bar", "Movimientos")
        composeRule.onNodeWithText("Transacciones").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Agregar transacción").performClick()
        composeRule.onNodeWithText("Nueva transacción").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.onNodeWithText("Transacciones").assertIsDisplayed()

        // Presupuestos
        clickNavDestination("bottom_nav_bar", "Presupuestos")
        composeRule.onNodeWithText("Límite mensual general").assertIsDisplayed()

        // Estadísticas
        clickNavDestination("bottom_nav_bar", "Estadísticas")
        composeRule.onNodeWithText("Ingresos vs Gastos").assertIsDisplayed()

        // Ajustes -> Categorías -> Volver -> Inicio
        clickNavDestination("bottom_nav_bar", "Ajustes")
        composeRule.onNodeWithText("Configuración").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Gestionar categorías"))
        composeRule.onNodeWithText("Gestionar categorías").performClick()
        composeRule.onNodeWithText("Categorías").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.onNodeWithText("Configuración").assertIsDisplayed()

        clickNavDestination("bottom_nav_bar", "Inicio")
        composeRule.onNodeWithText("Saldo total disponible").assertIsDisplayed()
    }

    @Test
    fun expandedTabletLayoutShowsNavigationRailAndNavigatesCleanly() {
        val settingsVm = SettingsViewModel(
            preferencesRepository = FakeUiPreferencesRepository(),
            clearAllUserDataAction = {}
        )

        composeRule.setContent {
            MoneyTrackTheme {
                Box(
                    modifier = Modifier
                        .width(840.dp)
                        .fillMaxHeight()
                ) {
                    MoneyTrackNavHost(
                        currency = CurrencyCode.COP,
                        settingsViewModel = settingsVm
                    )
                }
            }
        }

        composeRule.onNodeWithTag("nav_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_nav_bar").assertDoesNotExist()
        composeRule.onNodeWithText("Saldo total disponible").assertIsDisplayed()

        clickNavDestination("nav_rail", "Movimientos")
        composeRule.onNodeWithText("Transacciones").assertIsDisplayed()

        clickNavDestination("nav_rail", "Presupuestos")
        composeRule.onNodeWithText("Límite mensual general").assertIsDisplayed()

        clickNavDestination("nav_rail", "Estadísticas")
        composeRule.onNodeWithText("Ingresos vs Gastos").assertIsDisplayed()

        clickNavDestination("nav_rail", "Ajustes")
        composeRule.onNodeWithText("Configuración").assertIsDisplayed()
    }

    private fun clickNavDestination(containerTag: String, label: String) {
        composeRule.onNode(
            hasText(label) and hasAnyAncestor(hasTestTag(containerTag)),
            useUnmergedTree = true
        ).performClick()
    }
}

private class FakeUiPreferencesRepository : PreferencesRepository {
    private val state = MutableStateFlow(UserPreferences())
    override val userPreferences: Flow<UserPreferences> = state

    override suspend fun setCurrency(currency: CurrencyCode) {
        state.update { it.copy(currency = currency) }
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        state.update { it.copy(themeMode = themeMode) }
    }

    override suspend fun resetToDefaults() {
        state.value = UserPreferences()
    }
}
