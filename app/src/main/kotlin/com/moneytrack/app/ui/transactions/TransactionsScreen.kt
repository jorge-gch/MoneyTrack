package com.moneytrack.app.ui.transactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.domain.model.CurrencyCode
import com.moneytrack.app.ui.MoneyTrackViewModelFactory
import com.moneytrack.app.ui.components.TransactionItemCard
import com.moneytrack.app.ui.model.Formatters
import com.moneytrack.app.ui.model.TransactionUiModel
import com.moneytrack.app.ui.theme.MoneyTrackTheme

@Composable
fun TransactionsScreen(
    currency: CurrencyCode,
    onAddTransactionClick: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TransactionsViewModel = viewModel(factory = MoneyTrackViewModelFactory.Factory)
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
        onSortSelect = viewModel::selectSortOption,
        onClearFilters = viewModel::clearFilters,
        onAddTransactionClick = onAddTransactionClick,
        onTransactionClick = onTransactionClick,
        onDeleteTransaction = viewModel::deleteTransaction,
        onConsumeStatusMessage = viewModel::consumeStatusMessage,
        modifier = modifier
    )
}

@Composable
internal fun TransactionsContent(
    uiState: TransactionsUiState,
    currency: CurrencyCode,
    onSearchQueryChange: (String) -> Unit,
    onTypeFilterSelect: (TransactionTypeFilter) -> Unit,
    onCategorySelect: (Long?) -> Unit,
    onDateSelect: (Long?) -> Unit,
    onMonthYearSelect: (Int?, Int?) -> Unit,
    onSortSelect: (TransactionSortOption) -> Unit,
    onClearFilters: () -> Unit,
    onAddTransactionClick: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onConsumeStatusMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = MoneyTrackTheme.financeColors
    val snackbarHostState = remember { SnackbarHostState() }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showMonthMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var pendingDeleteTransaction by remember { mutableStateOf<TransactionUiModel?>(null) }

    val selectedCategory = uiState.filterableCategories.firstOrNull {
        it.id == uiState.selectedCategoryId
    }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onConsumeStatusMessage()
    }

    if (showDatePicker) {
        val initialUtcMillis = remember(uiState.selectedDateMillis) {
            Formatters.localMillisToUtcDatePickerMillis(
                uiState.selectedDateMillis ?: System.currentTimeMillis()
            )
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialUtcMillis
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val localMillis = datePickerState.selectedDateMillis
                            ?.let(Formatters::utcDatePickerMillisToLocalMillis)
                        onDateSelect(localMillis)
                        showDatePicker = false
                    }
                ) {
                    Text("Aplicar")
                }
            },
            dismissButton = {
                Row {
                    if (uiState.selectedDateMillis != null) {
                        TextButton(
                            onClick = {
                                onDateSelect(null)
                                showDatePicker = false
                            }
                        ) {
                            Text("Quitar")
                        }
                    }
                    TextButton(onClick = { showDatePicker = false }) {
                        Text("Cancelar")
                    }
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    pendingDeleteTransaction?.let { txToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTransaction = null },
            title = { Text("Eliminar transacción") },
            text = {
                Text(
                    "¿Deseas eliminar \"${txToDelete.description}\" por " +
                        "${Formatters.formatCurrency(txToDelete.amount, currency)}? " +
                        "Tus totales se actualizarán automáticamente."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTransaction(txToDelete.id)
                        pendingDeleteTransaction = null
                    }
                ) {
                    Text("Eliminar", color = financeColors.expense)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTransaction = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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

                // Filtros por tipo, categoría, fecha, mes/año y ordenamiento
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
                            selected = uiState.sortOption != TransactionSortOption.DATE_DESC,
                            onClick = { showSortMenu = true },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.SwapVert,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(uiState.sortOption.label) }
                        )
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            TransactionSortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.label) },
                                    onClick = {
                                        onSortSelect(option)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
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
                            uiState.filterableCategories.forEach { category ->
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
                            uiState.availableMonthYears.forEach { (month, year) ->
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

                // Resumen de resultados filtrados
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${uiState.filteredTransactions.size} mov.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val balanceColor = if (uiState.filteredBalance >= 0) {
                                financeColors.income
                            } else {
                                financeColors.expense
                            }
                            Text(
                                text = "Balance: ${
                                    Formatters.formatCurrency(
                                        amount = uiState.filteredBalance,
                                        currency = currency,
                                        showPositiveSign = true
                                    )
                                }",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = balanceColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ingresos: ${Formatters.formatCurrency(uiState.filteredIncome, currency)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = financeColors.income,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Gastos: ${Formatters.formatCurrency(uiState.filteredExpense, currency)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = financeColors.expense,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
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
                            onClick = { onTransactionClick(transaction.id) },
                            onDeleteClick = { pendingDeleteTransaction = transaction }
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
                filteredExpense = 2_718_000.0,
                filteredBalance = 2_612_000.0
            ),
            currency = CurrencyCode.COP,
            onSearchQueryChange = {},
            onTypeFilterSelect = {},
            onCategorySelect = {},
            onDateSelect = {},
            onMonthYearSelect = { _, _ -> },
            onSortSelect = {},
            onClearFilters = {},
            onAddTransactionClick = {},
            onTransactionClick = {},
            onDeleteTransaction = {},
            onConsumeStatusMessage = {}
        )
    }
}
