package com.moneytrack.app.data.mapper

import com.moneytrack.app.data.local.entity.BudgetEntity
import com.moneytrack.app.data.local.entity.CategoryEntity
import com.moneytrack.app.data.local.entity.TransactionEntity
import com.moneytrack.app.data.local.relation.BudgetWithCategory
import com.moneytrack.app.data.local.relation.TransactionWithCategory
import com.moneytrack.app.domain.model.Budget
import com.moneytrack.app.domain.model.Category
import com.moneytrack.app.domain.model.Transaction
import com.moneytrack.app.ui.model.BudgetUiModel
import com.moneytrack.app.ui.model.CategoryUiModel
import com.moneytrack.app.ui.model.TransactionUiModel

fun CategoryEntity.toDomain(): Category = Category(
    id = id,
    name = name,
    type = type,
    iconKey = iconKey,
    colorHex = colorHex,
    isDefault = isDefault
)

fun Category.toEntity(): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    type = type,
    iconKey = iconKey,
    colorHex = colorHex,
    isDefault = isDefault
)

fun Category.toUiModel(): CategoryUiModel = CategoryUiModel(
    id = id,
    name = name,
    type = type,
    iconKey = iconKey,
    colorHex = colorHex,
    isDefault = isDefault
)

fun TransactionWithCategory.toDomain(): Transaction = Transaction(
    id = transaction.id,
    description = transaction.description,
    amount = transaction.amount,
    type = transaction.type,
    category = category.toDomain(),
    dateMillis = transaction.dateMillis,
    note = transaction.note,
    createdAtMillis = transaction.createdAtMillis
)

fun Transaction.toEntity(): TransactionEntity = TransactionEntity(
    id = id,
    description = description,
    amount = amount,
    type = type,
    categoryId = category.id,
    dateMillis = dateMillis,
    note = note,
    createdAtMillis = createdAtMillis
)

fun Transaction.toUiModel(): TransactionUiModel = TransactionUiModel(
    id = id,
    description = description,
    amount = amount,
    type = type,
    category = category.toUiModel(),
    dateMillis = dateMillis,
    note = note
)

fun BudgetWithCategory.toDomain(): Budget = Budget(
    id = budget.id,
    category = category?.toDomain(),
    limitAmount = budget.limitAmount,
    month = budget.month,
    year = budget.year
)

fun Budget.toEntity(): BudgetEntity = BudgetEntity(
    id = id,
    categoryId = category?.id,
    limitAmount = limitAmount,
    month = month,
    year = year
)

fun Budget.toUiModel(spentAmount: Double): BudgetUiModel = BudgetUiModel(
    id = id,
    category = category?.toUiModel(),
    limitAmount = limitAmount,
    spentAmount = spentAmount,
    month = month,
    year = year
)
