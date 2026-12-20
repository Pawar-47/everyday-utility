package com.example

import com.example.data.local.ExpenseCategoryEntity
import com.example.data.local.HabitEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TransactionEntity
import com.example.ui.weeklyreview.WeeklyReviewEngine
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class WeeklyReviewTest {

    private fun millis(date: LocalDate): Long =
        date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test
    fun windowIsSevenDayRollingRangeEndingToday() {
        val today = LocalDate.of(2026, 3, 10)
        val (start, end) = WeeklyReviewEngine.window(today, 0)
        assertEquals(LocalDate.of(2026, 3, 4), start)
        assertEquals(today, end)

        val (prevStart, prevEnd) = WeeklyReviewEngine.window(today, 1)
        assertEquals(LocalDate.of(2026, 2, 25), prevStart)
        assertEquals(LocalDate.of(2026, 3, 3), prevEnd)
    }

    @Test
    fun summarizesTasksHabitsMoneyRemindersAndWater() {
        val today = LocalDate.of(2026, 3, 10)
        val (start, end) = WeeklyReviewEngine.window(today, 0)

        val tasks = listOf(
            TaskEntity(id = 1, title = "Done", isCompleted = true, createdAt = millis(today.minusDays(2))),
            TaskEntity(id = 2, title = "Open", isCompleted = false, createdAt = millis(today.minusDays(1))),
            TaskEntity(id = 3, title = "Old done", isCompleted = true, createdAt = millis(today.minusDays(30)))
        )
        val habits = listOf(
            HabitEntity(
                id = 1,
                name = "Read",
                createdAt = millis(today.minusDays(40)),
                historyEpochDaysCsv = listOf(
                    today.toEpochDay(),
                    today.minusDays(1).toEpochDay(),
                    today.minusDays(2).toEpochDay()
                ).joinToString(",")
            )
        )
        val reminders = listOf(
            ReminderEntity(id = 1, title = "Water", triggerAtMillis = millis(today), lastCompletedEpochDay = today.toEpochDay()),
            ReminderEntity(id = 2, title = "Pills", triggerAtMillis = millis(today), lastCompletedEpochDay = today.minusDays(20).toEpochDay())
        )
        val categories = listOf(
            ExpenseCategoryEntity(id = 1, name = "Groceries", type = "EXPENSE"),
            ExpenseCategoryEntity(id = 2, name = "Salary", type = "INCOME")
        )
        val transactions = listOf(
            TransactionEntity(id = 1, walletId = 1, categoryId = 1, type = "EXPENSE", amount = 40.0, timestampMillis = millis(today)),
            TransactionEntity(id = 2, walletId = 1, categoryId = 1, type = "EXPENSE", amount = 10.0, timestampMillis = millis(today.minusDays(3))),
            TransactionEntity(id = 3, walletId = 1, categoryId = 2, type = "INCOME", amount = 500.0, timestampMillis = millis(today)),
            TransactionEntity(id = 4, walletId = 1, categoryId = 1, type = "EXPENSE", amount = 999.0, timestampMillis = millis(today.minusDays(20)))
        )

        val review = WeeklyReviewEngine.build(
            start = start,
            end = end,
            today = today,
            tasks = tasks,
            habits = habits,
            reminders = reminders,
            transactions = transactions,
            categories = categories,
            waterHistory = mapOf(
                today.toEpochDay() to 2000,
                today.minusDays(1).toEpochDay() to 1000
            ),
            waterGoalMl = 2000
        )

        assertEquals(2, review.tasksDone)
        assertEquals(1, review.tasksOpen)
        assertEquals(2, review.tasksAdded)
        assertEquals(3, review.habitCheckIns)
        assertEquals(3, review.bestStreak)
        assertEquals(500.0, review.moneyIn, 0.001)
        assertEquals(50.0, review.moneyOut, 0.001)
        assertEquals("Groceries", review.topCategoryName)
        assertEquals(1, review.remindersCompleted)
        assertEquals(2, review.remindersActive)
        assertEquals(1500, review.waterAverageMl)
        assertEquals(2, review.waterDaysLogged)
    }
}
