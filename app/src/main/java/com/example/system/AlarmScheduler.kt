package com.example.system

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.room.withTransaction
import com.example.MainActivity
import com.example.R
import com.example.data.local.EverydayDatabase
import com.example.data.local.ReminderEntity
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.UserPreferencesState
import com.example.domain.IslamicCalculations
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

object NotificationChannels {
    const val CHANNEL_REMINDERS = "everyday_reminders"
    const val CHANNEL_PRAYERS = "everyday_prayers"
    const val CHANNEL_TIMERS = "everyday_timers"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannels(listOf(
                NotificationChannel(CHANNEL_REMINDERS, "Reminders & Care", NotificationManager.IMPORTANCE_HIGH),
                NotificationChannel(CHANNEL_PRAYERS, "Prayer Times", NotificationManager.IMPORTANCE_HIGH),
                NotificationChannel(CHANNEL_TIMERS, "Timers & Pomodoro", NotificationManager.IMPORTANCE_DEFAULT)
            ))
        }
    }
}

object AlarmScheduler {
    internal const val ACTION_REMINDER = "com.example.ACTION_REMINDER"
    internal const val ACTION_PRAYER = "com.example.ACTION_PRAYER"
    internal const val EXTRA_ID = "extra_reminder_id"
    internal const val EXTRA_SCHEDULED_AT = "scheduled_at"
    internal val prayerNames = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")

    fun scheduleReminder(context: Context, reminder: ReminderEntity) {
        val next = if (reminder.isEnabled) computeNextTriggerMillis(reminder) else null
        if (next == null) {
            cancelReminder(context, reminder.id)
            return
        }
        val intent = alarmIntent(context, ACTION_REMINDER, reminder.id).putExtra(EXTRA_SCHEDULED_AT, next)
        setAlarm(context, (10000 + reminder.id).toInt(), intent, next)
    }

