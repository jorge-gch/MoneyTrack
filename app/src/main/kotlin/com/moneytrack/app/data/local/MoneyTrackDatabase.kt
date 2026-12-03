package com.moneytrack.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.moneytrack.app.data.local.converter.RoomConverters
import com.moneytrack.app.data.local.dao.BudgetDao
import com.moneytrack.app.data.local.dao.CategoryDao
import com.moneytrack.app.data.local.dao.TransactionDao
import com.moneytrack.app.data.local.entity.BudgetEntity
import com.moneytrack.app.data.local.entity.CategoryEntity
import com.moneytrack.app.data.local.entity.TransactionEntity
import com.moneytrack.app.data.local.seed.DefaultCategoriesSeeder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        TransactionEntity::class,
        CategoryEntity::class,
        BudgetEntity::class
    ],
    version = DatabaseConfig.DATABASE_VERSION,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class MoneyTrackDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao

    companion object {
        @Volatile
        private var instance: MoneyTrackDatabase? = null

        fun getInstance(context: Context): MoneyTrackDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }
        }

        private fun buildDatabase(appContext: Context): MoneyTrackDatabase {
            val seedScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            return Room.databaseBuilder(
                appContext,
                MoneyTrackDatabase::class.java,
                DatabaseConfig.DATABASE_NAME
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        seedScope.launch {
                            val database = getInstance(appContext)
                            if (database.categoryDao().countAll() == 0) {
                                database.categoryDao().insertAll(
                                    DefaultCategoriesSeeder.getDefaultCategories()
                                )
                            }
                        }
                    }
                })
                .build()
        }
    }
}
