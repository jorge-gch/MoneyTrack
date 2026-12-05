package com.moneytrack.app.data.repository

import com.moneytrack.app.data.local.dao.TransactionDao
import com.moneytrack.app.data.local.entity.TransactionEntity
import com.moneytrack.app.data.mapper.toDomain
import com.moneytrack.app.data.mapper.toEntity
import com.moneytrack.app.domain.model.Transaction
import com.moneytrack.app.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface TransactionRepository {
    fun observeAll(): Flow<List<Transaction>>
    fun observeRecent(limit: Int): Flow<List<Transaction>>
    fun observeBetweenDates(startMillis: Long, endMillis: Long): Flow<List<Transaction>>
    fun observeTotalByType(type: TransactionType): Flow<Double>
    fun observeTotalByTypeInRange(
        type: TransactionType,
        startMillis: Long,
        endMillis: Long
    ): Flow<Double>
    fun observeTransactionCountsByCategory(): Flow<Map<Long, Int>> =
        observeAll().map { list -> list.groupingBy { it.category.id }.eachCount() }
    suspend fun getById(id: Long): Transaction?
    suspend fun insertTransaction(
        id: Long = 0L,
        description: String,
        amount: Double,
        type: TransactionType,
        categoryId: Long,
        dateMillis: Long,
        note: String
    ): Long
    suspend fun saveTransaction(transaction: Transaction): Long
    suspend fun deleteTransaction(id: Long)
    suspend fun reassignCategory(fromCategoryId: Long, toCategoryId: Long)
}

class RoomTransactionRepository(
    private val transactionDao: TransactionDao
) : TransactionRepository {

    override fun observeAll(): Flow<List<Transaction>> {
        return transactionDao.observeAllWithCategory().map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun observeRecent(limit: Int): Flow<List<Transaction>> {
        return transactionDao.observeRecentWithCategory(limit).map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun observeBetweenDates(startMillis: Long, endMillis: Long): Flow<List<Transaction>> {
        return transactionDao.observeBetweenDatesWithCategory(startMillis, endMillis).map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun observeTotalByType(type: TransactionType): Flow<Double> {
        return transactionDao.observeTotalByType(type)
    }

    override fun observeTotalByTypeInRange(
        type: TransactionType,
        startMillis: Long,
        endMillis: Long
    ): Flow<Double> {
        return transactionDao.observeTotalByTypeInRange(type, startMillis, endMillis)
    }

    override fun observeTransactionCountsByCategory(): Flow<Map<Long, Int>> {
        return transactionDao.observeCountsByCategory().map { rows ->
            rows.associate { it.categoryId to it.count }
        }
    }

    override suspend fun getById(id: Long): Transaction? {
        return transactionDao.getByIdWithCategory(id)?.toDomain()
    }

    override suspend fun insertTransaction(
        id: Long,
        description: String,
        amount: Double,
        type: TransactionType,
        categoryId: Long,
        dateMillis: Long,
        note: String
    ): Long {
        val entity = TransactionEntity(
            id = id,
            description = description,
            amount = amount,
            type = type,
            categoryId = categoryId,
            dateMillis = dateMillis,
            note = note
        )
        return if (id == 0L) {
            transactionDao.insert(entity)
        } else {
            val existingCreatedAt = transactionDao.getByIdWithCategory(id)?.transaction?.createdAtMillis
            transactionDao.update(
                entity.copy(createdAtMillis = existingCreatedAt ?: entity.createdAtMillis)
            )
            id
        }
    }

    override suspend fun saveTransaction(transaction: Transaction): Long {
        val entity = transaction.toEntity()
        return if (entity.id == 0L) {
            transactionDao.insert(entity)
        } else {
            transactionDao.update(entity)
            entity.id
        }
    }

    override suspend fun deleteTransaction(id: Long) {
        transactionDao.deleteById(id)
    }

    override suspend fun reassignCategory(fromCategoryId: Long, toCategoryId: Long) {
        transactionDao.reassignCategory(fromCategoryId, toCategoryId)
    }
}
