package com.example

import android.app.Application
import com.example.data.local.EverydayDatabase
import com.example.data.preferences.AppPreferences
import com.example.system.NotificationChannels
import com.example.system.AlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class EverydayApp : Application() {
    val database: EverydayDatabase by lazy { EverydayDatabase.getInstance(this) }
    val preferences: AppPreferences by lazy { AppPreferences(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensureChannels(this)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            AlarmScheduler.restoreReminderAlarms(this@EverydayApp, database)
            preferences.preferencesFlow.map {
                // Changes unrelated to prayer (such as favorites or water intake) should not re-arm alarms.
                listOf(it.prayerNotificationsEnabled, it.prayerLatitude, it.prayerLongitude,
                    it.prayerTimeZoneId, it.prayerMethodId, it.prayerAsrHanafi, it.prayerHighLatRule,
                    it.prayerFajrOffset, it.prayerDhuhrOffset, it.prayerAsrOffset, it.prayerMaghribOffset, it.prayerIshaOffset) to it
            }.distinctUntilChanged { old, new -> old.first == new.first }.collect { (_, prefs) ->
                AlarmScheduler.schedulePrayerAlerts(this@EverydayApp, prefs)
            }
        }
    }
}
