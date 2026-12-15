package com.example.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.EverydayApp
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupSummary
import com.example.data.preferences.UserPreferencesState
import com.example.domain.IslamicCalculations
import com.example.domain.PrayerCalcMethod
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
        prefs.preferencesFlow
    ) { tasks, reminders, p ->
        val todayEpoch = LocalDate.now().toEpochDay()
        val waterToday = if (p.waterTodayEpochDay == todayEpoch) p.waterTodayMl else 0

        val zone = runCatching { ZoneId.of(p.prayerTimeZoneId) }.getOrElse { ZoneId.systemDefault() }
        val nowTime = LocalTime.now(zone)
        val today = LocalDate.now(zone)
        val method = PrayerCalcMethod.entries.firstOrNull { it.id == p.prayerMethodId } ?: PrayerCalcMethod.MWL
        val schedule = IslamicCalculations.calculatePrayerTimes(
            date = today,
            latitude = p.prayerLatitude,
            longitude = p.prayerLongitude,
            timeZoneId = zone.id,
            method = method,
            asrHanafi = p.prayerAsrHanafi
        )
        val list = listOf(
            "Fajr" to schedule.fajr,
            "Dhuhr" to schedule.dhuhr,
            "Asr" to schedule.asr,
            "Maghrib" to schedule.maghrib,
            "Isha" to schedule.isha
        )
        val next = list.firstOrNull { it.second.isAfter(nowTime) } ?: ("Fajr" to schedule.fajr)
        val fmt = DateTimeFormatter.ofPattern("h:mm a")
        val hijri = IslamicCalculations.gregorianToHijri(today)

        DailyOverviewUi(
            openTasksCount = tasks.count { !it.isCompleted },
            activeRemindersCount = reminders.count { it.isEnabled },
            waterMl = waterToday,
            waterGoalMl = p.waterGoalMl,
            nextPrayerLabel = next.first,
            nextPrayerTime = next.second.format(fmt),
            hijriLabel = hijri.formatted
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DailyOverviewUi())

    private val _backupStatus = MutableStateFlow<String?>(null)
    val backupStatus: StateFlow<String?> = _backupStatus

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
        viewModelScope.launch {
            val res = BackupManager.restoreJson(db, json)
            res.onSuccess { summary: BackupSummary ->
                // Reschedule active reminders after restore
                db.reminderDao().getEnabledOnce().forEach {
                    AlarmScheduler.scheduleReminder(app, it)
                }
                _backupStatus.value =
                    "Restored ${summary.tasks} tasks, ${summary.notes} notes, ${summary.reminders} reminders, ${summary.transactions} transactions."
            }.onFailure { err ->
                _backupStatus.value = "Restore failed: ${err.message ?: "Invalid file"}"
            }
        }
    }

    fun clearBackupStatus() {
        _backupStatus.value = null
    }

    fun setBackupStatus(msg: String) {
        _backupStatus.value = msg
    }
}
