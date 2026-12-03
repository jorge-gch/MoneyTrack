package com.moneytrack.app.ui.budgets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.domain.model.CurrencyCode
import com.moneytrack.app.ui.MoneyTrackViewModelFactory
import com.moneytrack.app.ui.components.BudgetProgressCard
import com.moneytrack.app.ui.components.CategoryIconBadge
import com.moneytrack.app.ui.components.SectionHeader
import com.moneytrack.app.ui.model.BudgetUiModel
import com.moneytrack.app.ui.model.Formatters
import com.moneytrack.app.ui.model.SampleFinanceData
import com.moneytrack.app.ui.theme.MoneyTrackTheme

@Composable
fun BudgetsScreen(
    currency: CurrencyCode,
    modifier: Modifier = Modifier,
    viewModel: BudgetsViewModel = viewModel(factory = MoneyTrackViewModelFactory.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeStatusMessage()
    }

    BudgetsContent(
        uiState = uiState,
        currency = currency,
        snackbarHostState = snackbarHostState,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onGoToCurrentMonth = viewModel::goToCurrentMonth,
        onOpenCreate = viewModel::openCreateDialog,
        onOpenCreateGeneral = viewModel::openCreateGeneralDialog,
        onOpenEdit = viewModel::openEditDialog,
        onRequestDelete = viewModel::requestDeleteBudget,
        onConfirmDelete = viewModel::confirmDeleteBudget,
        onDismissDeleteDialog = viewModel::dismissDeleteDialog,
        onDismissDialog = viewModel::dismissDialog,
        onDraftCategorySelect = viewModel::updateDraftCategory,
        onDraftLimitChange = viewModel::updateDraftLimit,
        onSaveBudget = viewModel::saveBudget,
        modifier = modifier
    )
}

