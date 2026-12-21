package com.moneytrack.app.ui.transactions

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.R
import com.moneytrack.app.domain.model.CurrencyCode
import com.moneytrack.app.ui.MoneyTrackViewModelFactory
import com.moneytrack.app.ui.components.EmptyStateCard
import com.moneytrack.app.ui.components.MoneyTrackCard
import com.moneytrack.app.ui.components.MoneyTrackDatePickerDialog
import com.moneytrack.app.ui.components.TransactionItemCard
import com.moneytrack.app.ui.model.Formatters
import com.moneytrack.app.ui.model.SampleFinanceData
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
        onUndoDelete = viewModel::undoDeleteTransaction,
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
    modifier: Modifier = Modifier,
    onUndoDelete: () -> Unit = {}
) {
    val financeColors = MoneyTrackTheme.financeColors
    val snackbarHostState = remember { SnackbarHostState() }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showMonthMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteTransactionId by rememberSaveable { mutableStateOf<Long?>(null) }

    val selectedCategory = remember(uiState.filterableCategories, uiState.selectedCategoryId) {
        uiState.filterableCategories.firstOrNull { it.id == uiState.selectedCategoryId }
    }
    val pendingDeleteTransaction = remember(uiState.filteredTransactions, pendingDeleteTransactionId) {
        pendingDeleteTransactionId?.let { id ->
            uiState.filteredTransactions.firstOrNull { it.id == id }
        }
    }

    val undoLabel = stringResource(R.string.action_undo)
    LaunchedEffect(uiState.statusMessage, uiState.canUndoDelete) {
        val message = uiState.statusMessage ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = if (uiState.canUndoDelete) undoLabel else null,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed && uiState.canUndoDelete) {
            onUndoDelete()
        }
        onConsumeStatusMessage()
    }

    if (showDatePicker) {
        MoneyTrackDatePickerDialog(
            initialLocalMillis = uiState.selectedDateMillis,
            confirmLabel = stringResource(R.string.action_apply),
            dismissLabel = stringResource(R.string.action_cancel),
            clearLabel = if (uiState.selectedDateMillis != null) stringResource(R.string.action_remove) else null,
            onClear = { onDateSelect(null) },
            onDismiss = { showDatePicker = false },
            onDateSelected = onDateSelect
        )
    }

    pendingDeleteTransaction?.let { txToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTransactionId = null },
            title = { Text(stringResource(R.string.transactions_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.transactions_delete_message,
                        txToDelete.description,
                        Formatters.formatCurrency(txToDelete.amount, currency)
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTransaction(txToDelete.id)
                        pendingDeleteTransactionId = null
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = financeColors.expense)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTransactionId = null }) {
                    Text(stringResource(R.string.action_cancel))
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
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.transactions_add)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            Column(
                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.transactions_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (uiState.hasActiveFilters) {
                        TextButton(onClick = onClearFilters) {
                            Text(stringResource(R.string.action_clear_filters))
                        }
                    }
                }

                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    placeholder = { Text(stringResource(R.string.transactions_search_placeholder)) },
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
                                    contentDescription = stringResource(R.string.transactions_clear_search)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )

                // Filtros en LazyRow edge-to-edge sin recorte lateral
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(
                        items = TransactionTypeFilter.entries,
                        key = { "type_${it.name}" },
                        contentType = { "filter_chip" }
                    ) { filter ->
                        val filterLabel = when (filter) {
                            TransactionTypeFilter.ALL -> stringResource(R.string.type_all)
                            TransactionTypeFilter.INCOME -> stringResource(R.string.type_incomes)
                            TransactionTypeFilter.EXPENSE -> stringResource(R.string.type_expenses)
                        }
                        FilterChip(
                            selected = uiState.typeFilter == filter,
                            onClick = { onTypeFilterSelect(filter) },
                            label = { Text(filterLabel) }
                        )
                    }

                    item(key = "sort_chip", contentType = "filter_chip") {
                        Box {
                            val activeSortLabel = when (uiState.sortOption) {
                                TransactionSortOption.DATE_DESC -> stringResource(R.string.sort_date_desc)
                                TransactionSortOption.DATE_ASC -> stringResource(R.string.sort_date_asc)
                                TransactionSortOption.AMOUNT_DESC -> stringResource(R.string.sort_amount_desc)
                                TransactionSortOption.AMOUNT_ASC -> stringResource(R.string.sort_amount_asc)
                            }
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
                                label = { Text(activeSortLabel) }
                            )
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                TransactionSortOption.entries.forEach { option ->
                                    val optionLabel = when (option) {
                                        TransactionSortOption.DATE_DESC -> stringResource(R.string.sort_date_desc)
                                        TransactionSortOption.DATE_ASC -> stringResource(R.string.sort_date_asc)
                                        TransactionSortOption.AMOUNT_DESC -> stringResource(R.string.sort_amount_desc)
                                        TransactionSortOption.AMOUNT_ASC -> stringResource(R.string.sort_amount_asc)
                                    }
                                    DropdownMenuItem(
                                        text = { Text(optionLabel) },
                                        onClick = {
                                            onSortSelect(option)
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    item(key = "category_chip", contentType = "filter_chip") {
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
                                label = { Text(selectedCategory?.name ?: stringResource(R.string.transactions_filter_category)) }
                            )
                            DropdownMenu(
                                expanded = showCategoryMenu,
                                onDismissRequest = { showCategoryMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.transactions_filter_all_categories)) },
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
                    }

                    item(key = "month_chip", contentType = "filter_chip") {
                        Box {
                            val monthLabel = if (uiState.selectedMonth != null && uiState.selectedYear != null) {
                                Formatters.formatMonthYear(uiState.selectedMonth, uiState.selectedYear)
                            } else {
                                stringResource(R.string.transactions_filter_month_year)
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
                                    text = { Text(stringResource(R.string.transactions_filter_all_months)) },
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
                    }

                    item(key = "date_chip", contentType = "filter_chip") {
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
                                    uiState.selectedDateMillis?.let(Formatters::formatShortDate)
                                        ?: stringResource(R.string.transactions_filter_date)
                                )
                            }
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "summary", contentType = "summary") {
                    FilteredTransactionsSummaryCard(
                        count = uiState.filteredTransactions.size,
                        balance = uiState.filteredBalance,
                        income = uiState.filteredIncome,
                        expense = uiState.filteredExpense,
                        currency = currency
                    )
                }

                if (!uiState.isLoading && uiState.filteredTransactions.isEmpty()) {
                    item(key = "empty_state", contentType = "empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            EmptyStateCard(
                                icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                                title = stringResource(R.string.transactions_empty_title),
                                subtitle = if (uiState.hasActiveFilters) {
                                    stringResource(R.string.transactions_empty_filtered_subtitle)
                                } else {
                                    stringResource(R.string.transactions_empty_subtitle)
                                },
                                actionLabel = if (uiState.hasActiveFilters) {
                                    stringResource(R.string.action_clear_filters)
                                } else {
                                    stringResource(R.string.transactions_add)
                                },
                                onActionClick = if (uiState.hasActiveFilters) onClearFilters else onAddTransactionClick
                            )
                        }
                    }
                } else {
                    items(
                        items = uiState.filteredTransactions,
                        key = { "tx_${it.id}" },
                        contentType = { "transaction" }
                    ) { transaction ->
                        val dismissState = rememberSwipeToDismissBoxState()
                        LaunchedEffect(dismissState.currentValue) {
                            if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
                                onDeleteTransaction(transaction.id)
                                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                            }
                        }
                        SwipeToDismissBox(
                            state = dismissState,
                            enableDismissFromStartToEnd = false,
                            backgroundContent = {
                                val isSwipingToDelete = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
                                val bgColor by animateColorAsState(
                                    targetValue = if (isSwipingToDelete) {
                                        financeColors.expense
                                    } else {
                                        financeColors.expenseContainer
                                    },
                                    label = "swipeDeleteBg"
                                )
                                val iconTint = if (isSwipingToDelete) {
                                    financeColors.onExpense
                                } else {
                                    financeColors.onExpenseContainer
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(MaterialTheme.shapes.medium)
                                        .drawBehind { drawRect(bgColor) }
                                        .padding(horizontal = 20.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = null,
                                        tint = iconTint
                                    )
                                }
                            }
                        ) {
                            TransactionItemCard(
                                transaction = transaction,
                                currency = currency,
                                onClick = { onTransactionClick(transaction.id) },
                                onDeleteClick = { pendingDeleteTransactionId = transaction.id }
                            )
                        }
                    }

                    item(key = "bottom_spacer", contentType = "spacer") {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun FilteredTransactionsSummaryCard(
    count: Int,
    balance: Double,
    income: Double,
    expense: Double,
    currency: CurrencyCode
) {
    val financeColors = MoneyTrackTheme.financeColors

    MoneyTrackCard(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.medium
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
                    text = stringResource(R.string.transactions_count_short, count),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val balanceColor = if (balance >= 0) financeColors.income else financeColors.expense
                Text(
                    text = stringResource(
                        R.string.transactions_balance_label,
                        Formatters.formatCurrency(
                            amount = balance,
                            currency = currency,
                            showPositiveSign = true
                        )
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = balanceColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        R.string.transactions_income_label,
                        Formatters.formatCurrency(income, currency)
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = financeColors.income,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(
                        R.string.transactions_expense_label,
                        Formatters.formatCurrency(expense, currency)
                    ),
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

@PreviewLightDark
@Composable
private fun TransactionsScreenPreview() {
    MoneyTrackTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            TransactionsContent(
                uiState = TransactionsUiState(
                    filteredTransactions = SampleFinanceData.sampleTransactions.take(5),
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
}
