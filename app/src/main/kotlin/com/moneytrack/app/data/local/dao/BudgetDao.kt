package com.moneytrack.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.moneytrack.app.data.local.entity.BudgetEntity
import com.moneytrack.app.data.local.relation.BudgetWithCategory
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {
    @Transaction
    @Query(
        """
        SELECT * FROM budgets
        WHERE month = :month AND year = :year
        ORDER BY CASE WHEN category_id IS NULL THEN 0 ELSE 1 END, id ASC
        """
    )
    fun observeByMonthAndYearWithCategory(month: Int, year: Int): Flow<List<BudgetWithCategory>>

    @Transaction
    @Query("SELECT * FROM budgets ORDER BY year DESC, month DESC, id ASC")
    fun observeAllWithCategory(): Flow<List<BudgetWithCategory>>

    @Query("SELECT * FROM budgets WHERE category_id IS NULL AND month = :month AND year = :year LIMIT 1")
    suspend fun getGeneralBudget(month: Int, year: Int): BudgetEntity?

    @Query("SELECT * FROM budgets WHERE category_id = :categoryId AND month = :month AND year = :year LIMIT 1")
    suspend fun getCategoryBudget(categoryId: Long, month: Int, year: Int): BudgetEntity?

    @Query("SELECT * FROM budgets WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): BudgetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(budget: BudgetEntity): Long

    @Update
    suspend fun update(budget: BudgetEntity)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM budgets")
    suspend fun deleteAll()
}
