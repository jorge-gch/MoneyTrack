package com.moneytrack.app.ui.categories

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneytrack.app.data.mapper.toUiModel
import com.moneytrack.app.data.repository.CategoryRepository
import com.moneytrack.app.data.repository.TransactionRepository
import com.moneytrack.app.domain.model.Category
import com.moneytrack.app.domain.model.TransactionType
import com.moneytrack.app.domain.util.runCatchingCancellable
import com.moneytrack.app.ui.model.CategoryIconMapper
import com.moneytrack.app.ui.model.CategoryUiModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface DeleteCategoryPrompt {
    val category: CategoryUiModel

    data class ConfirmSimple(
        override val category: CategoryUiModel
    ) : DeleteCategoryPrompt

    data class ReassignTransactions(
        override val category: CategoryUiModel,
        val associatedCount: Int,
        val targetCategories: List<CategoryUiModel>,
        val selectedTargetCategoryId: Long?
    ) : DeleteCategoryPrompt
}

private data class CategoriesDraftState(
    val selectedTab: TransactionType = TransactionType.EXPENSE,
    val isDialogOpen: Boolean = false,
    val editingCategory: CategoryUiModel? = null,
    val draftName: String = "",
    val draftType: TransactionType = TransactionType.EXPENSE,
    val draftIconKey: String = CategoryIconMapper.availableIcons.first().key,
    val draftColorHex: Long = CategoryIconMapper.availableColorHexes.first(),
    val nameError: String? = null,
    val deletePrompt: DeleteCategoryPrompt? = null,
    val isProcessing: Boolean = false,
    val statusMessage: String? = null
)

@Immutable
data class CategoriesUiState(
    val selectedTab: TransactionType = TransactionType.EXPENSE,
    val categories: List<CategoryUiModel> = emptyList(),
    val transactionCountsByCategoryId: Map<Long, Int> = emptyMap(),
    val isDialogOpen: Boolean = false,
    val editingCategory: CategoryUiModel? = null,
    val editingAssociatedCount: Int = 0,
    val draftName: String = "",
    val draftType: TransactionType = TransactionType.EXPENSE,
    val draftIconKey: String = CategoryIconMapper.availableIcons.first().key,
    val draftColorHex: Long = CategoryIconMapper.availableColorHexes.first(),
    val nameError: String? = null,
    val deletePrompt: DeleteCategoryPrompt? = null,
    val isProcessing: Boolean = false,
    val statusMessage: String? = null
) {
    val visibleCategories: List<CategoryUiModel> = categories.filter { it.type == selectedTab }

    val expenseCount: Int = categories.count { it.type == TransactionType.EXPENSE }

    val incomeCount: Int = categories.count { it.type == TransactionType.INCOME }

    val canEditType: Boolean =
        editingCategory == null || (!editingCategory.isDefault && editingAssociatedCount == 0)
}

