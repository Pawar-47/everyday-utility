package com.example.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.EverydayApp
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupSummary
import com.example.data.preferences.UserPreferencesState
import com.example.domain.IslamicCalculations
import com.example.system.AlarmScheduler
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class DailyOverviewUi(
    val openTasksCount: Int = 0,
    val completedTasksCount: Int = 0,
    val activeRemindersCount: Int = 0,
    val waterMl: Int = 0,
    val waterGoalMl: Int = 2000,
    val nextPrayerLabel: String = "",
    val nextPrayerTime: String = "",
    val hijriLabel: String = ""
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as EverydayApp
    private val db = app.database
    private val prefs = app.preferences

    val preferences: StateFlow<UserPreferencesState> = prefs.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferencesState())

    val dailyOverview: StateFlow<DailyOverviewUi> = combine(
        db.taskDao().observeAll(),
        db.reminderDao().observeAll(),
        prefs.preferencesFlow,
        kotlinx.coroutines.flow.flow {
            while (true) {
                emit(java.time.Instant.now())
                kotlinx.coroutines.delay(30_000L)
            }
        }
    ) { tasks, reminders, p, now ->
        val todayEpoch = now.atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
        val waterToday = if (p.waterTodayEpochDay == todayEpoch) p.waterTodayMl else 0
        val zone = runCatching { ZoneId.of(p.prayerTimeZoneId) }.getOrElse { ZoneId.systemDefault() }
        val today = now.atZone(zone).toLocalDate()
        val next = IslamicCalculations.nextPrayerOccurrences(p, now).firstOrNull()
        val fmt = DateTimeFormatter.ofPattern("h:mm a")
        val hijri = IslamicCalculations.gregorianToHijri(today)

        DailyOverviewUi(
            openTasksCount = tasks.count { !it.isCompleted },
            completedTasksCount = tasks.count { it.isCompleted },
            activeRemindersCount = reminders.count { it.isEnabled },
            waterMl = waterToday,
            waterGoalMl = p.waterGoalMl,
            nextPrayerLabel = next?.name.orEmpty(),
            nextPrayerTime = next?.time?.format(fmt).orEmpty(),
            hijriLabel = hijri.formatted
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DailyOverviewUi())

    private val _backupStatus = MutableStateFlow<String?>(null)
    val backupStatus: StateFlow<String?> = _backupStatus

    private val _backupInProgress = MutableStateFlow(false)
    val backupInProgress: StateFlow<Boolean> = _backupInProgress

    private val _backupError = MutableStateFlow(false)
    val backupError: StateFlow<Boolean> = _backupError

    fun toggleFavorite(appletId: String) {
        viewModelScope.launch { prefs.toggleFavorite(appletId) }
    }

    fun recordRecent(appletId: String) {
        viewModelScope.launch { prefs.recordRecent(appletId) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { prefs.setDynamicColor(enabled) }
    }

    fun setCurrencySymbol(symbol: String) {
        viewModelScope.launch { prefs.setCurrencySymbol(symbol) }
    }

    suspend fun generateBackupJson(): String = BackupManager.exportJson(db)

    fun restoreFromJson(json: String) {
        if (_backupInProgress.value) return
        _backupInProgress.value = true
        _backupError.value = false
        _backupStatus.value = "Restoring backup… your current data is untouched until validation completes."
        viewModelScope.launch {
            val oldIds = db.reminderDao().getAllOnce().map { it.id }
            val res = BackupManager.restoreJson(db, json)
            res.onSuccess { summary: BackupSummary ->
                oldIds.forEach { AlarmScheduler.cancelReminder(app, it) }
                AlarmScheduler.restoreReminderAlarms(app, db)
                _backupStatus.value =
                    "Restored ${summary.tasks} tasks, ${summary.notes} notes, ${summary.reminders} reminders, ${summary.transactions} transactions."
                _backupError.value = false
            }.onFailure { err ->
                _backupError.value = true
                _backupStatus.value = "Restore failed: ${err.message ?: "Invalid file"}. Your existing data was not changed."
            }
            _backupInProgress.value = false
        }
    }

    fun clearBackupStatus() {
        _backupStatus.value = null
        _backupError.value = false
    }

    fun setBackupStatus(msg: String, isError: Boolean = false) {
        _backupStatus.value = msg
        _backupError.value = isError
    }
}
