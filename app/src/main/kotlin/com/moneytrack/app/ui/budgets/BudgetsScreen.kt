package com.moneytrack.app.ui.budgets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.domain.model.CurrencyCode
import com.moneytrack.app.ui.components.BudgetProgressCard
import com.moneytrack.app.ui.components.SectionHeader
import com.moneytrack.app.ui.model.BudgetUiModel
import com.moneytrack.app.ui.theme.MoneyTrackTheme

@Composable
fun BudgetsScreen(
    currency: CurrencyCode,
    modifier: Modifier = Modifier,
    viewModel: BudgetsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    BudgetsContent(
        uiState = uiState,
        currency = currency,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onOpenCreate = viewModel::openCreateDialog,
        onOpenEdit = viewModel::openEditDialog,
        onDismissDialog = viewModel::dismissDialog,
        onDraftCategorySelect = viewModel::updateDraftCategory,
        onDraftLimitChange = viewModel::updateDraftLimit,
        onSaveBudget = viewModel::saveBudgetPreview,
        modifier = modifier
    )
}

@Composable
internal fun BudgetsContent(
    uiState: BudgetsUiState,
    currency: CurrencyCode,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenCreate: () -> Unit,
    onOpenEdit: (BudgetUiModel) -> Unit,
    onDismissDialog: () -> Unit,
    onDraftCategorySelect: (Long?) -> Unit,
    onDraftLimitChange: (String) -> Unit,
    onSaveBudget: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.isDialogOpen) {
        BudgetEditorDialog(
            uiState = uiState,
            currency = currency,
            onDismiss = onDismissDialog,
            onCategorySelect = onDraftCategorySelect,
            onLimitChange = onDraftLimitChange,
            onConfirm = onSaveBudget
        )
    }

    Scaffold(
        modifier = modifier,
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
                Text(
                    text = "Presupuestos",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onPreviousMonth) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = "Mes anterior"
                            )
                        }
                        Text(
                            text = uiState.periodLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        IconButton(onClick = onNextMonth) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = "Mes siguiente"
                            )
                        }
                    }
                }
            }

            uiState.generalBudget?.let { general ->
                item {
                    SectionHeader(title = "Límite mensual general")
                }
                item {
                    BudgetProgressCard(
                        budget = general,
                        currency = currency,
                        onClick = { onOpenEdit(general) }
                    )
                }
            }

            item {
                SectionHeader(title = "Por categoría")
            }

            items(uiState.categoryBudgets, key = { it.id }) { budget ->
                BudgetProgressCard(
                    budget = budget,
                    currency = currency,
                    onClick = { onOpenEdit(budget) }
                )
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BudgetEditorDialog(
    uiState: BudgetsUiState,
    currency: CurrencyCode,
    onDismiss: () -> Unit,
    onCategorySelect: (Long?) -> Unit,
    onLimitChange: (String) -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (uiState.editingBudget == null) "Nuevo presupuesto" else "Editar presupuesto",
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Tipo de presupuesto",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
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

                OutlinedTextField(
                    value = uiState.draftLimitText,
                    onValueChange = onLimitChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Límite mensual (${currency.code})") },
                    prefix = { Text("${currency.symbol} ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = uiState.limitError != null,
                    supportingText = uiState.limitError?.let { error -> { Text(error) } },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun BudgetsScreenPreview() {
    MoneyTrackTheme {
        BudgetsContent(
            uiState = BudgetsUiState(),
            currency = CurrencyCode.COP,
            onPreviousMonth = {},
            onNextMonth = {},
            onOpenCreate = {},
            onOpenEdit = {},
            onDismissDialog = {},
            onDraftCategorySelect = {},
            onDraftLimitChange = {},
            onSaveBudget = {}
        )
    }
}
