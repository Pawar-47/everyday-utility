package com.example.ui.search

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.EverydayApp
import com.example.data.local.ExpenseCategoryEntity
import com.example.data.local.ImportantDateEntity
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.ShoppingItemEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.WalletEntity
import com.example.ui.applets.AppletRegistry
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Everything the search page can search, kept live from the local database. */
data class SearchData(
    val tasks: List<TaskEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val shopping: List<ShoppingItemEntity> = emptyList(),
    val reminders: List<ReminderEntity> = emptyList(),
    val dates: List<ImportantDateEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val wallets: List<WalletEntity> = emptyList(),
    val categories: List<ExpenseCategoryEntity> = emptyList()
)

enum class SearchKind(val label: String) {
    TASK("Tasks"),
    NOTE("Notes"),
    SHOPPING("Shopping"),
    REMINDER("Reminders"),
    DATE("Important Dates"),
    MONEY("Money"),
    APPLET("Tools")
}

data class SearchHit(
    val kind: SearchKind,
    val title: String,
    val meta: String,
    val route: String
)

data class SearchGroup(val kind: SearchKind, val hits: List<SearchHit>)

class GlobalSearchViewModel(application: Application) : AndroidViewModel(application) {
    private val db = (application as EverydayApp).database

    private val productivity = combine(
        db.taskDao().observeAll(),
        db.noteDao().observeAll(),
        db.shoppingDao().observeAll()
    ) { tasks, notes, shopping -> Triple(tasks, notes, shopping) }

    private val remindersAndDates = combine(
        db.reminderDao().observeAll(),
        db.importantDateDao().observeAll()
    ) { reminders, dates -> reminders to dates }

    private val money = combine(
        db.moneyDao().observeWallets(),
        db.moneyDao().observeCategories(),
        db.moneyDao().observeTransactions()
    ) { wallets, categories, transactions -> Triple(wallets, categories, transactions) }

    val data: StateFlow<SearchData> = combine(productivity, remindersAndDates, money) { p, rd, m ->
        SearchData(
            tasks = p.first,
            notes = p.second,
            shopping = p.third,
            reminders = rd.first,
            dates = rd.second,
            wallets = m.first,
            categories = m.second,
            transactions = m.third
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchData())
}

/**
 * Plain matching logic for the global search. Kept separate from the screen so
 * counts and routes stay predictable and testable.
 */
object GlobalSearchEngine {

    private val dayFmt = DateTimeFormatter.ofPattern("MMM d", Locale.US)
    private val dateTimeFmt = DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.US)

    private fun matches(text: String?, query: String): Boolean =
        text != null && text.contains(query, ignoreCase = true)

    private fun appletRoute(path: String): String = AppletRegistry.routeWithFocus(path, null)

    private fun focusRoute(base: String, focus: String): String =
        AppletRegistry.routeWithFocus(base, focus)

