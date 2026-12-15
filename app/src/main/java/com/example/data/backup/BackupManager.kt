package com.example.data.backup

import androidx.room.withTransaction
import com.example.data.local.EverydayDatabase
import com.example.data.local.ExpenseCategoryEntity
import com.example.data.local.HabitEntity
import com.example.data.local.ImportantDateEntity
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.ShoppingItemEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.WalletEntity
import org.json.JSONArray
import org.json.JSONObject

data class BackupSummary(
    val tasks: Int,
    val notes: Int,
    val shopping: Int,
    val reminders: Int,
    val dates: Int,
    val habits: Int,
    val transactions: Int,
    val wallets: Int,
    val goals: Int
)

object BackupManager {

    suspend fun exportJson(db: EverydayDatabase): String = db.withTransaction {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("exportedAtMillis", System.currentTimeMillis())

        root.put("tasks", JSONArray().apply {
            db.taskDao().getAllOnce().forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("notes", t.notes)
                    put("priority", t.priority)
                    if (t.dueDateEpochDay != null) put("dueDateEpochDay", t.dueDateEpochDay)
                    put("isCompleted", t.isCompleted)
                    put("createdAt", t.createdAt)
                })
            }
        })

        root.put("notes", JSONArray().apply {
            db.noteDao().getAllOnce().forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id)
                    put("title", n.title)
                    put("content", n.content)
                    put("colorTag", n.colorTag)
                    put("isPinned", n.isPinned)
                    put("updatedAt", n.updatedAt)
                })
            }
        })

        root.put("shopping", JSONArray().apply {
            db.shoppingDao().getAllOnce().forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("quantity", s.quantity)
                    put("category", s.category)
                    put("estimatedPrice", s.estimatedPrice)
                    put("isChecked", s.isChecked)
                    put("createdAt", s.createdAt)
                })
            }
        })

        root.put("reminders", JSONArray().apply {
            db.reminderDao().getAllOnce().forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("title", r.title)
                    put("notes", r.notes)
                    put("category", r.category)
                    put("triggerAtMillis", r.triggerAtMillis)
                    put("recurrence", r.recurrence)
                    put("intervalHours", r.intervalHours)
                    put("metadataText", r.metadataText)
                    put("isEnabled", r.isEnabled)
                    if (r.lastCompletedEpochDay != null) put("lastCompletedEpochDay", r.lastCompletedEpochDay)
                })
            }
        })

        root.put("importantDates", JSONArray().apply {
            db.importantDateDao().getAllOnce().forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("title", d.title)
                    put("type", d.type)
                    if (d.year != null) put("year", d.year)
                    put("month", d.month)
                    put("dayOfMonth", d.dayOfMonth)
                    put("notes", d.notes)
                    put("notifyOnDay", d.notifyOnDay)
                })
            }
        })

        root.put("habits", JSONArray().apply {
            db.habitDao().getAllOnce().forEach { h ->
                put(JSONObject().apply {
                    put("id", h.id)
                    put("name", h.name)
                    put("targetPerWeek", h.targetPerWeek)
                    put("historyEpochDaysCsv", h.historyEpochDaysCsv)
                    put("createdAt", h.createdAt)
                })
            }
        })

        val moneyDao = db.moneyDao()
        root.put("wallets", JSONArray().apply {
            moneyDao.getWalletsOnce().forEach { w ->
                put(JSONObject().apply {
                    put("id", w.id)
                    put("name", w.name)
                    put("type", w.type)
                    put("balance", w.balance)
                    put("currencySymbol", w.currencySymbol)
                })
            }
        })

        root.put("expenseCategories", JSONArray().apply {
            moneyDao.getCategoriesOnce().forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("type", c.type)
                    put("iconKey", c.iconKey)
                    put("colorIndex", c.colorIndex)
                    put("monthlyBudget", c.monthlyBudget)
                })
            }
        })

        root.put("transactions", JSONArray().apply {
            moneyDao.getTransactionsOnce().forEach { tx ->
                put(JSONObject().apply {
                    put("id", tx.id)
                    put("walletId", tx.walletId)
                    put("categoryId", tx.categoryId)
                    put("type", tx.type)
                    put("amount", tx.amount)
                    put("note", tx.note)
                    put("timestampMillis", tx.timestampMillis)
                    put("isRecurring", tx.isRecurring)
                })
            }
        })

        root.put("savingsGoals", JSONArray().apply {
            moneyDao.getSavingsGoalsOnce().forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id)
                    put("name", g.name)
                    put("targetAmount", g.targetAmount)
                    put("savedAmount", g.savedAmount)
                    if (g.targetEpochDay != null) put("targetEpochDay", g.targetEpochDay)
                })
            }
        })

        root.toString(2)
    }

    internal fun readSections(jsonText: String): Map<String, JSONArray> {
        val root = JSONObject(jsonText)
        require(root.opt("schemaVersion")?.toString() == "1") { "Unsupported Everyday backup version." }
        val names = listOf("tasks", "notes", "shopping", "reminders", "importantDates", "habits",
            "wallets", "expenseCategories", "transactions", "savingsGoals")
        return names.associateWith { name ->
            root.optJSONArray(name) ?: throw IllegalArgumentException("Backup is missing a valid $name section.")
        }
    }

    suspend fun restoreJson(db: EverydayDatabase, jsonText: String): Result<BackupSummary> {
        return runCatching {
            val sections = readSections(jsonText)
            val tasksArr = sections.getValue("tasks")
            val notesArr = sections.getValue("notes")
            val shopArr = sections.getValue("shopping")
            val remArr = sections.getValue("reminders")
            val datesArr = sections.getValue("importantDates")
            val habitsArr = sections.getValue("habits")
            val walletsArr = sections.getValue("wallets")
            val catsArr = sections.getValue("expenseCategories")
            val txArr = sections.getValue("transactions")
            val goalsArr = sections.getValue("savingsGoals") ?: JSONArray()

            db.withTransaction {
                db.taskDao().deleteAll()
                db.noteDao().deleteAll()
                db.shoppingDao().deleteAll()
                db.reminderDao().deleteAll()
                db.importantDateDao().deleteAll()
                db.habitDao().deleteAll()
                db.moneyDao().deleteAllTransactions()
                db.moneyDao().deleteAllSavingsGoals()
                db.moneyDao().deleteAllCategories()
                db.moneyDao().deleteAllWallets()

                for (i in 0 until tasksArr.length()) {
                    val o = tasksArr.getJSONObject(i)
                    db.taskDao().insert(
                        TaskEntity(
                            id = o.optLong("id", 0),
                            title = o.getString("title"),
                            notes = o.optString("notes", ""),
                            priority = o.optInt("priority", 0),
                            dueDateEpochDay = if (o.has("dueDateEpochDay")) o.getLong("dueDateEpochDay") else null,
                            isCompleted = o.optBoolean("isCompleted", false),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }

                for (i in 0 until notesArr.length()) {
                    val o = notesArr.getJSONObject(i)
                    db.noteDao().insert(
                        NoteEntity(
                            id = o.optLong("id", 0),
                            title = o.optString("title", ""),
                            content = o.optString("content", ""),
                            colorTag = o.optString("colorTag", "DEFAULT"),
                            isPinned = o.optBoolean("isPinned", false),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }

                for (i in 0 until shopArr.length()) {
                    val o = shopArr.getJSONObject(i)
                    db.shoppingDao().insert(
                        ShoppingItemEntity(
                            id = o.optLong("id", 0),
                            name = o.getString("name"),
                            quantity = o.optString("quantity", "1"),
                            category = o.optString("category", "General"),
                            estimatedPrice = o.optDouble("estimatedPrice", 0.0),
                            isChecked = o.optBoolean("isChecked", false),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }

                for (i in 0 until remArr.length()) {
                    val o = remArr.getJSONObject(i)
                    db.reminderDao().insert(
                        ReminderEntity(
                            id = o.optLong("id", 0),
                            title = o.getString("title"),
                            notes = o.optString("notes", ""),
                            category = o.optString("category", "GENERAL"),
                            triggerAtMillis = o.getLong("triggerAtMillis"),
                            recurrence = o.optString("recurrence", "NONE"),
                            intervalHours = o.optInt("intervalHours", 2),
                            metadataText = o.optString("metadataText", ""),
                            isEnabled = o.optBoolean("isEnabled", true),
                            lastCompletedEpochDay = if (o.has("lastCompletedEpochDay")) o.getLong("lastCompletedEpochDay") else null
                        )
                    )
                }

                for (i in 0 until datesArr.length()) {
                    val o = datesArr.getJSONObject(i)
                    db.importantDateDao().insert(
                        ImportantDateEntity(
                            id = o.optLong("id", 0),
                            title = o.getString("title"),
                            type = o.optString("type", "BIRTHDAY"),
                            year = if (o.has("year")) o.getInt("year") else null,
                            month = o.getInt("month"),
                            dayOfMonth = o.getInt("dayOfMonth"),
                            notes = o.optString("notes", ""),
                            notifyOnDay = o.optBoolean("notifyOnDay", true)
                        )
                    )
                }

                for (i in 0 until habitsArr.length()) {
                    val o = habitsArr.getJSONObject(i)
                    db.habitDao().insert(
                        HabitEntity(
                            id = o.optLong("id", 0),
                            name = o.getString("name"),
                            targetPerWeek = o.optInt("targetPerWeek", 7),
                            historyEpochDaysCsv = o.optString("historyEpochDaysCsv", ""),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }

                for (i in 0 until walletsArr.length()) {
                    val o = walletsArr.getJSONObject(i)
                    db.moneyDao().insertWallet(
                        WalletEntity(
                            id = o.optLong("id", 0),
                            name = o.getString("name"),
                            type = o.optString("type", "CASH"),
                            balance = o.optDouble("balance", 0.0),
                            currencySymbol = o.optString("currencySymbol", "$")
                        )
                    )
                }

                for (i in 0 until catsArr.length()) {
                    val o = catsArr.getJSONObject(i)
                    db.moneyDao().insertCategory(
                        ExpenseCategoryEntity(
                            id = o.optLong("id", 0),
                            name = o.getString("name"),
                            type = o.optString("type", "EXPENSE"),
                            iconKey = o.optString("iconKey", "CATEGORY"),
                            colorIndex = o.optInt("colorIndex", 0),
                            monthlyBudget = o.optDouble("monthlyBudget", 0.0)
                        )
                    )
                }

                for (i in 0 until txArr.length()) {
                    val o = txArr.getJSONObject(i)
                    db.moneyDao().insertTransaction(
                        TransactionEntity(
                            id = o.optLong("id", 0),
                            walletId = o.getLong("walletId"),
                            categoryId = o.getLong("categoryId"),
                            type = o.optString("type", "EXPENSE"),
                            amount = o.getDouble("amount"),
                            note = o.optString("note", ""),
                            timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis()),
                            isRecurring = o.optBoolean("isRecurring", false)
                        )
                    )
                }

                for (i in 0 until goalsArr.length()) {
                    val o = goalsArr.getJSONObject(i)
                    db.moneyDao().insertSavingsGoal(
                        SavingsGoalEntity(
                            id = o.optLong("id", 0),
                            name = o.getString("name"),
                            targetAmount = o.getDouble("targetAmount"),
                            savedAmount = o.optDouble("savedAmount", 0.0),
                            targetEpochDay = if (o.has("targetEpochDay")) o.getLong("targetEpochDay") else null
                        )
                    )
                }

                db.ensureDefaultMoneySetup()
            }

            BackupSummary(
                tasks = tasksArr.length(),
                notes = notesArr.length(),
                shopping = shopArr.length(),
                reminders = remArr.length(),
                dates = datesArr.length(),
                habits = habitsArr.length(),
                transactions = txArr.length(),
                wallets = walletsArr.length(),
                goals = goalsArr.length()
            )
        }
    }
}