    fun cancelReminder(context: Context, reminderId: Long) {
        val pi = PendingIntent.getBroadcast(context, (10000 + reminderId).toInt(),
            alarmIntent(context, ACTION_REMINDER, reminderId), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        pi?.let { context.getSystemService(AlarmManager::class.java).cancel(it) }
    }

    fun schedulePrayerAlerts(context: Context, prefs: UserPreferencesState, onlyPrayer: String? = null) {
        val occurrences = if (prefs.prayerNotificationsEnabled) IslamicCalculations.nextPrayerOccurrences(prefs) else emptyList()
        prayerNames.forEachIndexed { i, name ->
            if (onlyPrayer == null || name == onlyPrayer) {
                val intent = alarmIntent(context, ACTION_PRAYER, -(i + 1L))
                val whenMillis = occurrences.firstOrNull { it.name == name }?.time?.toInstant()?.toEpochMilli()
                if (whenMillis != null) {
                    setAlarm(context, 900 + i, intent.putExtra(EXTRA_SCHEDULED_AT, whenMillis), whenMillis)
                } else {
                    PendingIntent.getBroadcast(context, 900 + i, intent,
                        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)?.let {
                        context.getSystemService(AlarmManager::class.java).cancel(it)
                    }
                }
            }
        }
    }

    suspend fun restoreReminderAlarms(context: Context, db: EverydayDatabase) {
        val now = System.currentTimeMillis()
        db.reminderDao().getEnabledOnce().forEach { reminder ->
            if (computeNextTriggerMillis(reminder, now) == null && reminder.category != "BILL") {
                db.reminderDao().update(reminder.copy(isEnabled = false))
                cancelReminder(context, reminder.id)
            } else {
                scheduleReminder(context, reminder)
            }
        }
    }

    // Calendar recurrences keep the original wall time and day of month when a month is shorter.
    fun computeNextTriggerMillis(reminder: ReminderEntity, now: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()): Long? {
        val start = reminder.triggerAtMillis
        if (start > now) return start
        if (reminder.recurrence == "INTERVAL_HOURS") {
            val interval = reminder.intervalHours.coerceIn(1, 24) * 3_600_000L
            return start + ((now - start) / interval + 1) * interval
        }
        val anchor = Instant.ofEpochMilli(start).atZone(zone).toLocalDateTime()
        val after = Instant.ofEpochMilli(now).atZone(zone).toLocalDateTime()
        val unit = when (reminder.recurrence) {
            "DAILY" -> ChronoUnit.DAYS
            "WEEKLY" -> ChronoUnit.WEEKS
            "MONTHLY" -> ChronoUnit.MONTHS
            "YEARLY" -> ChronoUnit.YEARS
            else -> return null
        }
        var steps = unit.between(anchor, after).coerceAtLeast(0L)
        while (true) {
            val candidate = anchor.plus(steps++, unit).atZone(zone).toInstant().toEpochMilli()
            if (candidate > now) return candidate
        }
    }

    private fun alarmIntent(context: Context, action: String, id: Long) =
        Intent(context, ReminderAlarmReceiver::class.java).setAction(action).putExtra(EXTRA_ID, id)

    private fun setAlarm(context: Context, requestCode: Int, intent: Intent, whenMillis: Long) {
        val pi = PendingIntent.getBroadcast(context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val am = context.getSystemService(AlarmManager::class.java)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
            try {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMillis, pi)
                return
            } catch (_: SecurityException) {
                // Access may have been revoked after the check.
            }
        }
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMillis, pi)
    }
}

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(AlarmScheduler.EXTRA_ID, 0)
        val scheduledAt = intent.getLongExtra(AlarmScheduler.EXTRA_SCHEDULED_AT, 0)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    AlarmScheduler.ACTION_PRAYER -> {
                        val name = AlarmScheduler.prayerNames.getOrNull((-id - 1).toInt()) ?: return@launch
                        val prefs = AppPreferences(context).preferencesFlow.first()
                        if (!prefs.prayerNotificationsEnabled) return@launch
                        if (scheduledAt == 0L || IslamicCalculations.nextPrayerOccurrences(prefs, Instant.ofEpochMilli(scheduledAt - 1))
                                .any { it.name == name && it.time.toInstant().toEpochMilli() == scheduledAt }) {
                            post(context, id, NotificationChannels.CHANNEL_PRAYERS, "$name Prayer Time", "It is time for $name prayer.")
                        }
                        AlarmScheduler.schedulePrayerAlerts(context, prefs, onlyPrayer = name)
                    }
                    AlarmScheduler.ACTION_REMINDER -> {
                        val db = EverydayDatabase.getInstance(context)
                        db.withTransaction {
                            val dao = db.reminderDao()
                            val reminder = dao.getById(id) ?: return@withTransaction
                            val due = if (scheduledAt == 0L) reminder.triggerAtMillis else scheduledAt
                            if (!reminder.isEnabled || due > System.currentTimeMillis() ||
                                AlarmScheduler.computeNextTriggerMillis(reminder, due - 1) != due) return@withTransaction
                            val body = listOf(reminder.metadataText, reminder.notes.ifBlank { "Scheduled reminder" })
                                .filter { it.isNotBlank() }.joinToString(" • ")
                            post(context, id, NotificationChannels.CHANNEL_REMINDERS, reminder.title, body)
                            if (reminder.recurrence != "NONE") {
                                AlarmScheduler.scheduleReminder(context, reminder)
                            } else if (reminder.category != "BILL") {
                                dao.update(reminder.copy(isEnabled = false))
                            }
                        }
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    private fun post(context: Context, id: Long, channel: String, title: String, body: String) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        NotificationChannels.ensureChannels(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val content = PendingIntent.getActivity(context, id.toInt(), launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(content)
            .build()
        try {
            context.getSystemService(NotificationManager::class.java).notify(id.toInt(), notification)
        } catch (_: SecurityException) {
            // Notification permission changed while the alarm was being delivered.
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                AlarmScheduler.restoreReminderAlarms(context, EverydayDatabase.getInstance(context))
                AlarmScheduler.schedulePrayerAlerts(context, AppPreferences(context).preferencesFlow.first())
            } finally {
                pending.finish()
            }
        }
    }
}