    fun search(data: SearchData, rawQuery: String): List<SearchGroup> {
        val query = rawQuery.trim()
        if (query.isEmpty()) return emptyList()

        val tasks = data.tasks.filter { matches(it.title, query) || matches(it.notes, query) }
            .map { task ->
                val meta = buildList {
                    add(if (task.isCompleted) "Done" else "Open")
                    when (task.priority) {
                        2 -> add("High priority")
                        1 -> add("Medium priority")
                    }
                    task.dueDateEpochDay?.let {
                        add("Due ${LocalDate.ofEpochDay(it).format(dayFmt)}")
                    }
                }.joinToString(" • ")
                SearchHit(SearchKind.TASK, task.title, meta, focusRoute("applet/todo", task.title))
            }

        val notes = data.notes.filter { matches(it.title, query) || matches(it.content, query) }
            .map { note ->
                val updated = Instant.ofEpochMilli(note.updatedAt)
                    .atZone(ZoneId.systemDefault()).toLocalDate().format(dayFmt)
                val excerpt = note.content.trim().lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
                SearchHit(
                    SearchKind.NOTE,
                    note.title.ifBlank { "Untitled note" },
                    "Updated $updated" + if (excerpt.isNotBlank()) " • $excerpt" else "",
                    focusRoute("applet/notes", note.title.ifBlank { excerpt })
                )
            }

        val shopping = data.shopping
            .filter { matches(it.name, query) || matches(it.category, query) }
            .map { item ->
                val meta = buildList {
                    add(item.quantity)
                    add(item.category)
                    if (item.estimatedPrice > 0) add(String.format(Locale.US, "%.2f", item.estimatedPrice))
                    if (item.isChecked) add("Already in basket")
                }.joinToString(" • ")
                SearchHit(SearchKind.SHOPPING, item.name, meta, focusRoute("applet/shopping", item.name))
            }

        val reminders = data.reminders
            .filter { matches(it.title, query) || matches(it.notes, query) || matches(it.metadataText, query) }
            .map { reminder ->
                val whenText = Instant.ofEpochMilli(reminder.triggerAtMillis)
                    .atZone(ZoneId.systemDefault()).format(dateTimeFmt)
                val meta = buildList {
                    add(whenText)
                    if (reminder.recurrence != "NONE") add(reminder.recurrence.lowercase().replaceFirstChar { it.uppercase() })
                    if (!reminder.isEnabled) add("Off")
                    if (reminder.metadataText.isNotBlank()) add(reminder.metadataText)
                }.joinToString(" • ")
                val route = when (reminder.category) {
                    "GENERAL" -> "applet/reminders"
                    "BILL" -> "applet/expense_tracker"
                    else -> "applet/life_reminders/${reminder.category}"
                }
                SearchHit(SearchKind.REMINDER, reminder.title, meta, route)
            }

        val dates = data.dates
            .filter { matches(it.title, query) || matches(it.notes, query) }
            .map { date ->
                val meta = "${date.type.lowercase().replaceFirstChar { it.uppercase() }} • ${date.month}/${date.dayOfMonth}"
                SearchHit(SearchKind.DATE, date.title, meta, focusRoute("applet/important_dates", date.title))
            }

        val money = data.transactions.mapNotNull { tx ->
            val category = data.categories.firstOrNull { it.id == tx.categoryId }
            val wallet = data.wallets.firstOrNull { it.id == tx.walletId }
            val amountText = String.format(Locale.US, "%.2f", tx.amount)
            val dateText = Instant.ofEpochMilli(tx.timestampMillis)
                .atZone(ZoneId.systemDefault()).toLocalDate().format(dayFmt)
            val matchesQuery = matches(category?.name, query) ||
                matches(wallet?.name, query) ||
                matches(tx.note, query) ||
                matches(amountText, query)
            if (!matchesQuery) return@mapNotNull null
            val sign = if (tx.type == "INCOME") "+" else "−"
            val meta = buildList {
                add("$sign$amountText")
                wallet?.name?.let { add(it) }
                add(dateText)
                if (tx.note.isNotBlank()) add(tx.note)
            }.joinToString(" • ")
            SearchHit(SearchKind.MONEY, category?.name ?: "Transaction", meta, "applet/expense_tracker")
        }

        val applets = AppletRegistry.allApplets
            .distinctBy { it.route }
            .filter {
                matches(it.title, query) || matches(it.subtitle, query) ||
                    matches(it.category.title, query) || it.keywords.any { keyword -> keyword.contains(query, true) }
            }
            .map { applet ->
                SearchHit(SearchKind.APPLET, applet.title, applet.subtitle, AppletRegistry.routeWithFocus(applet.route, null))
            }

        return listOf(
            SearchGroup(SearchKind.TASK, tasks),
            SearchGroup(SearchKind.NOTE, notes),
            SearchGroup(SearchKind.SHOPPING, shopping),
            SearchGroup(SearchKind.REMINDER, reminders),
            SearchGroup(SearchKind.DATE, dates),
            SearchGroup(SearchKind.MONEY, money),
            SearchGroup(SearchKind.APPLET, applets)
        ).filter { it.hits.isNotEmpty() }
    }
}
