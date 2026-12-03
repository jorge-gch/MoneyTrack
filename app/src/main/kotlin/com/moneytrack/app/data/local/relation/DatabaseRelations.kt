package com.moneytrack.app.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.moneytrack.app.data.local.entity.BudgetEntity
import com.moneytrack.app.data.local.entity.CategoryEntity
import com.moneytrack.app.data.local.entity.TransactionEntity

data class TransactionWithCategory(
    @Embedded
    val transaction: TransactionEntity,
    @Relation(
        parentColumn = "category_id",
        entityColumn = "id"
    )
    val category: CategoryEntity
)

data class BudgetWithCategory(
    @Embedded
    val budget: BudgetEntity,
    @Relation(
        parentColumn = "category_id",
        entityColumn = "id"
    )
    val category: CategoryEntity?
)

data class CategoryWithTransactions(
    @Embedded
    val category: CategoryEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "category_id"
    )
    val transactions: List<TransactionEntity>
)
