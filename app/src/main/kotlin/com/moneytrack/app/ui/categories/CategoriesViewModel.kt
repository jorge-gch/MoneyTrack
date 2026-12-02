package com.moneytrack.app.ui.categories

import androidx.lifecycle.ViewModel
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.ui.model.CategoryIconMapper
import com.moneytrack.app.ui.model.CategoryUiModel
import com.moneytrack.app.ui.model.SampleFinanceData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CategoriesUiState(
    val selectedTab: TransactionType = TransactionType.EXPENSE,
    val categories: List<CategoryUiModel> = SampleFinanceData.allCategories,
    val isDialogOpen: Boolean = false,
    val editingCategory: CategoryUiModel? = null,
    val draftName: String = "",
    val draftType: TransactionType = TransactionType.EXPENSE,
    val draftIconKey: String = CategoryIconMapper.availableIcons.first().key,
    val draftColorHex: Long = CategoryIconMapper.availableColorHexes.first(),
    val nameError: String? = null
) {
    val visibleCategories: List<CategoryUiModel>
        get() = categories.filter { it.type == selectedTab }

    val expenseCount: Int
        get() = categories.count { it.type == TransactionType.EXPENSE }

    val incomeCount: Int
        get() = categories.count { it.type == TransactionType.INCOME }
}

class CategoriesViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CategoriesUiState())
    val uiState: StateFlow<CategoriesUiState> = _uiState.asStateFlow()

    fun selectTab(type: TransactionType) {
        _uiState.update { it.copy(selectedTab = type) }
    }

    fun openCreateDialog() {
        _uiState.update {
            it.copy(
                isDialogOpen = true,
                editingCategory = null,
                draftName = "",
                draftType = it.selectedTab,
                draftIconKey = CategoryIconMapper.availableIcons.first().key,
                draftColorHex = CategoryIconMapper.availableColorHexes.first(),
                nameError = null
            )
        }
    }

    fun openEditDialog(category: CategoryUiModel) {
        _uiState.update {
            it.copy(
                isDialogOpen = true,
                editingCategory = category,
                draftName = category.name,
                draftType = category.type,
                draftIconKey = category.iconKey,
                draftColorHex = category.colorHex,
                nameError = null
            )
        }
    }

    fun dismissDialog() {
        _uiState.update { it.copy(isDialogOpen = false, nameError = null) }
    }

    fun updateDraftName(name: String) {
        _uiState.update { it.copy(draftName = name, nameError = null) }
    }

    fun updateDraftType(type: TransactionType) {
        _uiState.update { it.copy(draftType = type) }
    }

    fun updateDraftIcon(iconKey: String) {
        _uiState.update { it.copy(draftIconKey = iconKey) }
    }

    fun updateDraftColor(colorHex: Long) {
        _uiState.update { it.copy(draftColorHex = colorHex) }
    }

    fun saveDraftCategoryPreview() {
        val state = _uiState.value
        val trimmed = state.draftName.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(nameError = "Ingresa un nombre para la categoría") }
            return
        }

        val updatedList = if (state.editingCategory != null) {
            state.categories.map { cat ->
                if (cat.id == state.editingCategory.id) {
                    cat.copy(
                        name = trimmed,
                        type = state.draftType,
                        iconKey = state.draftIconKey,
                        colorHex = state.draftColorHex
                    )
                } else {
                    cat
                }
            }
        } else {
            val nextId = (state.categories.maxOfOrNull { it.id } ?: 0L) + 1L
            state.categories + CategoryUiModel(
                id = nextId,
                name = trimmed,
                type = state.draftType,
                iconKey = state.draftIconKey,
                colorHex = state.draftColorHex,
                isDefault = false
            )
        }

        _uiState.update {
            it.copy(
                categories = updatedList,
                selectedTab = state.draftType,
                isDialogOpen = false,
                nameError = null
            )
        }
    }

    fun deleteCustomCategoryPreview(categoryId: Long) {
        _uiState.update { state ->
            state.copy(categories = state.categories.filterNot { it.id == categoryId && !it.isDefault })
        }
    }
}
