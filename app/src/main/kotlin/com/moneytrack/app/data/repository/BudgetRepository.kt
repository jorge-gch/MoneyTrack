package com.moneytrack.app.data.repository

import com.moneytrack.app.data.local.dao.BudgetDao
import com.moneytrack.app.data.local.entity.BudgetEntity
import com.moneytrack.app.data.mapper.toDomain
import com.moneytrack.app.domain.model.Budget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface BudgetRepository {
    fun observeByMonthAndYear(month: Int, year: Int): Flow<List<Budget>>
    fun observeAll(): Flow<List<Budget>>
    suspend fun saveBudget(
        id: Long = 0L,
        categoryId: Long?,
        limitAmount: Double,
        month: Int,
        year: Int
    ): Long
    suspend fun deleteBudget(id: Long)
}

class RoomBudgetRepository(
    private val budgetDao: BudgetDao,
    private val runInTransaction: suspend (suspend () -> Long) -> Long = { it() }
) : BudgetRepository {

    override fun observeByMonthAndYear(month: Int, year: Int): Flow<List<Budget>> {
        return budgetDao.observeByMonthAndYearWithCategory(month, year).map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun observeAll(): Flow<List<Budget>> {
        return budgetDao.observeAllWithCategory().map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun saveBudget(
        id: Long,
        categoryId: Long?,
        limitAmount: Double,
        month: Int,
        year: Int
    ): Long = runInTransaction {
        val existingForSlot = if (categoryId == null) {
            budgetDao.getGeneralBudget(month, year)
        } else {
            budgetDao.getCategoryBudget(categoryId, month, year)
        }

        val targetId = when {
            id != 0L && (existingForSlot == null || existingForSlot.id == id) -> id
            existingForSlot != null -> existingForSlot.id
            else -> 0L
        }

        val entity = BudgetEntity(
            id = targetId,
            categoryId = categoryId,
            limitAmount = limitAmount,
            month = month,
            year = year
        )
        if (targetId == 0L) {
            budgetDao.insert(entity)
        } else {
            budgetDao.update(entity)
            targetId
        }
    }

    override suspend fun deleteBudget(id: Long) {
        budgetDao.deleteById(id)
    }
}
