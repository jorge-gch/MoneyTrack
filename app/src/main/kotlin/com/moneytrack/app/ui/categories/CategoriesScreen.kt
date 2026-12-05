package com.moneytrack.app.ui.categories

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.R
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.ui.MoneyTrackViewModelFactory
import com.moneytrack.app.ui.components.CategoryIconBadge
import com.moneytrack.app.ui.components.MoneyTrackCard
import com.moneytrack.app.ui.model.CategoryIconMapper
import com.moneytrack.app.ui.model.CategoryUiModel
import com.moneytrack.app.ui.model.SampleFinanceData
import com.moneytrack.app.ui.theme.MoneyTrackTheme

@Composable
fun CategoriesScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CategoriesViewModel = viewModel(factory = MoneyTrackViewModelFactory.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.consumeStatusMessage()
        }
    }

    CategoriesContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onTabSelect = viewModel::selectTab,
        onOpenCreate = viewModel::openCreateDialog,
        onOpenEdit = viewModel::openEditDialog,
        onRequestDelete = viewModel::requestDeleteCategory,
        onSelectReassignTarget = viewModel::selectReassignTarget,
        onConfirmDelete = viewModel::confirmDeleteCategory,
        onDismissDeletePrompt = viewModel::dismissDeletePrompt,
        onDismissDialog = viewModel::dismissDialog,
        onDraftNameChange = viewModel::updateDraftName,
        onDraftTypeChange = viewModel::updateDraftType,
        onDraftIconSelect = viewModel::updateDraftIcon,
        onDraftColorSelect = viewModel::updateDraftColor,
        onSaveDraft = viewModel::saveCategory,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CategoriesContent(
    uiState: CategoriesUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onTabSelect: (TransactionType) -> Unit,
    onOpenCreate: () -> Unit,
    onOpenEdit: (CategoryUiModel) -> Unit,
    onRequestDelete: (CategoryUiModel) -> Unit,
    onSelectReassignTarget: (Long) -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissDeletePrompt: () -> Unit,
    onDismissDialog: () -> Unit,
    onDraftNameChange: (String) -> Unit,
    onDraftTypeChange: (TransactionType) -> Unit,
    onDraftIconSelect: (String) -> Unit,
    onDraftColorSelect: (Long) -> Unit,
    onSaveDraft: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = MoneyTrackTheme.financeColors

    if (uiState.isDialogOpen) {
        CategoryEditorDialog(
            uiState = uiState,
            onDismiss = onDismissDialog,
            onNameChange = onDraftNameChange,
            onTypeChange = onDraftTypeChange,
            onIconSelect = onDraftIconSelect,
            onColorSelect = onDraftColorSelect,
            onConfirm = onSaveDraft
        )
    }

    uiState.deletePrompt?.let { prompt ->
        DeleteCategoryDialog(
            prompt = prompt,
            isProcessing = uiState.isProcessing,
            onSelectTarget = onSelectReassignTarget,
            onConfirm = onConfirmDelete,
            onDismiss = onDismissDeletePrompt
        )
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = { Text(stringResource(R.string.categories_title), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenCreate,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.categories_new)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                val tabs = listOf(
                    TransactionType.EXPENSE to "${stringResource(R.string.type_expenses)} (${uiState.expenseCount})",
                    TransactionType.INCOME to "${stringResource(R.string.type_incomes)} (${uiState.incomeCount})"
                )
                tabs.forEachIndexed { index, (type, label) ->
                    SegmentedButton(
                        selected = uiState.selectedTab == type,
                        onClick = { onTabSelect(type) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size)
                    ) {
                        Text(label, fontWeight = FontWeight.Medium)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(uiState.visibleCategories, key = { it.id }) { category ->
                    val associatedCount = uiState.transactionCountsByCategoryId[category.id] ?: 0
                    val movementsLabel = when (associatedCount) {
                        0 -> stringResource(R.string.categories_no_movements)
                        1 -> stringResource(R.string.categories_one_movement)
                        else -> stringResource(R.string.categories_many_movements, associatedCount)
                    }
                    MoneyTrackCard(cornerRadius = 18.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryIconBadge(category = category)

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = category.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = if (category.isDefault) {
                                                stringResource(R.string.categories_default_badge)
                                            } else {
                                                stringResource(R.string.categories_custom_badge)
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = movementsLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            IconButton(onClick = { onOpenEdit(category) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = stringResource(R.string.categories_edit),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (!category.isDefault) {
                                IconButton(onClick = { onRequestDelete(category) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = stringResource(R.string.categories_delete),
                                        tint = financeColors.expense
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryEditorDialog(
    uiState: CategoriesUiState,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onTypeChange: (TransactionType) -> Unit,
    onIconSelect: (String) -> Unit,
    onColorSelect: (Long) -> Unit,
    onConfirm: () -> Unit
) {
    val previewCategory = CategoryUiModel(
        id = uiState.editingCategory?.id ?: 0L,
        name = uiState.draftName.trim().ifEmpty { stringResource(R.string.categories_preview_placeholder) },
        type = uiState.draftType,
        iconKey = uiState.draftIconKey,
        colorHex = uiState.draftColorHex,
        isDefault = uiState.editingCategory?.isDefault ?: false
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (uiState.editingCategory == null) {
                    stringResource(R.string.categories_new)
                } else {
                    stringResource(R.string.categories_edit)
                },
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CategoryIconBadge(category = previewCategory)
                        Column {
                            Text(
                                text = previewCategory.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (uiState.draftType == TransactionType.EXPENSE) {
                                    stringResource(R.string.type_expense)
                                } else {
                                    stringResource(R.string.type_income)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = uiState.draftName,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.categories_name_label)) },
                    isError = uiState.nameError != null,
                    supportingText = {
                        Text(
                            uiState.nameError
                                ?: "${uiState.draftName.length}/${CategoriesViewModel.MAX_NAME_LENGTH}"
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        val types = listOf(
                            TransactionType.EXPENSE to stringResource(R.string.type_expense),
                            TransactionType.INCOME to stringResource(R.string.type_income)
                        )
                        types.forEachIndexed { index, (type, label) ->
                            SegmentedButton(
                                selected = uiState.draftType == type,
                                onClick = { onTypeChange(type) },
                                enabled = uiState.canEditType,
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = types.size)
                            ) {
                                Text(label)
                            }
                        }
                    }
                    if (!uiState.canEditType) {
                        val lockReason = if (uiState.editingCategory?.isDefault == true) {
                            stringResource(R.string.categories_lock_default)
                        } else {
                            stringResource(R.string.categories_lock_in_use, uiState.editingAssociatedCount)
                        }
                        Text(
                            text = lockReason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.categories_color_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CategoryIconMapper.availableColorHexes.forEach { hex ->
                        val selected = uiState.draftColorHex == hex
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (selected) 3.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { onColorSelect(hex) }
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.categories_icon_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val activeColor = Color(uiState.draftColorHex)
                    CategoryIconMapper.availableIcons.forEach { option ->
                        val selected = uiState.draftIconKey == option.key
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) activeColor.copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .border(
                                    width = if (selected) 1.5.dp else 0.dp,
                                    color = if (selected) activeColor else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onIconSelect(option.key) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = option.label,
                                tint = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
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
            TextButton(
                onClick = onDismiss,
                enabled = !uiState.isProcessing
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun DeleteCategoryDialog(
    prompt: DeleteCategoryPrompt,
    isProcessing: Boolean,
    onSelectTarget: (Long) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val financeColors = MoneyTrackTheme.financeColors

    when (prompt) {
        is DeleteCategoryPrompt.ConfirmSimple -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.categories_delete), fontWeight = FontWeight.SemiBold) },
                text = {
                    Text(stringResource(R.string.categories_delete_simple_message, prompt.category.name))
                },
                confirmButton = {
                    TextButton(
                        onClick = onConfirm,
                        enabled = !isProcessing
                    ) {
                        Text(stringResource(R.string.action_delete), color = financeColors.expense)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss, enabled = !isProcessing) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            )
        }

        is DeleteCategoryPrompt.ReassignTransactions -> {
            val hasTargets = prompt.targetCategories.isNotEmpty()
            AlertDialog(
                onDismissRequest = onDismiss,
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = financeColors.warning
                    )
                },
                title = {
                    Text(
                        text = stringResource(R.string.categories_in_use_title),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (prompt.associatedCount == 1) {
                                stringResource(R.string.categories_in_use_message_one, prompt.category.name)
                            } else {
                                stringResource(
                                    R.string.categories_in_use_message_many,
                                    prompt.category.name,
                                    prompt.associatedCount
                                )
                            }
                        )
                        if (!hasTargets) {
                            Text(
                                text = stringResource(R.string.categories_no_reassign_targets),
                                style = MaterialTheme.typography.bodyMedium,
                                color = financeColors.expense
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 240.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                prompt.targetCategories.forEach { target ->
                                    val selected = target.id == prompt.selectedTargetCategoryId
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSelectTarget(target.id) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                        },
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                            }
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = selected,
                                                onClick = { onSelectTarget(target.id) }
                                            )
                                            CategoryIconBadge(
                                                category = target,
                                                size = 32.dp,
                                                iconSize = 18.dp
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = target.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = onConfirm,
                        enabled = !isProcessing && hasTargets && prompt.selectedTargetCategoryId != null
                    ) {
                        Text(stringResource(R.string.categories_reassign_and_delete), color = financeColors.expense)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss, enabled = !isProcessing) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CategoriesScreenPreview() {
    MoneyTrackTheme {
        CategoriesContent(
            uiState = CategoriesUiState(categories = SampleFinanceData.allCategories),
            snackbarHostState = remember { SnackbarHostState() },
            onNavigateBack = {},
            onTabSelect = {},
            onOpenCreate = {},
            onOpenEdit = {},
            onRequestDelete = {},
            onSelectReassignTarget = {},
            onConfirmDelete = {},
            onDismissDeletePrompt = {},
            onDismissDialog = {},
            onDraftNameChange = {},
            onDraftTypeChange = {},
            onDraftIconSelect = {},
            onDraftColorSelect = {},
            onSaveDraft = {}
        )
    }
}
