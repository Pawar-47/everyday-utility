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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun clearMessage() { _message.value = null }

    fun notify(msg: String) { _message.value = msg }

    /** Last deleted transaction + the wallet balance before deletion, for one-tap undo. */
    data class UndoEntry(val tx: TransactionEntity, val walletBefore: WalletEntity)

    private var lastUndo: UndoEntry? = null
    private var undoJob: Job? = null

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
            val error = db.withTransaction {
                val wallet = dao.getWalletById(walletId) ?: return@withTransaction "Wallet no longer exists."
                if (dao.getCategoryById(categoryId)?.type != type) return@withTransaction "Category does not match this transaction type."
                val delta = if (type == "INCOME") amount else -amount
                if (!(wallet.balance + delta).isFinite()) return@withTransaction "Resulting balance is not a valid number."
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
                null
            }
            if (error != null) {
                _message.value = "Could not save transaction: $error"
            }
        }
    }

    /**
     * Edits an existing transaction, keeping wallet balances consistent: the original
     * amount is reversed and the edited amount applied inside one database transaction.
     */
    fun updateTransaction(
        original: TransactionEntity,
        walletId: Long,
        categoryId: Long,
        type: String,
        amount: Double,
        note: String,
        isRecurring: Boolean,
        timestampMillis: Long
    ) {
        if (!amount.isFinite() || amount <= 0.0 || type !in setOf("EXPENSE", "INCOME")) return
        viewModelScope.launch {
            val error = db.withTransaction {
                val category = dao.getCategoryById(categoryId) ?: return@withTransaction "Category no longer exists."
                if (category.type != type) return@withTransaction "Category does not match this transaction type."
                val oldWallet = dao.getWalletById(original.walletId)
                val newWallet = if (walletId == original.walletId) oldWallet
                else dao.getWalletById(walletId) ?: return@withTransaction "Wallet no longer exists."
                if (newWallet == null) return@withTransaction "Wallet no longer exists."

                val reverse = if (original.type == "INCOME") -original.amount else original.amount
                val apply = if (type == "INCOME") amount else -amount
                val sameWallet = oldWallet != null && oldWallet.id == newWallet.id
                val targetBalance = newWallet.balance + apply + if (sameWallet) reverse else 0.0
                if (!targetBalance.isFinite()) return@withTransaction "Resulting balance is not a valid number."
                val oldBalance = if (oldWallet != null && !sameWallet) oldWallet.balance + reverse else null
                if (oldBalance != null && !oldBalance.isFinite()) return@withTransaction "Resulting balance is not a valid number."

                if (dao.deleteTransaction(original) == 0) return@withTransaction "Transaction no longer exists."
                dao.insertTransaction(
                    TransactionEntity(
                        walletId = walletId,
                        categoryId = categoryId,
                        type = type,
                        amount = amount,
                        note = note.trim(),
                        timestampMillis = timestampMillis,
                        isRecurring = isRecurring
                    )
                )
                if (oldWallet != null && !sameWallet && oldBalance != null) {
                    dao.updateWallet(oldWallet.copy(balance = oldBalance))
                }
                dao.updateWallet(newWallet.copy(balance = targetBalance))
                null
            }
            _message.value = error?.let { "Could not update transaction: $it" } ?: "Transaction updated."
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {        viewModelScope.launch {
            val entry = db.withTransaction {
                if (dao.deleteTransaction(tx) == 0) return@withTransaction null
                val wallet = dao.getWalletById(tx.walletId)
                if (wallet != null) {
                    val reverseDelta = if (tx.type == "INCOME") -tx.amount else tx.amount
                    dao.updateWallet(wallet.copy(balance = wallet.balance + reverseDelta))
                }
                wallet?.let { UndoEntry(tx, it) }
            }
            entry?.let {
                lastUndo = it
                undoJob?.cancel()
                undoJob = viewModelScope.launch {
                    kotlinx.coroutines.delay(6000)
                    lastUndo = null
                }
                _message.value = "Deleted ${if (tx.type == "INCOME") "income" else "expense"} of ${tx.amount}\u2014tap Undo to restore."
            } ?: run { _message.value = "Transaction already deleted." }
        }
    }

    fun undoLastDelete() {
        val entry = lastUndo ?: return
        lastUndo = null
        undoJob?.cancel()
        viewModelScope.launch {
            db.withTransaction {
                dao.insertTransaction(entry.tx.copy(id = entry.tx.id))
                dao.updateWallet(entry.walletBefore)
            }
            _message.value = "Restored transaction."
        }
    }

    fun addWallet(name: String, type: String, initialBalance: Double, currencySymbol: String) {
        if (name.isBlank()) return
        if (!initialBalance.isFinite()) {
            _message.value = "Could not create wallet: enter a valid opening balance."
            return
        }
        viewModelScope.launch {
            dao.insertWallet(
                WalletEntity(
                    name = name.trim(),
                    type = type,
                    balance = initialBalance,
                    currencySymbol = currencySymbol
                )
            )
            _message.value = "Wallet \"${name.trim()}\" created with opening balance $currencySymbol${"%.2f".format(initialBalance)}."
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
            _message.value = "Category \"${name.trim()}\" added."
        }
    }

    fun updateCategoryBudget(category: ExpenseCategoryEntity, budget: Double) {
        val clean = budget.coerceAtLeast(0.0)
        viewModelScope.launch {
            dao.updateCategory(category.copy(monthlyBudget = clean))
            _message.value = if (clean <= 0.0) "Monthly budget removed for ${category.name}."
            else "Monthly budget for ${category.name} set to ${String.format(java.util.Locale.US, "%.0f", clean)}."
        }
    }

    fun addSavingsGoal(name: String, target: Double) {
        if (name.isBlank() || !target.isFinite() || target <= 0) return
        viewModelScope.launch {
            dao.insertSavingsGoal(SavingsGoalEntity(name = name.trim(), targetAmount = target))
            _message.value = "Savings goal \"${name.trim()}\" created."
        }
    }

    fun contributeToGoal(goal: SavingsGoalEntity, amount: Double, walletId: Long?) {
        if (!amount.isFinite() || amount <= 0) return
        viewModelScope.launch {
            val result = db.withTransaction {
                val current = dao.getSavingsGoalById(goal.id) ?: return@withTransaction "Goal no longer exists."
                val wallet = if (walletId != null) dao.getWalletById(walletId) else null
                if (walletId != null && wallet == null) return@withTransaction "Selected wallet no longer exists."
                val saved = current.savedAmount + amount
                if (!saved.isFinite() || (wallet != null && !(wallet.balance - amount).isFinite())) {
                    return@withTransaction "Deposit would create an invalid balance."
                }
                dao.updateSavingsGoal(current.copy(savedAmount = saved))
                if (wallet != null) dao.updateWallet(wallet.copy(balance = wallet.balance - amount))
                null
            }
            if (result != null) {
                _message.value = "Could not add to goal: $result"
            } else {
                _message.value = "Added ${"%.2f".format(amount)} to ${goal.name}."
            }
        }
    }

    fun deleteSavingsGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch { dao.deleteSavingsGoal(goal) }
    }

    fun addBillReminder(title: String, amountText: String, dueMillis: Long, recurrence: String) {
        if (title.isBlank()) {
            _message.value = "Could not add bill: enter a bill name."
            return
        }
        if (dueMillis <= System.currentTimeMillis()) {
            _message.value = "Could not add bill: choose a due date and time in the future."
            return
        }
        val cleanAmount = amountText.trim().toDoubleOrNull()
        if (cleanAmount != null && (!cleanAmount.isFinite() || cleanAmount < 0)) {
            _message.value = "Could not add bill: amount must be a positive number."
            return
        }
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
            _message.value = "Bill reminder \"${title.trim()}\" scheduled."
        }
    }

    fun markBillPaid(bill: ReminderEntity, walletId: Long?, categoryId: Long?) {
        val amt = bill.metadataText.trim().toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }
        viewModelScope.launch {
            val reminderDao = db.reminderDao()
            val result = db.withTransaction {
                // Use the displayed occurrence as an idempotency check against a second tap.
                val current = reminderDao.getById(bill.id) ?: return@withTransaction ("Bill no longer exists." to null)
                if (!current.isEnabled || current.triggerAtMillis != bill.triggerAtMillis) {
                    return@withTransaction ("This bill was already marked paid." to null)
                }
                val wallet = walletId?.let { dao.getWalletById(it) }
                val category = categoryId?.let { dao.getCategoryById(it) }
                if (amt != null && (wallet == null || category?.type != "EXPENSE")) {
                    return@withTransaction ("Add a wallet and an expense category before marking this bill paid." to null)
                }
                if (amt != null && wallet != null && category != null) {
                    val balance = wallet.balance - amt
                    if (!balance.isFinite()) return@withTransaction ("Payment would create an invalid balance." to null)
                    dao.insertTransaction(TransactionEntity(walletId = wallet.id, categoryId = category.id,
                        type = "EXPENSE", amount = amt, note = "Paid: ${current.title}"))
                    dao.updateWallet(wallet.copy(balance = balance))
                }
                val next = AlarmScheduler.computeNextTriggerMillis(current,
                    maxOf(current.triggerAtMillis, System.currentTimeMillis()))
                val replacement = if (next == null) current.copy(isEnabled = false) else current.copy(triggerAtMillis = next)
                reminderDao.update(replacement)
                (null to replacement)
            }
            val (error, updated) = result
            if (error != null) {
                _message.value = error
            } else if (updated != null) {
                AlarmScheduler.scheduleReminder(app, updated)
                val suffix = if (amt != null) " and logged ${String.format(java.util.Locale.US, "%.2f", amt)} to your expenses" else ""
                _message.value = "Marked \"${bill.title}\" paid$suffix."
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