@Composable
internal fun BudgetsContent(
    uiState: BudgetsUiState,
    currency: CurrencyCode,
    snackbarHostState: SnackbarHostState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onGoToCurrentMonth: () -> Unit,
    onOpenCreate: () -> Unit,
    onOpenCreateGeneral: () -> Unit,
    onOpenEdit: (BudgetUiModel) -> Unit,
    onRequestDelete: (BudgetUiModel) -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissDeleteDialog: () -> Unit,
    onDismissDialog: () -> Unit,
    onDraftCategorySelect: (Long?) -> Unit,
    onDraftLimitChange: (String) -> Unit,
    onSaveBudget: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = MoneyTrackTheme.financeColors

    if (uiState.isDialogOpen) {
        BudgetEditorDialog(
            uiState = uiState,
            currency = currency,
            onDismiss = onDismissDialog,
            onCategorySelect = onDraftCategorySelect,
            onLimitChange = onDraftLimitChange,
            onConfirm = onSaveBudget,
            onDeleteClick = {
                uiState.editingBudget?.let(onRequestDelete)
            }
        )
    }

    uiState.pendingDeleteBudget?.let { budgetToDelete ->
        AlertDialog(
            onDismissRequest = onDismissDeleteDialog,
            title = { Text("Eliminar presupuesto", fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    "¿Deseas eliminar \"${budgetToDelete.title}\" de ${uiState.periodLabel}? " +
                        "Tus transacciones registradas no se verán afectadas."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmDelete,
                    enabled = !uiState.isProcessing
                ) {
                    Text("Eliminar", color = financeColors.expense)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteDialog, enabled = !uiState.isProcessing) {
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
                onClick = onOpenCreate,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Nuevo presupuesto"
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Presupuestos",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (!uiState.isCurrentMonth) {
                        TextButton(onClick = onGoToCurrentMonth) {
                            Text("Mes actual")
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onPreviousMonth) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                    contentDescription = "Mes anterior"
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = uiState.periodLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Gasto del mes: ${Formatters.formatCurrency(uiState.totalMonthlyExpense, currency)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = onNextMonth) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = "Mes siguiente"
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.hasAnyAlert) {
                item {
                    BudgetAlertsSummaryCard(uiState = uiState)
                }
            }

            item {
                SectionHeader(title = "Límite mensual general")
            }

            if (uiState.generalBudget != null) {
                val general = uiState.generalBudget!!
                item {
                    BudgetProgressCard(
                        budget = general,
                        currency = currency,
                        onClick = { onOpenEdit(general) },
                        onDeleteClick = { onRequestDelete(general) }
                    )
                }
            } else {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Sin límite general mensual",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Define un tope total de gastos para ${uiState.periodLabel}.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(onClick = onOpenCreateGeneral) {
                                Text("Configurar")
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "Por categoría")
            }

            if (uiState.categoryBudgets.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Sin presupuestos por categoría",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Toca el botón + para controlar el gasto individual de cada categoría.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(uiState.categoryBudgets, key = { it.id }) { budget ->
                    BudgetProgressCard(
                        budget = budget,
                        currency = currency,
                        onClick = { onOpenEdit(budget) },
                        onDeleteClick = { onRequestDelete(budget) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun BudgetAlertsSummaryCard(
    uiState: BudgetsUiState
) {
    val financeColors = MoneyTrackTheme.financeColors
    val highlightColor = when {
        uiState.exceededCount > 0 -> financeColors.expense
        uiState.alert90Count > 0 -> financeColors.alert
        else -> financeColors.warning
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = highlightColor.copy(alpha = 0.1f)),
        border = BorderStroke(1.dp, highlightColor.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = "Alertas de presupuesto",
                    tint = highlightColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Alertas de consumo activas",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = highlightColor
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (uiState.exceededCount > 0) {
                    AlertCountBadge(
                        text = "${uiState.exceededCount} excedido(s) (100%+)",
                        color = financeColors.expense
                    )
                }
                if (uiState.alert90Count > 0) {
                    AlertCountBadge(
                        text = "${uiState.alert90Count} en 90%+",
                        color = financeColors.alert
                    )
                }
                if (uiState.warning80Count > 0) {
                    AlertCountBadge(
                        text = "${uiState.warning80Count} en 80%+",
                        color = financeColors.warning
                    )
                }
            }
        }
    }
}

@Composable
private fun AlertCountBadge(
    text: String,
    color: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.16f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun BudgetEditorDialog(
    uiState: BudgetsUiState,
    currency: CurrencyCode,
    onDismiss: () -> Unit,
    onCategorySelect: (Long?) -> Unit,
    onLimitChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val financeColors = MoneyTrackTheme.financeColors
    val editing = uiState.editingBudget

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (editing == null) "Nuevo presupuesto" else "Editar presupuesto",
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Tipo de presupuesto (${uiState.periodLabel})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                if (editing != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            editing.category?.let { category ->
                                CategoryIconBadge(
                                    category = category,
                                    size = 34.dp,
                                    iconSize = 18.dp
                                )
                            }
                            Text(
                                text = editing.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = uiState.draftCategoryId == null,
                            onClick = { onCategorySelect(null) },
                            label = { Text("General mensual") }
                        )
                        uiState.expenseCategories.forEach { category ->
                            FilterChip(
                                selected = uiState.draftCategoryId == category.id,
                                onClick = { onCategorySelect(category.id) },
                                label = { Text(category.name) }
                            )
                        }
                    }

                    if (uiState.willUpdateExistingSlot) {
                        Text(
                            text = "Ya existe un presupuesto para esta selección en ${uiState.periodLabel}; al guardar se actualizará su límite.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                OutlinedTextField(
                    value = uiState.draftLimitText,
                    onValueChange = onLimitChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Límite mensual (${currency.code})") },
                    prefix = { Text("${currency.symbol} ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = uiState.limitError != null,
                    supportingText = uiState.limitError?.let { error -> { Text(error) } },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !uiState.isProcessing
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            Row {
                if (editing != null) {
                    TextButton(
                        onClick = onDeleteClick,
                        enabled = !uiState.isProcessing
                    ) {
                        Text("Eliminar", color = financeColors.expense)
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    enabled = !uiState.isProcessing
                ) {
                    Text("Cancelar")
                }
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun BudgetsScreenPreview() {
    MoneyTrackTheme {
        BudgetsContent(
            uiState = BudgetsUiState(
                budgets = SampleFinanceData.sampleBudgets,
                expenseCategories = SampleFinanceData.expenseCategories,
                totalMonthlyExpense = 2_718_000.0
            ),
            currency = CurrencyCode.COP,
            snackbarHostState = remember { SnackbarHostState() },
            onPreviousMonth = {},
            onNextMonth = {},
            onGoToCurrentMonth = {},
            onOpenCreate = {},
            onOpenCreateGeneral = {},
            onOpenEdit = {},
            onRequestDelete = {},
            onConfirmDelete = {},
            onDismissDeleteDialog = {},
            onDismissDialog = {},
            onDraftCategorySelect = {},
            onDraftLimitChange = {},
            onSaveBudget = {}
        )
    }
}
