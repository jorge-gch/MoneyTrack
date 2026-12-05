package com.moneytrack.app.data.repository

import com.moneytrack.app.data.local.dao.CategoryDao
import com.moneytrack.app.data.local.seed.DefaultCategoriesSeeder
import com.moneytrack.app.data.mapper.toDomain
import com.moneytrack.app.data.mapper.toEntity
import com.moneytrack.app.domain.model.Category
import com.moneytrack.app.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface CategoryRepository {
    fun observeAll(): Flow<List<Category>>
    fun observeByType(type: TransactionType): Flow<List<Category>>
    suspend fun getById(id: Long): Category?
    suspend fun getAssociatedTransactionCount(categoryId: Long): Int
    suspend fun ensureDefaultCategoriesSeeded()
    suspend fun saveCategory(category: Category): Long
    suspend fun deleteCategory(categoryId: Long): Boolean
}

class RoomCategoryRepository(
    private val categoryDao: CategoryDao,
    private val runInTransaction: suspend (suspend () -> Unit) -> Unit = { it() }
) : CategoryRepository {
    private val seedMutex = Mutex()

    override fun observeAll(): Flow<List<Category>> {
        return categoryDao.observeAll().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun observeByType(type: TransactionType): Flow<List<Category>> {
        return categoryDao.observeByType(type).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getById(id: Long): Category? {
        return categoryDao.getById(id)?.toDomain()
    }

    override suspend fun getAssociatedTransactionCount(categoryId: Long): Int {
        return categoryDao.countTransactionsForCategory(categoryId)
    }

    override suspend fun ensureDefaultCategoriesSeeded() {
        seedMutex.withLock {
            runInTransaction {
                if (categoryDao.countAll() == 0) {
                    categoryDao.insertAll(DefaultCategoriesSeeder.getDefaultCategories())
                }
            }
        }
    }

    override suspend fun saveCategory(category: Category): Long {
        val entity = category.toEntity()
        return if (entity.id == 0L) {
            categoryDao.insert(entity)
        } else {
            categoryDao.update(entity)
            entity.id
        }
    }

    override suspend fun deleteCategory(categoryId: Long): Boolean {
        val existing = categoryDao.getById(categoryId) ?: return false
        if (existing.isDefault) {
            return false
        }
        val associatedCount = categoryDao.countTransactionsForCategory(categoryId)
        if (associatedCount > 0) {
            return false
        }
        categoryDao.deleteById(categoryId)
        return true
    }
}
