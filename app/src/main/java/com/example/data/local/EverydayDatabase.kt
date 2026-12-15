package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        TaskEntity::class,
        NoteEntity::class,
        ShoppingItemEntity::class,
        ReminderEntity::class,
        ImportantDateEntity::class,
        HabitEntity::class,
        WalletEntity::class,
        ExpenseCategoryEntity::class,
        TransactionEntity::class,
        SavingsGoalEntity::class,
        ScanHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class EverydayDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun noteDao(): NoteDao
    abstract fun shoppingDao(): ShoppingDao
    abstract fun reminderDao(): ReminderDao
    abstract fun importantDateDao(): ImportantDateDao
    abstract fun habitDao(): HabitDao
    abstract fun moneyDao(): MoneyDao
    abstract fun scanHistoryDao(): ScanHistoryDao

    suspend fun ensureDefaultMoneySetup() {
        val dao = moneyDao()
        if (dao.getWalletsOnce().isEmpty()) {
            dao.insertWallet(WalletEntity(name = "Cash", type = "CASH", balance = 0.0, currencySymbol = "$"))
            dao.insertWallet(WalletEntity(name = "Main Bank", type = "BANK", balance = 0.0, currencySymbol = "$"))
        }
        if (dao.getCategoriesOnce().isEmpty()) {
            val defaults = listOf(
                ExpenseCategoryEntity(name = "Groceries", type = "EXPENSE", iconKey = "GROCERIES", colorIndex = 0),
                ExpenseCategoryEntity(name = "Dining", type = "EXPENSE", iconKey = "DINING", colorIndex = 1),
                ExpenseCategoryEntity(name = "Transport", type = "EXPENSE", iconKey = "TRANSPORT", colorIndex = 2),
                ExpenseCategoryEntity(name = "Bills & Utilities", type = "EXPENSE", iconKey = "BILLS", colorIndex = 3),
                ExpenseCategoryEntity(name = "Health", type = "EXPENSE", iconKey = "HEALTH", colorIndex = 4),
                ExpenseCategoryEntity(name = "Shopping", type = "EXPENSE", iconKey = "SHOPPING", colorIndex = 5),
                ExpenseCategoryEntity(name = "Salary", type = "INCOME", iconKey = "SALARY", colorIndex = 0),
                ExpenseCategoryEntity(name = "Freelance", type = "INCOME", iconKey = "FREELANCE", colorIndex = 2)
            )
            defaults.forEach { dao.insertCategory(it) }
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: EverydayDatabase? = null

        fun getInstance(context: Context): EverydayDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EverydayDatabase::class.java,
                    "everyday_utility.db"
                ).build().also { db ->
                    INSTANCE = db
                    CoroutineScope(Dispatchers.IO).launch {
                        db.ensureDefaultMoneySetup()
                    }
                }
            }
        }
    }
}
