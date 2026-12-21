package com.moneytrack.app.ui.categories

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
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
import com.moneytrack.app.ui.theme.resolveCategoryColor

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
                title = {
                    Text(
                        text = stringResource(R.string.categories_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() }
                    )
                },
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
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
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
                items(
                    items = uiState.visibleCategories,
                    key = { "cat_${it.id}" },
                    contentType = { "category" }
                ) { category ->
                    val associatedCount = uiState.transactionCountsByCategoryId[category.id] ?: 0
                    val movementsLabel = when (associatedCount) {
                        0 -> stringResource(R.string.categories_no_movements)
                        1 -> stringResource(R.string.categories_one_movement)
                        else -> stringResource(R.string.categories_many_movements, associatedCount)
                    }
                    MoneyTrackCard(shape = MaterialTheme.shapes.medium) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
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
                                        shape = MaterialTheme.shapes.extraSmall,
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
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            IconButton(onClick = { onOpenEdit(category) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = stringResource(
                                        R.string.categories_edit_item_cd,
                                        category.name
                                    ),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (!category.isDefault) {
                                IconButton(onClick = { onRequestDelete(category) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = stringResource(
                                            R.string.categories_delete_item_cd,
                                            category.name
                                        ),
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
    val isDark = MoneyTrackTheme.isDark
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
                    shape = MaterialTheme.shapes.small,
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
                    shape = MaterialTheme.shapes.medium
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
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    modifier = Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CategoryIconMapper.availableColorOptions.forEach { colorOption ->
                        val selected = uiState.draftColorHex == colorOption.hex
                        val swatchColor = remember(colorOption.hex, isDark) {
                            resolveCategoryColor(colorOption.hex, isDark)
                        }
                        val colorName = stringResource(colorOption.labelRes)
                        val colorDescription = stringResource(R.string.categories_color_option, colorName)
                        val checkTint = if (swatchColor.luminance() > 0.45f) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimary
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = { onColorSelect(colorOption.hex) }
                                )
                                .semantics { contentDescription = colorDescription },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (selected) 2.5.dp else 0.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = checkTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.categories_icon_label),
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    modifier = Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val activeColor = remember(uiState.draftColorHex, isDark) {
                        resolveCategoryColor(uiState.draftColorHex, isDark)
                    }
                    val tileShape = MaterialTheme.shapes.small
                    CategoryIconMapper.availableIcons.forEach { option ->
                        val selected = uiState.draftIconKey == option.key
                        val iconDescription = stringResource(option.labelRes)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(tileShape)
                                .background(
                                    if (selected) activeColor.copy(alpha = if (isDark) 0.24f else 0.18f)
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .border(
                                    width = if (selected) 1.5.dp else 0.dp,
                                    color = if (selected) activeColor else Color.Transparent,
                                    shape = tileShape
                                )
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = { onIconSelect(option.key) }
                                )
                                .semantics { contentDescription = iconDescription },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                tint = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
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
                                    .selectableGroup()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                prompt.targetCategories.forEach { target ->
                                    val selected = target.id == prompt.selectedTargetCategoryId
                                    val itemShape = MaterialTheme.shapes.small
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .clip(itemShape)
                                            .selectable(
                                                selected = selected,
                                                role = Role.RadioButton,
                                                onClick = { onSelectTarget(target.id) }
                                            ),
                                        shape = itemShape,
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
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = selected,
                                                onClick = null
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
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

@PreviewLightDark
@Composable
private fun CategoriesScreenPreview() {
    MoneyTrackTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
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
}
