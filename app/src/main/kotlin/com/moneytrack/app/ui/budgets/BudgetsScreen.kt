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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.R
import com.moneytrack.app.domain.model.CurrencyCode
import com.moneytrack.app.ui.MoneyTrackViewModelFactory
import com.moneytrack.app.ui.components.BudgetProgressCard
import com.moneytrack.app.ui.components.CategoryIconBadge
import com.moneytrack.app.ui.components.EmptyStateCard
import com.moneytrack.app.ui.components.MoneyTrackCard
import com.moneytrack.app.ui.components.SectionHeader
import com.moneytrack.app.ui.components.localizedTitle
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
            title = { Text(stringResource(R.string.budgets_delete_title), fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    stringResource(
                        R.string.budgets_delete_message,
                        budgetToDelete.localizedTitle(),
                        uiState.periodLabel
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmDelete,
                    enabled = !uiState.isProcessing
                ) {
                    Text(stringResource(R.string.action_delete), color = financeColors.expense)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteDialog, enabled = !uiState.isProcessing) {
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
                onClick = onOpenCreate,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.budgets_new)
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
            item(key = "header", contentType = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.budgets_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (!uiState.isCurrentMonth) {
                        TextButton(onClick = onGoToCurrentMonth) {
                            Text(stringResource(R.string.budgets_current_month))
                        }
                    }
                }
            }

            item(key = "period_selector", contentType = "period_selector") {
                MoneyTrackCard(shape = MaterialTheme.shapes.large) {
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
                                    contentDescription = stringResource(R.string.budgets_previous_month)
                                )
                            }
                            Column(
                                modifier = Modifier.semantics(mergeDescendants = true) {
                                    liveRegion = LiveRegionMode.Polite
                                },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = uiState.periodLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = stringResource(
                                        R.string.budgets_monthly_expense,
                                        Formatters.formatCurrency(uiState.totalMonthlyExpense, currency)
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = onNextMonth) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.budgets_next_month)
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.hasAnyAlert) {
                item(key = "alerts_summary", contentType = "alerts") {
                    BudgetAlertsSummaryCard(uiState = uiState)
                }
            }

            item(key = "general_section", contentType = "section") {
                SectionHeader(title = stringResource(R.string.budgets_general_section))
            }

            if (uiState.generalBudget != null) {
                val general = uiState.generalBudget
                item(key = "general_budget_${general.id}", contentType = "budget") {
                    BudgetProgressCard(
                        budget = general,
                        currency = currency,
                        onClick = { onOpenEdit(general) },
                        onDeleteClick = { onRequestDelete(general) }
                    )
                }
            } else {
                item(key = "no_general_budget", contentType = "empty") {
                    MoneyTrackCard(shape = MaterialTheme.shapes.large) {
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
                                    text = stringResource(R.string.budgets_no_general_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = stringResource(R.string.budgets_no_general_subtitle, uiState.periodLabel),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(onClick = onOpenCreateGeneral) {
                                Text(stringResource(R.string.action_configure))
                            }
                        }
                    }
                }
            }

            item(key = "category_section", contentType = "section") {
                SectionHeader(title = stringResource(R.string.budgets_by_category_section))
            }

            if (uiState.categoryBudgets.isEmpty()) {
                item(key = "empty_category_budgets", contentType = "empty") {
                    EmptyStateCard(
                        icon = Icons.Outlined.AccountBalanceWallet,
                        title = stringResource(R.string.budgets_no_category_title),
                        subtitle = stringResource(R.string.budgets_no_category_subtitle),
                        actionLabel = stringResource(R.string.budgets_create_action),
                        onActionClick = onOpenCreate
                    )
                }
            } else {
                items(
                    items = uiState.categoryBudgets,
                    key = { "cat_budget_${it.id}" },
                    contentType = { "budget" }
                ) { budget ->
                    BudgetProgressCard(
                        budget = budget,
                        currency = currency,
                        onClick = { onOpenEdit(budget) },
                        onDeleteClick = { onRequestDelete(budget) }
                    )
                }
            }

            item(key = "bottom_spacer", contentType = "spacer") {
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
    val borderAccent = when {
        uiState.exceededCount > 0 -> financeColors.expense
        uiState.alert90Count > 0 -> financeColors.alert
        else -> financeColors.warning
    }
    val headerContentColor = when {
        uiState.exceededCount > 0 -> financeColors.expense
        uiState.alert90Count > 0 -> financeColors.alert
        else -> financeColors.warning
    }

    Card(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, borderAccent.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = headerContentColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.budgets_alerts_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = headerContentColor
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (uiState.exceededCount > 0) {
                    AlertCountBadge(
                        text = stringResource(R.string.budgets_alert_exceeded_badge, uiState.exceededCount),
                        containerColor = financeColors.expenseContainer,
                        contentColor = financeColors.onExpenseContainer
                    )
                }
                if (uiState.alert90Count > 0) {
                    AlertCountBadge(
                        text = stringResource(R.string.budgets_alert_90_badge, uiState.alert90Count),
                        containerColor = financeColors.alertContainer,
                        contentColor = financeColors.onAlertContainer
                    )
                }
                if (uiState.warning80Count > 0) {
                    AlertCountBadge(
                        text = stringResource(R.string.budgets_alert_80_badge, uiState.warning80Count),
                        containerColor = financeColors.warningContainer,
                        contentColor = financeColors.onWarningContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun AlertCountBadge(
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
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
                text = if (editing == null) {
                    stringResource(R.string.budgets_new)
                } else {
                    stringResource(R.string.budgets_edit)
                },
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.budgets_type_label, uiState.periodLabel),
                    style = MaterialTheme.typography.labelLarge
                )
                if (editing != null) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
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
                                text = editing.localizedTitle(),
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
                            label = { Text(stringResource(R.string.budgets_general_chip)) }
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
                            text = stringResource(R.string.budgets_existing_slot_hint, uiState.periodLabel),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                OutlinedTextField(
                    value = uiState.draftLimitText,
                    onValueChange = onLimitChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.budgets_limit_label, currency.code)) },
                    prefix = { Text("${currency.symbol} ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = uiState.limitError != null,
                    supportingText = uiState.limitError?.let { error -> { Text(error) } },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !uiState.isProcessing
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            Row {
                if (editing != null) {
                    TextButton(
                        onClick = onDeleteClick,
                        enabled = !uiState.isProcessing
                    ) {
                        Text(stringResource(R.string.action_delete), color = financeColors.expense)
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    enabled = !uiState.isProcessing
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        }
    )
}

@PreviewLightDark
@Composable
private fun BudgetsScreenPreview() {
    MoneyTrackTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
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
}
