package com.example.ui.weeklyreview

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.EverydayApp
import com.example.data.local.ExpenseCategoryEntity
import com.example.data.local.HabitEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TransactionEntity
import com.example.data.preferences.UserPreferencesState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class WeeklyReviewData(
    val tasks: List<TaskEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val reminders: List<ReminderEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val categories: List<ExpenseCategoryEntity> = emptyList(),
    val prefs: UserPreferencesState = UserPreferencesState()
)

class WeeklyReviewViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as EverydayApp
    private val db = app.database

    val data: StateFlow<WeeklyReviewData> = combine(
        db.taskDao().observeAll(),
        db.habitDao().observeAll(),
        db.reminderDao().observeAll(),
        db.moneyDao().observeTransactions(),
        db.moneyDao().observeCategories()
    ) { tasks, habits, reminders, transactions, categories ->
        WeeklyReviewData(tasks, habits, reminders, transactions, categories)
    }.combine(app.preferences.preferencesFlow) { base, prefs ->
        base.copy(prefs = prefs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WeeklyReviewData())
}
