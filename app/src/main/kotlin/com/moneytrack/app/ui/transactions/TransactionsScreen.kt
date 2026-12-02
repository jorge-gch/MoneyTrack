package com.moneytrack.app.ui.transactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.domain.model.CurrencyCode
import com.moneytrack.app.ui.components.TransactionItemCard
import com.moneytrack.app.ui.model.Formatters
import com.moneytrack.app.ui.theme.MoneyTrackTheme
import java.time.LocalDate

@Composable
fun TransactionsScreen(
    currency: CurrencyCode,
    onAddTransactionClick: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TransactionsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TransactionsContent(
        uiState = uiState,
        currency = currency,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onTypeFilterSelect = viewModel::selectTypeFilter,
        onCategorySelect = viewModel::selectCategoryFilter,
        onDateSelect = viewModel::selectDateFilter,
        onMonthYearSelect = viewModel::selectMonthYear,
        onClearFilters = viewModel::clearFilters,
        onAddTransactionClick = onAddTransactionClick,
        onTransactionClick = onTransactionClick,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TransactionsContent(
    uiState: TransactionsUiState,
    currency: CurrencyCode,
    onSearchQueryChange: (String) -> Unit,
    onTypeFilterSelect: (TransactionTypeFilter) -> Unit,
    onCategorySelect: (Long?) -> Unit,
    onDateSelect: (Long?) -> Unit,
    onMonthYearSelect: (Int?, Int?) -> Unit,
    onClearFilters: () -> Unit,
    onAddTransactionClick: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = MoneyTrackTheme.financeColors
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showMonthMenu by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val selectedCategory = uiState.categories.firstOrNull { it.id == uiState.selectedCategoryId }
    val now = remember { LocalDate.now() }
    val recentMonths = remember(now) {
        (0L..5L).map { offset ->
            val d = now.minusMonths(offset)
            d.monthValue to d.year
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = uiState.selectedDateMillis ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDateSelect(datePickerState.selectedDateMillis)
                        showDatePicker = false
                    }
                ) {
                    Text("Aplicar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddTransactionClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Agregar transacción"
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Transacciones",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (uiState.hasActiveFilters) {
                        TextButton(onClick = onClearFilters) {
                            Text("Limpiar filtros")
                        }
                    }
                }

                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Buscar por descripción, categoría o nota") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Limpiar búsqueda"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )

                // Filtros por tipo, categoría, fecha y mes/año
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TransactionTypeFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = uiState.typeFilter == filter,
                            onClick = { onTypeFilterSelect(filter) },
                            label = { Text(filter.label) }
                        )
                    }

                    Box {
                        FilterChip(
                            selected = selectedCategory != null,
                            onClick = { showCategoryMenu = true },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Category,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(selectedCategory?.name ?: "Categoría") }
                        )
                        DropdownMenu(
                            expanded = showCategoryMenu,
                            onDismissRequest = { showCategoryMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Todas las categorías") },
                                onClick = {
                                    onCategorySelect(null)
                                    showCategoryMenu = false
                                }
                            )
                            uiState.categories.forEach { category ->
                                DropdownMenuItem(
                                    text = { Text(category.name) },
                                    onClick = {
                                        onCategorySelect(category.id)
                                        showCategoryMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Box {
                        val monthLabel = if (uiState.selectedMonth != null && uiState.selectedYear != null) {
                            Formatters.formatMonthYear(uiState.selectedMonth, uiState.selectedYear)
                        } else {
                            "Mes y año"
                        }
                        FilterChip(
                            selected = uiState.selectedMonth != null,
                            onClick = { showMonthMenu = true },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(monthLabel) }
                        )
                        DropdownMenu(
                            expanded = showMonthMenu,
                            onDismissRequest = { showMonthMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Todos los meses") },
                                onClick = {
                                    onMonthYearSelect(null, null)
                                    showMonthMenu = false
                                }
                            )
                            recentMonths.forEach { (month, year) ->
                                DropdownMenuItem(
                                    text = { Text(Formatters.formatMonthYear(month, year)) },
                                    onClick = {
                                        onMonthYearSelect(month, year)
                                        showMonthMenu = false
                                    }
                                )
                            }
                        }
                    }

                    FilterChip(
                        selected = uiState.selectedDateMillis != null,
                        onClick = { showDatePicker = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.DateRange,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                uiState.selectedDateMillis?.let(Formatters::formatShortDate) ?: "Fecha"
                            )
                        }
                    )
                }

                // Resumen compacto de resultados filtrados
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${uiState.filteredTransactions.size} mov.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Ing: ${Formatters.formatCompactCurrency(uiState.filteredIncome, currency)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = financeColors.income
                        )
                        Text(
                            text = "Gas: ${Formatters.formatCompactCurrency(uiState.filteredExpense, currency)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = financeColors.expense
                        )
                    }
                }
            }

            if (uiState.filteredTransactions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Sin transacciones para mostrar",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Prueba ajustando los filtros de búsqueda o registra un nuevo movimiento.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(uiState.filteredTransactions, key = { it.id }) { transaction ->
                        TransactionItemCard(
                            transaction = transaction,
                            currency = currency,
                            onClick = { onTransactionClick(transaction.id) }
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TransactionsScreenPreview() {
    MoneyTrackTheme {
        TransactionsContent(
            uiState = TransactionsUiState(
                filteredIncome = 5_330_000.0,
                filteredExpense = 2_718_000.0
            ),
            currency = CurrencyCode.COP,
            onSearchQueryChange = {},
            onTypeFilterSelect = {},
            onCategorySelect = {},
            onDateSelect = {},
            onMonthYearSelect = { _, _ -> },
            onClearFilters = {},
            onAddTransactionClick = {},
            onTransactionClick = {}
        )
    }
}
