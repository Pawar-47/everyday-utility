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
import com.example.MainActivity
import com.example.R
import com.example.data.local.EverydayDatabase
import com.example.data.local.ReminderEntity
import com.example.data.preferences.AppPreferences
import com.example.domain.IslamicCalculations
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

object NotificationChannels {
    const val CHANNEL_REMINDERS = "everyday_reminders"
    const val CHANNEL_PRAYERS = "everyday_prayers"
    const val CHANNEL_TIMERS = "everyday_timers"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val reminders = NotificationChannel(
                CHANNEL_REMINDERS,
                "Reminders & Care",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Personal tasks, medication, water, bills, and expiry reminders"
            }
            val prayers = NotificationChannel(
                CHANNEL_PRAYERS,
                "Prayer Times & Azan",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily Fajr, Dhuhr, Asr, Maghrib, and Isha prayer alerts"
            }
            val timers = NotificationChannel(
                CHANNEL_TIMERS,
                "Timers & Pomodoro",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Countdown timer and focus session alerts"
            }
            nm.createNotificationChannels(listOf(reminders, prayers, timers))
        }
    }
}

object AlarmScheduler {
    private const val ACTION_REMINDER = "com.example.ACTION_REMINDER"
    private const val ACTION_PRAYER = "com.example.ACTION_PRAYER"
    private const val EXTRA_REMINDER_ID = "extra_reminder_id"
    private const val EXTRA_TITLE = "extra_title"
    private const val EXTRA_BODY = "extra_body"
    private const val EXTRA_CHANNEL = "extra_channel"

    fun scheduleReminder(context: Context, reminder: ReminderEntity) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_REMINDER
            putExtra(EXTRA_REMINDER_ID, reminder.id)
            putExtra(EXTRA_TITLE, reminder.title)
            putExtra(EXTRA_BODY, buildString {
                if (reminder.metadataText.isNotBlank()) append(reminder.metadataText).append(" • ")
                append(reminder.notes.ifBlank { "Scheduled reminder" })
            })
            putExtra(EXTRA_CHANNEL, NotificationChannels.CHANNEL_REMINDERS)
        }
        val requestCode = (10000 + reminder.id).toInt()
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!reminder.isEnabled) {
            am.cancel(pi)
            return
        }

        val triggerAt = computeNextTriggerMillis(reminder)
        scheduleExactOrInexact(am, triggerAt, pi)
    }

    fun cancelReminder(context: Context, reminderId: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            (10000 + reminderId).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
    }

    fun schedulePrayerAlerts(context: Context, enabled: Boolean, timesMillis: List<Pair<String, Long>>) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val prayerIds = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
        prayerIds.forEachIndexed { idx, name ->
            val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                action = ACTION_PRAYER
                putExtra(EXTRA_REMINDER_ID, -(idx + 1L))
                putExtra(EXTRA_TITLE, "$name Prayer Time")
                putExtra(EXTRA_BODY, "It is time for $name prayer.")
                putExtra(EXTRA_CHANNEL, NotificationChannels.CHANNEL_PRAYERS)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                900 + idx,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.cancel(pi)
            if (enabled) {
                val match = timesMillis.firstOrNull { it.first == name }
                if (match != null && match.second > System.currentTimeMillis()) {
                    scheduleExactOrInexact(am, match.second, pi)
                }
            }
        }
    }

    fun computeNextTriggerMillis(reminder: ReminderEntity, now: Long = System.currentTimeMillis()): Long {
        var next = reminder.triggerAtMillis
        if (next > now) return next
        val cal = Calendar.getInstance().apply { timeInMillis = next }
        while (cal.timeInMillis <= now) {
            when (reminder.recurrence) {
                "DAILY" -> cal.add(Calendar.DAY_OF_YEAR, 1)
                "WEEKLY" -> cal.add(Calendar.WEEK_OF_YEAR, 1)
                "MONTHLY" -> cal.add(Calendar.MONTH, 1)
                "YEARLY" -> cal.add(Calendar.YEAR, 1)
                "INTERVAL_HOURS" -> cal.add(Calendar.HOUR_OF_DAY, reminder.intervalHours.coerceAtLeast(1))
                else -> return reminder.triggerAtMillis
            }
        }
        return cal.timeInMillis
    }

    private fun scheduleExactOrInexact(am: AlarmManager, triggerAt: Long, pi: PendingIntent) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
        if (canExact) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }
}

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        NotificationChannels.ensureChannels(context)
        val reminderId = intent.getLongExtra("extra_reminder_id", 0L)
        val title = intent.getStringExtra("extra_title") ?: "Everyday Reminder"
        val body = intent.getStringExtra("extra_body") ?: "Scheduled alert"
        val channel = intent.getStringExtra("extra_channel") ?: NotificationChannels.CHANNEL_REMINDERS

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            reminderId.toInt(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(reminderId.toInt().let { if (it == 0) 777 else it }, notification)

        // Reschedule recurring reminders
        if (reminderId > 0L) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = EverydayDatabase.getInstance(context)
                    val item = db.reminderDao().getById(reminderId)
                    if (item != null && item.isEnabled) {
                        if (item.recurrence == "NONE") {
                            db.reminderDao().update(item.copy(isEnabled = false))
                        } else {
                            val nextTime = AlarmScheduler.computeNextTriggerMillis(
                                item,
                                System.currentTimeMillis() + 1000L
                            )
                            val updated = item.copy(triggerAtMillis = nextTime)
                            db.reminderDao().update(updated)
                            AlarmScheduler.scheduleReminder(context, updated)
                        }
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                NotificationChannels.ensureChannels(context)
                val db = EverydayDatabase.getInstance(context)
                val enabled = db.reminderDao().getEnabledOnce()
                enabled.forEach { reminder ->
                    if (reminder.recurrence != "NONE" || reminder.triggerAtMillis > System.currentTimeMillis()) {
                        AlarmScheduler.scheduleReminder(context, reminder)
                    }
                }
                val prefs = AppPreferences(context).preferencesFlow.first()
                if (prefs.prayerNotificationsEnabled) {
                    val schedule = IslamicCalculations.calculateTodayPrayerMillis(prefs)
                    AlarmScheduler.schedulePrayerAlerts(context, true, schedule)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
