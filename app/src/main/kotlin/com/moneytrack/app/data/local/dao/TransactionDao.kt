package com.moneytrack.app.data.local.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.moneytrack.app.data.local.entity.TransactionEntity
import com.moneytrack.app.data.local.relation.TransactionWithCategory
import com.moneytrack.app.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

data class CategoryTransactionCountRow(
    @ColumnInfo(name = "category_id")
    val categoryId: Long,
    @ColumnInfo(name = "tx_count")
    val count: Int
)

@Dao
interface TransactionDao {
    @Transaction
    @Query("SELECT * FROM transactions ORDER BY date_millis DESC, created_at_millis DESC, id DESC")
    fun observeAllWithCategory(): Flow<List<TransactionWithCategory>>

    @Transaction
    @Query("SELECT * FROM transactions ORDER BY date_millis DESC, created_at_millis DESC, id DESC LIMIT :limit")
    fun observeRecentWithCategory(limit: Int): Flow<List<TransactionWithCategory>>

    @Transaction
    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    fun observeByIdWithCategory(id: Long): Flow<TransactionWithCategory?>

    @Transaction
    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getByIdWithCategory(id: Long): TransactionWithCategory?

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = :type")
    fun observeTotalByType(type: TransactionType): Flow<Double>

    @Query(
        """
        SELECT COALESCE(SUM(amount), 0.0)
        FROM transactions
        WHERE type = :type AND date_millis >= :startMillis AND date_millis < :endMillis
        """
    )
    fun observeTotalByTypeInRange(
        type: TransactionType,
        startMillis: Long,
        endMillis: Long
    ): Flow<Double>

    @Transaction
    @Query(
        """
        SELECT * FROM transactions
        WHERE date_millis >= :startMillis AND date_millis < :endMillis
        ORDER BY date_millis DESC, created_at_millis DESC, id DESC
        """
    )
    fun observeBetweenDatesWithCategory(
        startMillis: Long,
        endMillis: Long
    ): Flow<List<TransactionWithCategory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: TransactionEntity): Long

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()

    @Query("SELECT category_id, COUNT(*) AS tx_count FROM transactions GROUP BY category_id")
    fun observeCountsByCategory(): Flow<List<CategoryTransactionCountRow>>

    @Query("UPDATE transactions SET category_id = :toCategoryId WHERE category_id = :fromCategoryId")
    suspend fun reassignCategory(fromCategoryId: Long, toCategoryId: Long)
}
