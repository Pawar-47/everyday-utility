package com.example.ui.productivity

import android.app.Application
import android.media.RingtoneManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.EverydayApp
import com.example.data.local.HabitEntity
import com.example.data.local.ImportantDateEntity
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.ShoppingItemEntity
import com.example.data.local.TaskEntity
import com.example.system.AlarmScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class PomodoroPhase(val label: String, val defaultMinutes: Int) {
    FOCUS("Focus", 25),
    SHORT_BREAK("Short Break", 5),
    LONG_BREAK("Long Break", 15)
}

data class PomodoroUiState(
    val phase: PomodoroPhase = PomodoroPhase.FOCUS,
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val remainingSeconds: Int = 25 * 60,
    val totalSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val completedSessions: Int = 0
)

class ProductivityViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as EverydayApp
    private val db = app.database
    private val prefs = app.preferences

    val tasks: StateFlow<List<TaskEntity>> = db.taskDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<NoteEntity>> = db.noteDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shoppingItems: StateFlow<List<ShoppingItemEntity>> = db.shoppingDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = db.reminderDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val importantDates: StateFlow<List<ImportantDateEntity>> = db.importantDateDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val habits: StateFlow<List<HabitEntity>> = db.habitDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val waterStats: StateFlow<Pair<Int, Int>> = combine(prefs.preferencesFlow) { arr ->
        val p = arr[0]
        val today = LocalDate.now().toEpochDay()
        val consumed = if (p.waterTodayEpochDay == today) p.waterTodayMl else 0
        consumed to p.waterGoalMl
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0 to 2000)

    private val _pomodoro = MutableStateFlow(PomodoroUiState())
    val pomodoro: StateFlow<PomodoroUiState> = _pomodoro
    private var pomoJob: Job? = null
    private var pomoDeadline = 0L

    // --- Task deletion with one-tap undo ---
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private var lastUndo: (suspend () -> Unit)? = null
    private var undoJob: Job? = null

    fun clearMessage() { _message.value = null }

    private fun offerUndo(label: String, restore: suspend () -> Unit) {
        lastUndo = restore
        undoJob?.cancel()
        undoJob = viewModelScope.launch {
            delay(6000)
            lastUndo = null
        }
        _message.value = "Deleted $label \u2014 tap Undo to restore."
    }

    fun undoLastDelete() {
        val restore = lastUndo ?: return
        lastUndo = null
        undoJob?.cancel()
        viewModelScope.launch {
            runCatching { restore() }
                .onSuccess { _message.value = "Restored." }
                .onFailure { _message.value = "Could not restore: ${it.message ?: "unknown error"}." }
        }
    }

    // --- Tasks ---
    fun saveTask(title: String, notes: String, priority: Int, dueEpochDay: Long?, existing: TaskEntity? = null) {
        if (title.isBlank()) return
        viewModelScope.launch {
            if (existing == null) {
                db.taskDao().insert(TaskEntity(title = title.trim(), notes = notes.trim(), priority = priority, dueDateEpochDay = dueEpochDay))
            } else {
                db.taskDao().update(existing.copy(title = title.trim(), notes = notes.trim(), priority = priority, dueDateEpochDay = dueEpochDay))
            }
        }
    }

    fun toggleTask(task: TaskEntity) {
        viewModelScope.launch { db.taskDao().update(task.copy(isCompleted = !task.isCompleted)) }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            db.taskDao().delete(task)
            offerUndo("task \"${task.title}\"") { db.taskDao().insert(task) }
        }
    }

    fun clearCompletedTasks() {
        viewModelScope.launch {
            val cleared = db.taskDao().getAllOnce().filter { it.isCompleted }
            if (cleared.isEmpty()) return@launch
            db.taskDao().clearCompleted()
            val label = if (cleared.size == 1) "1 completed task" else "${cleared.size} completed tasks"
            offerUndo(label) { cleared.forEach { db.taskDao().insert(it) } }
        }
    }

    // --- Notes ---
    fun saveNote(title: String, content: String, colorTag: String, existing: NoteEntity? = null) {
        if (title.isBlank() && content.isBlank()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (existing == null) {
                db.noteDao().insert(NoteEntity(title = title.trim(), content = content.trim(), colorTag = colorTag, updatedAt = now))
            } else {
                db.noteDao().update(existing.copy(title = title.trim(), content = content.trim(), colorTag = colorTag, updatedAt = now))
            }
        }
    }

    fun togglePinNote(note: NoteEntity) {
        viewModelScope.launch { db.noteDao().update(note.copy(isPinned = !note.isPinned)) }
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch {
            db.noteDao().delete(note)
            val label = note.title.ifBlank { "untitled note" }
            offerUndo("note \"$label\"") { db.noteDao().insert(note) }
        }
    }

    // --- Shopping ---
    fun addShoppingItem(name: String, qty: String, category: String, price: Double) {
        if (name.isBlank()) return
        viewModelScope.launch {
            db.shoppingDao().insert(
                ShoppingItemEntity(
                    name = name.trim(),
                    quantity = qty.ifBlank { "1" },
                    category = category,
                    estimatedPrice = price.coerceAtLeast(0.0)
                )
            )
        }
    }

    fun toggleShoppingItem(item: ShoppingItemEntity) {
        viewModelScope.launch { db.shoppingDao().update(item.copy(isChecked = !item.isChecked)) }
    }

    fun deleteShoppingItem(item: ShoppingItemEntity) {
        viewModelScope.launch {
            db.shoppingDao().delete(item)
            offerUndo("item \"${item.name}\"") { db.shoppingDao().insert(item) }
        }
    }

    fun clearCheckedShopping() {
        viewModelScope.launch {
            val cleared = db.shoppingDao().getAllOnce().filter { it.isChecked }
            if (cleared.isEmpty()) return@launch
            db.shoppingDao().clearChecked()
            val label = if (cleared.size == 1) "1 checked item" else "${cleared.size} checked items"
            offerUndo(label) { cleared.forEach { db.shoppingDao().insert(it) } }
        }
    }

    // --- Reminders (General + Personal Care) ---
    fun saveReminder(
        title: String,
        notes: String,
        category: String,
        triggerAtMillis: Long,
        recurrence: String,
        intervalHours: Int = 2,
        metadataText: String = "",
        existing: ReminderEntity? = null
    ) {
        if (title.isBlank() || triggerAtMillis <= System.currentTimeMillis()) {
            _message.value = "Could not save reminder: enter a title and a time in the future."
            return
        }
        viewModelScope.launch {
            val entity = existing?.copy(
                title = title.trim(),
                notes = notes.trim(),
                category = category,
                triggerAtMillis = triggerAtMillis,
                recurrence = recurrence,
                intervalHours = intervalHours,
                metadataText = metadataText.trim()
            ) ?: ReminderEntity(
                title = title.trim(),
                notes = notes.trim(),
                category = category,
                triggerAtMillis = triggerAtMillis,
                recurrence = recurrence,
                intervalHours = intervalHours,
                metadataText = metadataText.trim()
            )
            val id = db.reminderDao().insert(entity)
            val saved = entity.copy(id = if (existing != null) existing.id else id)
            AlarmScheduler.scheduleReminder(app, saved)
        }
    }

    fun toggleReminderEnabled(reminder: ReminderEntity) {
        viewModelScope.launch {
            val updated = reminder.copy(isEnabled = !reminder.isEnabled)
            if (updated.isEnabled && AlarmScheduler.computeNextTriggerMillis(updated) == null) return@launch
            db.reminderDao().update(updated)
            AlarmScheduler.scheduleReminder(app, updated)
        }
    }

    fun markReminderCompletedToday(reminder: ReminderEntity) {
        val today = LocalDate.now().toEpochDay()
        viewModelScope.launch {
            val next = if (reminder.lastCompletedEpochDay == today) null else today
            db.reminderDao().update(reminder.copy(lastCompletedEpochDay = next))
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            AlarmScheduler.cancelReminder(app, reminder.id)
            db.reminderDao().delete(reminder)
            offerUndo("reminder \"${reminder.title}\"") {
                db.reminderDao().insert(reminder)
                if (reminder.isEnabled) AlarmScheduler.scheduleReminder(app, reminder)
            }
        }
    }

    // --- Water Hydration ---
    fun addWaterIntake(mlDelta: Int) {
        viewModelScope.launch { prefs.addWaterIntake(mlDelta, LocalDate.now().toEpochDay()) }
    }

    fun setWaterGoal(goalMl: Int) {
        viewModelScope.launch { prefs.setWaterGoal(goalMl) }
    }

    // --- Important Dates ---
    fun saveImportantDate(
        title: String,
        type: String,
        year: Int?,
        month: Int,
        day: Int,
        notes: String,
        notifyOnDay: Boolean
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            db.importantDateDao().insert(
                ImportantDateEntity(
                    title = title.trim(),
                    type = type,
                    year = year,
                    month = month,
                    dayOfMonth = day,
                    notes = notes.trim(),
                    notifyOnDay = notifyOnDay
                )
            )
        }
    }

    fun deleteImportantDate(item: ImportantDateEntity) {
        viewModelScope.launch {
            db.importantDateDao().delete(item)
            offerUndo("${item.type.lowercase()} \"${item.title}\"") { db.importantDateDao().insert(item) }
        }
    }

    // --- Habits ---
    fun addHabit(name: String, targetPerWeek: Int) {
        if (name.isBlank()) return
        viewModelScope.launch {
            db.habitDao().insert(HabitEntity(name = name.trim(), targetPerWeek = targetPerWeek.coerceIn(1, 7)))
        }
    }

    fun toggleHabitDay(habit: HabitEntity, epochDay: Long = LocalDate.now().toEpochDay()) {
        viewModelScope.launch {
            val set = habit.historyEpochDaysCsv
                .split(",")
                .mapNotNull { it.trim().toLongOrNull() }
                .toMutableSet()
            if (set.contains(epochDay)) set.remove(epochDay) else set.add(epochDay)
            val sortedCsv = set.sorted().takeLast(365).joinToString(",")
            db.habitDao().update(habit.copy(historyEpochDaysCsv = sortedCsv))
        }
    }

    fun deleteHabit(habit: HabitEntity) {
        viewModelScope.launch {
            db.habitDao().delete(habit)
            offerUndo("habit \"${habit.name}\"") { db.habitDao().insert(habit) }
        }
    }

    // --- Pomodoro ---
    fun selectPomodoroPhase(phase: PomodoroPhase) {
        pomoJob?.cancel()
        val cur = _pomodoro.value
        val mins = when (phase) {
            PomodoroPhase.FOCUS -> cur.focusMinutes
            PomodoroPhase.SHORT_BREAK -> cur.shortBreakMinutes
            PomodoroPhase.LONG_BREAK -> cur.longBreakMinutes
        }
        _pomodoro.value = cur.copy(
            phase = phase,
            totalSeconds = mins * 60,
            remainingSeconds = mins * 60,
            isRunning = false
        )
    }

    fun updatePomodoroDurations(focus: Int, shortBreak: Int, longBreak: Int) {
        pomoJob?.cancel()
        val cur = _pomodoro.value
        val f = focus.coerceIn(1, 90)
        val s = shortBreak.coerceIn(1, 30)
        val l = longBreak.coerceIn(1, 45)
        val mins = when (cur.phase) {
            PomodoroPhase.FOCUS -> f
            PomodoroPhase.SHORT_BREAK -> s
            PomodoroPhase.LONG_BREAK -> l
        }
        _pomodoro.value = cur.copy(
            focusMinutes = f,
            shortBreakMinutes = s,
            longBreakMinutes = l,
            totalSeconds = mins * 60,
            remainingSeconds = mins * 60,
            isRunning = false
        )
    }

    fun togglePomodoroRun() {
        val cur = _pomodoro.value
        if (cur.isRunning) {
            val remaining = ((pomoDeadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L) + 999L) / 1000L
            if (remaining > 0) {
                pomoJob?.cancel()
                _pomodoro.value = cur.copy(isRunning = false, remainingSeconds = remaining.toInt())
            }
        } else {
            pomoDeadline = SystemClock.elapsedRealtime() + cur.remainingSeconds * 1000L
            _pomodoro.value = cur.copy(isRunning = true)
            pomoJob = viewModelScope.launch {
                while (_pomodoro.value.isRunning) {
                    val state = _pomodoro.value
                    val nextSec = (((pomoDeadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L) + 999L) / 1000L).toInt()
                    if (nextSec == 0) {
                        playAlertFeedback()
                        val sessions = if (state.phase == PomodoroPhase.FOCUS) state.completedSessions + 1 else state.completedSessions
                        val nextPhase = if (state.phase == PomodoroPhase.FOCUS) {
                            if (sessions % 4 == 0) PomodoroPhase.LONG_BREAK else PomodoroPhase.SHORT_BREAK
                        } else {
                            PomodoroPhase.FOCUS
                        }
                        val nextMins = when (nextPhase) {
                            PomodoroPhase.FOCUS -> state.focusMinutes
                            PomodoroPhase.SHORT_BREAK -> state.shortBreakMinutes
                            PomodoroPhase.LONG_BREAK -> state.longBreakMinutes
                        }
                        _pomodoro.value = state.copy(
                            phase = nextPhase,
                            remainingSeconds = nextMins * 60,
                            totalSeconds = nextMins * 60,
                            isRunning = false,
                            completedSessions = sessions
                        )
                    } else {
                        _pomodoro.value = state.copy(remainingSeconds = nextSec)
                        delay(200L)
                    }
                }
            }
        }
    }

    fun resetPomodoro() {
        pomoJob?.cancel()
        val cur = _pomodoro.value
        val mins = when (cur.phase) {
            PomodoroPhase.FOCUS -> cur.focusMinutes
            PomodoroPhase.SHORT_BREAK -> cur.shortBreakMinutes
            PomodoroPhase.LONG_BREAK -> cur.longBreakMinutes
        }
        _pomodoro.value = cur.copy(remainingSeconds = mins * 60, totalSeconds = mins * 60, isRunning = false)
    }

    private fun playAlertFeedback() {
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(app, uri)?.play()
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = app.getSystemService(VibratorManager::class.java)
                vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(400, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = app.getSystemService(Vibrator::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createOneShot(400, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(400)
                }
            }
        }
    }
}
