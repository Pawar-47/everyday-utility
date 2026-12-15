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
        if (amount <= 0.0) return
        viewModelScope.launch {
            db.withTransaction {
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
                val wallet = dao.getWalletById(walletId)
                if (wallet != null) {
                    val delta = if (type == "INCOME") amount else -amount
                    dao.updateWallet(wallet.copy(balance = wallet.balance + delta))
                }
            }
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            db.withTransaction {
                dao.deleteTransaction(tx)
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
        if (amount <= 0) return
        viewModelScope.launch {
            db.withTransaction {
                dao.updateSavingsGoal(goal.copy(savedAmount = goal.savedAmount + amount))
                if (walletId != null) {
                    val wallet = dao.getWalletById(walletId)
                    if (wallet != null) {
                        dao.updateWallet(wallet.copy(balance = wallet.balance - amount))
                    }
                }
            }
        }
    }

    fun deleteSavingsGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch { dao.deleteSavingsGoal(goal) }
    }

    fun addBillReminder(title: String, amountText: String, dueMillis: Long, recurrence: String) {
        if (title.isBlank()) return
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
        val amt = bill.metadataText.replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0
        viewModelScope.launch {
            if (amt > 0 && walletId != null && categoryId != null) {
                addTransaction(walletId, categoryId, "EXPENSE", amt, "Paid: ${bill.title}", bill.recurrence != "NONE")
            }
            if (bill.recurrence == "NONE") {
                val updated = bill.copy(isEnabled = false)
                db.reminderDao().update(updated)
                AlarmScheduler.cancelReminder(app, bill.id)
            } else {
                val next = AlarmScheduler.computeNextTriggerMillis(bill, bill.triggerAtMillis + 86_400_000L)
                val updated = bill.copy(triggerAtMillis = next)
                db.reminderDao().update(updated)
                AlarmScheduler.scheduleReminder(app, updated)
            }
        }
    }

    fun deleteBill(bill: ReminderEntity) {
        viewModelScope.launch {
            AlarmScheduler.cancelReminder(app, bill.id)
            db.reminderDao().delete(bill)
        }
    }
}
