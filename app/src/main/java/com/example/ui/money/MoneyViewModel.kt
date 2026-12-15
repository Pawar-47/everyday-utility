package com.example.ui.money

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.EverydayApp
import com.example.data.local.ExpenseCategoryEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.WalletEntity
import com.example.system.AlarmScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MoneyViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as EverydayApp
    private val db = app.database
    private val dao = db.moneyDao()

    val wallets: StateFlow<List<WalletEntity>> = dao.observeWallets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<ExpenseCategoryEntity>> = dao.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = dao.observeTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savingsGoals: StateFlow<List<SavingsGoalEntity>> = dao.observeSavingsGoals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val billReminders: StateFlow<List<ReminderEntity>> = db.reminderDao().observeAll()
        .map { list -> list.filter { it.category == "BILL" } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addTransaction(
        walletId: Long,
        categoryId: Long,
        type: String,
        amount: Double,
        note: String,
        isRecurring: Boolean
    ) {
        if (!amount.isFinite() || amount <= 0.0 || type !in setOf("EXPENSE", "INCOME")) return
        viewModelScope.launch {
            db.withTransaction {
                val wallet = dao.getWalletById(walletId) ?: return@withTransaction
                if (dao.getCategoryById(categoryId)?.type != type) return@withTransaction
                val delta = if (type == "INCOME") amount else -amount
                if (!(wallet.balance + delta).isFinite()) return@withTransaction
                dao.insertTransaction(
                    TransactionEntity(
                        walletId = walletId,
                        categoryId = categoryId,
                        type = type,
                        amount = amount,
                        note = note.trim(),
                        isRecurring = isRecurring
                    )
                )
                dao.updateWallet(wallet.copy(balance = wallet.balance + delta))
            }
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            db.withTransaction {
                if (dao.deleteTransaction(tx) == 0) return@withTransaction
                val wallet = dao.getWalletById(tx.walletId)
                if (wallet != null) {
                    val reverseDelta = if (tx.type == "INCOME") -tx.amount else tx.amount
                    dao.updateWallet(wallet.copy(balance = wallet.balance + reverseDelta))
                }
            }
        }
    }

    fun addWallet(name: String, type: String, initialBalance: Double, currencySymbol: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            dao.insertWallet(
                WalletEntity(
                    name = name.trim(),
                    type = type,
                    balance = initialBalance,
                    currencySymbol = currencySymbol
                )
            )
        }
    }

    fun addCategory(name: String, type: String, monthlyBudget: Double, colorIndex: Int) {
        if (name.isBlank()) return
        viewModelScope.launch {
            dao.insertCategory(
                ExpenseCategoryEntity(
                    name = name.trim(),
                    type = type,
                    colorIndex = colorIndex,
                    monthlyBudget = monthlyBudget.coerceAtLeast(0.0)
                )
            )
        }
    }

    fun updateCategoryBudget(category: ExpenseCategoryEntity, budget: Double) {
        viewModelScope.launch {
            dao.updateCategory(category.copy(monthlyBudget = budget.coerceAtLeast(0.0)))
        }
    }

    fun addSavingsGoal(name: String, target: Double) {
        if (name.isBlank() || target <= 0) return
        viewModelScope.launch {
            dao.insertSavingsGoal(SavingsGoalEntity(name = name.trim(), targetAmount = target))
        }
    }

    fun contributeToGoal(goal: SavingsGoalEntity, amount: Double, walletId: Long?) {
        if (!amount.isFinite() || amount <= 0) return
        viewModelScope.launch {
            db.withTransaction {
                val current = dao.getSavingsGoalById(goal.id) ?: return@withTransaction
                val wallet = if (walletId != null) dao.getWalletById(walletId) ?: return@withTransaction else null
                val saved = current.savedAmount + amount
                if (!saved.isFinite() || (wallet != null && !(wallet.balance - amount).isFinite())) return@withTransaction
                dao.updateSavingsGoal(current.copy(savedAmount = saved))
                if (wallet != null) dao.updateWallet(wallet.copy(balance = wallet.balance - amount))
            }
        }
    }

    fun deleteSavingsGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch { dao.deleteSavingsGoal(goal) }
    }

    fun addBillReminder(title: String, amountText: String, dueMillis: Long, recurrence: String) {
        if (title.isBlank() || dueMillis <= System.currentTimeMillis()) return
        viewModelScope.launch {
            val rem = ReminderEntity(
                title = title.trim(),
                notes = "Bill due",
                category = "BILL",
                triggerAtMillis = dueMillis,
                recurrence = recurrence,
                metadataText = amountText.trim(),
                isEnabled = true
            )
            val id = db.reminderDao().insert(rem)
            AlarmScheduler.scheduleReminder(app, rem.copy(id = id))
        }
    }

    fun markBillPaid(bill: ReminderEntity, walletId: Long?, categoryId: Long?) {
        val amt = bill.metadataText.trim().toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }
        viewModelScope.launch {
            val reminderDao = db.reminderDao()
            val updated = db.withTransaction {
                // Use the displayed occurrence as an idempotency check against a second tap.
                val current = reminderDao.getById(bill.id) ?: return@withTransaction null
                if (!current.isEnabled || current.triggerAtMillis != bill.triggerAtMillis) return@withTransaction null
                val wallet = walletId?.let { dao.getWalletById(it) }
                val category = categoryId?.let { dao.getCategoryById(it) }
                if (amt != null && (wallet == null || category?.type != "EXPENSE")) return@withTransaction null
                if (amt != null && wallet != null && category != null) {
                    val balance = wallet.balance - amt
                    if (!balance.isFinite()) return@withTransaction null
                    dao.insertTransaction(TransactionEntity(walletId = wallet.id, categoryId = category.id,
                        type = "EXPENSE", amount = amt, note = "Paid: ${current.title}"))
                    dao.updateWallet(wallet.copy(balance = balance))
                }
                val next = AlarmScheduler.computeNextTriggerMillis(current,
                    maxOf(current.triggerAtMillis, System.currentTimeMillis()))
                val replacement = if (next == null) current.copy(isEnabled = false) else current.copy(triggerAtMillis = next)
                reminderDao.update(replacement)
                replacement
            } ?: return@launch
            AlarmScheduler.scheduleReminder(app, updated)
        }
    }

    fun deleteBill(bill: ReminderEntity) {
        viewModelScope.launch {
            AlarmScheduler.cancelReminder(app, bill.id)
            db.reminderDao().delete(bill)
        }
    }
}