class CategoriesViewModel(
    private val categoryRepository: CategoryRepository,
    private val transactionRepository: TransactionRepository,
    private val runInTransaction: suspend (suspend () -> Unit) -> Unit = { it() }
) : ViewModel() {

    private val draftState = MutableStateFlow(CategoriesDraftState())

    init {
        viewModelScope.launch {
            runCatchingCancellable { categoryRepository.ensureDefaultCategoriesSeeded() }
        }
    }

    val uiState: StateFlow<CategoriesUiState> = combine(
        categoryRepository.observeAll(),
        transactionRepository.observeTransactionCountsByCategory(),
        draftState
    ) { categories, countsByCategory, draft ->
        val categoryUiModels = categories.map { it.toUiModel() }
        val editingCount = draft.editingCategory?.let { countsByCategory[it.id] ?: 0 } ?: 0

        CategoriesUiState(
            selectedTab = draft.selectedTab,
            categories = categoryUiModels,
            transactionCountsByCategoryId = countsByCategory,
            isDialogOpen = draft.isDialogOpen,
            editingCategory = draft.editingCategory,
            editingAssociatedCount = editingCount,
            draftName = draft.draftName,
            draftType = draft.draftType,
            draftIconKey = draft.draftIconKey,
            draftColorHex = draft.draftColorHex,
            nameError = draft.nameError,
            deletePrompt = draft.deletePrompt,
            isProcessing = draft.isProcessing,
            statusMessage = draft.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CategoriesUiState()
    )

    fun selectTab(type: TransactionType) {
        draftState.update { it.copy(selectedTab = type) }
    }

    fun openCreateDialog() {
        draftState.update {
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
        draftState.update {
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
        draftState.update { it.copy(isDialogOpen = false, editingCategory = null, nameError = null) }
    }

    fun updateDraftName(name: String) {
        val capped = if (name.length <= MAX_NAME_LENGTH) name else name.take(MAX_NAME_LENGTH)
        draftState.update { it.copy(draftName = capped, nameError = null) }
    }

    fun updateDraftType(type: TransactionType) {
        val currentUi = uiState.value
        if (!currentUi.canEditType) return
        draftState.update { it.copy(draftType = type, nameError = null) }
    }

    fun updateDraftIcon(iconKey: String) {
        draftState.update { it.copy(draftIconKey = iconKey) }
    }

    fun updateDraftColor(colorHex: Long) {
        draftState.update { it.copy(draftColorHex = colorHex) }
    }

    fun saveCategory() {
        val currentUi = uiState.value
        val state = draftState.value
        if (state.isProcessing) return

        val trimmed = state.draftName.trim()
        val editing = state.editingCategory
        val effectiveType = if (currentUi.canEditType) state.draftType else (editing?.type ?: state.draftType)

        val duplicateExists = currentUi.categories.any { existing ->
            existing.id != editing?.id &&
                existing.type == effectiveType &&
                existing.name.trim().equals(trimmed, ignoreCase = true)
        }

        val nameError = when {
            trimmed.isEmpty() -> "Ingresa un nombre para la categoría"
            trimmed.length < MIN_NAME_LENGTH ->
                "El nombre debe tener al menos $MIN_NAME_LENGTH caracteres"
            duplicateExists -> "Ya existe una categoría con ese nombre"
            else -> null
        }

        if (nameError != null) {
            draftState.update { it.copy(nameError = nameError) }
            return
        }

        draftState.update { it.copy(isProcessing = true) }
        viewModelScope.launch {
            val category = Category(
                id = editing?.id ?: 0L,
                name = trimmed,
                type = effectiveType,
                iconKey = state.draftIconKey,
                colorHex = state.draftColorHex,
                isDefault = editing?.isDefault ?: false
            )
            runCatchingCancellable {
                categoryRepository.saveCategory(category)
            }.onSuccess {
                draftState.update {
                    it.copy(
                        selectedTab = effectiveType,
                        isDialogOpen = false,
                        editingCategory = null,
                        nameError = null,
                        isProcessing = false,
                        statusMessage = if (editing == null) "Categoría creada" else "Categoría actualizada"
                    )
                }
            }.onFailure {
                draftState.update {
                    it.copy(
                        isProcessing = false,
                        statusMessage = "No se pudo guardar la categoría"
                    )
                }
            }
        }
    }

    fun requestDeleteCategory(category: CategoryUiModel) {
        if (category.isDefault) {
            draftState.update {
                it.copy(statusMessage = "Las categorías predeterminadas no se pueden eliminar")
            }
            return
        }

        viewModelScope.launch {
            runCatchingCancellable {
                val associatedCount = categoryRepository.getAssociatedTransactionCount(category.id)
                if (associatedCount <= 0) {
                    DeleteCategoryPrompt.ConfirmSimple(category)
                } else {
                    buildReassignPrompt(category, associatedCount)
                }
            }.onSuccess { prompt ->
                draftState.update { it.copy(deletePrompt = prompt) }
            }.onFailure {
                draftState.update {
                    it.copy(statusMessage = "No se pudo verificar la categoría")
                }
            }
        }
    }

    fun selectReassignTarget(targetCategoryId: Long) {
        draftState.update { state ->
            val currentPrompt = state.deletePrompt as? DeleteCategoryPrompt.ReassignTransactions
                ?: return@update state
            state.copy(
                deletePrompt = currentPrompt.copy(selectedTargetCategoryId = targetCategoryId)
            )
        }
    }

    fun dismissDeletePrompt() {
        draftState.update { it.copy(deletePrompt = null) }
    }

    fun confirmDeleteCategory() {
        val currentState = draftState.value
        val prompt = currentState.deletePrompt ?: return
        if (currentState.isProcessing) return

        draftState.update { it.copy(isProcessing = true) }
        viewModelScope.launch {
            runCatchingCancellable {
                when (prompt) {
                    is DeleteCategoryPrompt.ConfirmSimple -> {
                        val deleted = categoryRepository.deleteCategory(prompt.category.id)
                        if (deleted) {
                            draftState.update {
                                it.copy(
                                    deletePrompt = null,
                                    isProcessing = false,
                                    statusMessage = "Categoría \"${prompt.category.name}\" eliminada"
                                )
                            }
                        } else {
                            val currentCount = categoryRepository.getAssociatedTransactionCount(prompt.category.id)
                            val updatedPrompt = if (currentCount > 0) {
                                buildReassignPrompt(prompt.category, currentCount)
                            } else {
                                null
                            }
                            draftState.update {
                                it.copy(
                                    deletePrompt = updatedPrompt,
                                    isProcessing = false,
                                    statusMessage = if (updatedPrompt == null) {
                                        "No se pudo eliminar la categoría"
                                    } else {
                                        null
                                    }
                                )
                            }
                        }
                    }

                    is DeleteCategoryPrompt.ReassignTransactions -> {
                        val targetId = prompt.selectedTargetCategoryId
                        if (targetId == null || targetId == prompt.category.id) {
                            draftState.update {
                                it.copy(
                                    isProcessing = false,
                                    statusMessage = "Selecciona una categoría destino para reasignar"
                                )
                            }
                            return@launch
                        }

                        var deleted = false
                        runInTransaction {
                            transactionRepository.reassignCategory(
                                fromCategoryId = prompt.category.id,
                                toCategoryId = targetId
                            )
                            deleted = categoryRepository.deleteCategory(prompt.category.id)
                        }
                        draftState.update {
                            it.copy(
                                deletePrompt = null,
                                isProcessing = false,
                                statusMessage = if (deleted) {
                                    "Se reasignaron ${prompt.associatedCount} movimientos y se eliminó \"${prompt.category.name}\""
                                } else {
                                    "No se pudo completar la eliminación de la categoría"
                                }
                            )
                        }
                    }
                }
            }.onFailure {
                draftState.update {
                    it.copy(
                        deletePrompt = null,
                        isProcessing = false,
                        statusMessage = "Error al eliminar la categoría"
                    )
                }
            }
        }
    }

    fun consumeStatusMessage() {
        draftState.update { it.copy(statusMessage = null) }
    }

    private fun buildReassignPrompt(
        category: CategoryUiModel,
        associatedCount: Int
    ): DeleteCategoryPrompt.ReassignTransactions {
        val candidates = uiState.value.categories
            .filter { it.type == category.type && it.id != category.id }
        val defaultTarget = candidates.firstOrNull {
            it.isDefault && it.name.equals("Otros", ignoreCase = true)
        } ?: candidates.firstOrNull()

        return DeleteCategoryPrompt.ReassignTransactions(
            category = category,
            associatedCount = associatedCount,
            targetCategories = candidates,
            selectedTargetCategoryId = defaultTarget?.id
        )
    }

    companion object {
        const val MIN_NAME_LENGTH = 2
        const val MAX_NAME_LENGTH = 30
    }
}
