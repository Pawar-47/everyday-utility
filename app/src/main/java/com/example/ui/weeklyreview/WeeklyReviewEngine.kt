package com.example.ui.weeklyreview

import com.example.data.local.ExpenseCategoryEntity
import com.example.data.local.HabitEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TransactionEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One rolling seven-day window of activity across the app's life areas. */
data class WeeklyReview(
    val start: LocalDate,
    val end: LocalDate,
    val tasksDone: Int,
    val tasksOpen: Int,
    val tasksAdded: Int,
    val habitsTracked: Int,
    val habitCheckIns: Int,
    val habitPossible: Int,
    val bestStreak: Int,
    val moneyIn: Double,
    val moneyOut: Double,
    val topCategoryName: String?,
    val topCategoryAmount: Double,
    val remindersCompleted: Int,
    val remindersActive: Int,
    val waterAverageMl: Int,
    val waterDaysLogged: Int,
    val waterGoalMl: Int
) {
    val netMoney: Double get() = moneyIn - moneyOut
}

object WeeklyReviewEngine {

    /** Rolling seven-day window ending [weeksAgo] weeks before [reference]. */
    fun window(reference: LocalDate, weeksAgo: Int): Pair<LocalDate, LocalDate> {
        val end = reference.minusDays(7L * weeksAgo.coerceAtLeast(0))
        return end.minusDays(6) to end
    }

    private fun epochDayOf(millis: Long): Long =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

    private fun historyDays(habit: HabitEntity): Set<Long> =
        habit.historyEpochDaysCsv.split(",").mapNotNull { it.trim().toLongOrNull() }.toSet()

    private fun streakEndingAt(days: Set<Long>, endEpochDay: Long): Int {
        var streak = 0
        var cursor = endEpochDay
        while (days.contains(cursor)) {
            streak++
            cursor--
        }
        return streak
    }

    fun build(
        start: LocalDate,
        end: LocalDate,
        today: LocalDate,
        tasks: List<TaskEntity>,
        habits: List<HabitEntity>,
        reminders: List<ReminderEntity>,
        transactions: List<TransactionEntity>,
        categories: List<ExpenseCategoryEntity>,
        waterHistory: Map<Long, Int>,
        waterGoalMl: Int
    ): WeeklyReview {
        val startEpoch = start.toEpochDay()
        val endEpoch = end.toEpochDay()

        // Tasks carry no completion timestamp, so the review reports the list snapshot
        // as it stood at the end of the window.
        val tasksAtEnd = tasks.filter { epochDayOf(it.createdAt) <= endEpoch }
        val tasksDone = tasksAtEnd.count { it.isCompleted }
        val tasksOpen = tasksAtEnd.count { !it.isCompleted }
        val tasksAdded = tasks.count { epochDayOf(it.createdAt) in startEpoch..endEpoch }

        var checkIns = 0
        var possible = 0
        var bestStreak = 0
        habits.forEach { habit ->
            val days = historyDays(habit)
            val created = epochDayOf(habit.createdAt)
            val firstDay = maxOf(startEpoch, created)
            val daysAvailable = (endEpoch - firstDay + 1).coerceAtLeast(0).toInt()
            possible += daysAvailable.coerceAtMost(7)
            checkIns += days.count { it in firstDay..endEpoch }
            val streakEnd = minOf(endEpoch, today.toEpochDay())
            if (streakEnd >= created) bestStreak = maxOf(bestStreak, streakEndingAt(days, streakEnd))
        }

        val inWindow = transactions.filter { epochDayOf(it.timestampMillis) in startEpoch..endEpoch }
        val moneyIn = inWindow.filter { it.type == "INCOME" }.sumOf { it.amount }
        val expenseByCategory = inWindow.filter { it.type == "EXPENSE" }
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
        val topCategoryId = expenseByCategory.maxByOrNull { it.value }?.key
        val topCategory = categories.firstOrNull { it.id == topCategoryId }
        val moneyOut = inWindow.filter { it.type == "EXPENSE" }.sumOf { it.amount }

        val remindersCompleted = reminders.count {
            it.lastCompletedEpochDay?.let { day -> day in startEpoch..endEpoch } == true
        }

        val waterDays = (startEpoch..endEpoch).mapNotNull { day -> waterHistory[day] }
        val waterAverage = if (waterDays.isEmpty()) 0 else waterDays.sum() / waterDays.size

        return WeeklyReview(
            start = start,
            end = end,
            tasksDone = tasksDone,
            tasksOpen = tasksOpen,
            tasksAdded = tasksAdded,
            habitsTracked = habits.size,
            habitCheckIns = checkIns,
            habitPossible = possible,
            bestStreak = bestStreak,
            moneyIn = moneyIn,
            moneyOut = moneyOut,
            topCategoryName = topCategory?.name,
            topCategoryAmount = topCategoryId?.let { expenseByCategory[it] } ?: 0.0,
            remindersCompleted = remindersCompleted,
            remindersActive = reminders.count { it.isEnabled },
            waterAverageMl = waterAverage,
            waterDaysLogged = waterDays.size,
            waterGoalMl = waterGoalMl
        )
    }
}
