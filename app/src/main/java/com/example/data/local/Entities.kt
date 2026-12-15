package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val priority: Int = 0, // 0 = Normal, 1 = Medium, 2 = High
    val dueDateEpochDay: Long? = null,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val colorTag: String = "DEFAULT",
    val isPinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "shopping_items")
data class ShoppingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val quantity: String = "1",
    val category: String = "General",
    val estimatedPrice: Double = 0.0,
    val isChecked: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val category: String = "GENERAL", // GENERAL, MEDICATION, WATER, WARRANTY, SUBSCRIPTION, DOCUMENT, BILL
    val triggerAtMillis: Long,
    val recurrence: String = "NONE", // NONE, DAILY, WEEKLY, MONTHLY, YEARLY, INTERVAL_HOURS
    val intervalHours: Int = 2,
    val metadataText: String = "",
    val isEnabled: Boolean = true,
    val lastCompletedEpochDay: Long? = null
)

@Entity(tableName = "important_dates")
data class ImportantDateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: String = "BIRTHDAY", // BIRTHDAY, ANNIVERSARY, MILESTONE
    val year: Int? = null,
    val month: Int, // 1..12
    val dayOfMonth: Int, // 1..31
    val notes: String = "",
    val notifyOnDay: Boolean = true
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetPerWeek: Int = 7,
    val historyEpochDaysCsv: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String = "CASH", // CASH, BANK, CARD, SAVINGS
    val balance: Double = 0.0,
    val currencySymbol: String = "$"
)

@Entity(tableName = "expense_categories")
data class ExpenseCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String = "EXPENSE", // EXPENSE, INCOME
    val iconKey: String = "CATEGORY",
    val colorIndex: Int = 0,
    val monthlyBudget: Double = 0.0
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val walletId: Long,
    val categoryId: Long,
    val type: String = "EXPENSE", // EXPENSE, INCOME
    val amount: Double,
    val note: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
    val isRecurring: Boolean = false
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetAmount: Double,
    val savedAmount: Double = 0.0,
    val targetEpochDay: Long? = null
)

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rawValue: String,
    val formatLabel: String,
    val typeLabel: String,
    val timestampMillis: Long = System.currentTimeMillis()
)
