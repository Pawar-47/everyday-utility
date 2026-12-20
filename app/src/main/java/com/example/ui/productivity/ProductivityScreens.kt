package com.example.ui.productivity

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.HabitEntity
import com.example.data.local.ImportantDateEntity
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.ShoppingItemEntity
import com.example.data.local.TaskEntity
import com.example.ui.components.AppletScaffold
import com.example.ui.components.EmptyStateView
import com.example.ui.components.OemGroupDivider
import com.example.ui.components.OemGroupedCard
import com.example.ui.components.OemHeroCard
import com.example.ui.components.OemSegmentedTabs
import com.example.ui.components.SectionLabel
import com.example.ui.components.TonalSectionCard
import com.example.ui.components.copyToClipboard
import com.example.ui.theme.JetBrainsMono
import com.example.domain.nextImportantOccurrence
import com.example.domain.importantOccurrenceInYear
import com.example.system.AlarmScheduler
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.launch

// ---------- 0. SHARED DELETE-UNDO SNACKBAR ----------
/**
 * Observes [ProductivityViewModel.message] and shows a snackbar with an Undo
 * action whenever an item is deleted or cleared in bulk.
 */
@Composable
fun DeleteUndoSnackbar(vm: ProductivityViewModel, host: SnackbarHostState) {
    val message by vm.message.collectAsStateWithLifecycle()
    LaunchedEffect(message) {
        val msg = message ?: return@LaunchedEffect
        val isDelete = msg.startsWith("Deleted ")
        val result = host.showSnackbar(
            message = msg,
            actionLabel = if (isDelete) "Undo" else null,
            withDismissAction = true,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed && isDelete) vm.undoLastDelete()
        vm.clearMessage()
    }
}

// ---------- 1. TO-DO LISTS ----------
@Composable
fun TodoScreen(
    vm: ProductivityViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    initialQuery: String? = null,
    onBack: () -> Unit
) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf("ALL") } // ALL, ACTIVE, DONE
    var showAddDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    val snackbarHost = remember { SnackbarHostState() }
    DeleteUndoSnackbar(vm, snackbarHost)

    val filtered = remember(tasks, filter, initialQuery) {
        val base = when (filter) {
            "ACTIVE" -> tasks.filter { !it.isCompleted }
            "DONE" -> tasks.filter { it.isCompleted }
            else -> tasks
        }
        if (initialQuery.isNullOrBlank()) base
        else base.filter {
            it.title.contains(initialQuery, true) || it.notes.contains(initialQuery, true)
        }
    }

    if (showAddDialog || editingTask != null) {
        TaskEditorDialog(
            existing = editingTask,
            onDismiss = {
                showAddDialog = false
                editingTask = null
            },
            onSave = { title, notes, priority, due ->
                vm.saveTask(title, notes, priority, due, editingTask)
                showAddDialog = false
                editingTask = null
            }
        )
    }

    AppletScaffold(
        title = "Tasks & To-Do",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        snackbarHostState = snackbarHost,
        actions = {
            if (tasks.any { it.isCompleted }) {
                TextButton(onClick = { vm.clearCompletedTasks() }) {
                    Text("Clear Done")
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                shape = CircleShape,
                modifier = Modifier.testTag("add_task_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add task")
            }
        }
    ) { mod ->
        Column(modifier = mod.padding(horizontal = 20.dp)) {
            val filterOptions = listOf("ALL" to "All", "ACTIVE" to "Active", "DONE" to "Done")
            OemSegmentedTabs(
                options = filterOptions.map { it.second },
                selectedIndex = filterOptions.indexOfFirst { it.first == filter }.coerceAtLeast(0),
                onSelect = { idx -> filter = filterOptions[idx].first }
            )
            if (!initialQuery.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                SectionLabel("Showing matches for \u201C$initialQuery\u201D")
            }
            Spacer(Modifier.height(14.dp))
            if (filtered.isEmpty()) {
                TonalSectionCard {
                    EmptyStateView(
                        icon = Icons.Rounded.Checklist,
                        title = when {
                            !initialQuery.isNullOrBlank() -> "No tasks match \u201C$initialQuery\u201D"
                            filter == "ACTIVE" -> "All caught up — nothing active"
                            filter == "DONE" -> "No completed tasks yet"
                            else -> "No tasks yet"
                        },
                        subtitle = when {
                            !initialQuery.isNullOrBlank() -> "Your list has ${tasks.size} tasks, but none match that word. Go back and try a different one."
                            filter == "ACTIVE" -> "Every task is ticked off. Switch to All to review them, or add something new."
                            filter == "DONE" -> "Tick a task's checkbox and it will appear here."
                            else -> "Tap Add Task to capture what needs doing, with priority and a due date."
                        },
                        actionLabel = "Add Task",
                        onAction = { showAddDialog = true }
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OemGroupedCard {
                            filtered.forEachIndexed { idx, task ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { editingTask = task }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = task.isCompleted,
                                        onCheckedChange = { vm.toggleTask(task) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Medium,
                                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                                            color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                        )
                                        val metaParts = buildList {
                                            if (task.priority == 2) add("High Priority")
                                            else if (task.priority == 1) add("Medium")
                                            task.dueDateEpochDay?.let {
                                                add("Due ${LocalDate.ofEpochDay(it).format(DateTimeFormatter.ofPattern("MMM d"))}")
                                            }
                                        }
                                        if (metaParts.isNotEmpty() || task.notes.isNotBlank()) {
                                            Text(
                                                text = (metaParts + listOfNotNull(task.notes.takeIf { it.isNotBlank() })).joinToString(" • "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (task.priority == 2 && !task.isCompleted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(onClick = { vm.deleteTask(task) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete task",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (idx < filtered.lastIndex) OemGroupDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskEditorDialog(
    existing: TaskEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Long?) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var priority by remember { mutableIntStateOf(existing?.priority ?: 0) }
    var dueEpoch by remember { mutableStateOf(existing?.dueDateEpochDay) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Task" else "Edit Task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Normal", 1 to "Medium", 2 to "High").forEach { (p, lbl) ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(lbl) })
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = {
                        val base = dueEpoch?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now()
                        DatePickerDialog(context, { _, y, m, d ->
                            dueEpoch = LocalDate.of(y, m + 1, d).toEpochDay()
                        }, base.year, base.monthValue - 1, base.dayOfMonth).show()
                    }) {
                        Text(dueEpoch?.let { LocalDate.ofEpochDay(it).toString() } ?: "Set Due Date")
                    }
                    if (dueEpoch != null) {
                        TextButton(onClick = { dueEpoch = null }) { Text("Clear") }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, notes, priority, dueEpoch) }, enabled = title.isNotBlank()) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// ---------- 2. NOTES ----------
@Composable
fun NotesScreen(
    vm: ProductivityViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    initialQuery: String? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val notes by vm.notes.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf(initialQuery.orEmpty()) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var showNew by remember { mutableStateOf(false) }
    val snackbarHost = remember { SnackbarHostState() }
    DeleteUndoSnackbar(vm, snackbarHost)

    val filtered = remember(notes, query) {
        if (query.isBlank()) notes
        else notes.filter {
            it.title.contains(query, true) || it.content.contains(query, true)
        }
    }

    if (showNew || editingNote != null) {
        NoteEditorDialog(
            existing = editingNote,
            onDismiss = { showNew = false; editingNote = null },
            onSave = { t, c, tag ->
                vm.saveNote(t, c, tag, editingNote)
                showNew = false
                editingNote = null
            }
        )
    }

    AppletScaffold(
        title = "Quick Notes",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        snackbarHostState = snackbarHost,
        floatingActionButton = {
            FloatingActionButton(onClick = { showNew = true }, shape = CircleShape) {
                Icon(Icons.Rounded.Add, contentDescription = "Add note")
            }
        }
    ) { mod ->
        Column(modifier = mod.padding(horizontal = 20.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Filter notes…") },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
            if (filtered.isEmpty()) {
                if (query.isNotBlank()) {
                    TonalSectionCard {
                        EmptyStateView(
                            icon = Icons.Rounded.StickyNote2,
                            title = "No notes match \"$query\"",
                            subtitle = "Try a different word, or clear the filter to see all ${notes.size} saved notes.",
                            actionLabel = "Clear filter",
                            onAction = { query = "" }
                        )
                    }
                } else TonalSectionCard {
                    EmptyStateView(
                        icon = Icons.Rounded.StickyNote2,
                        title = "No notes yet",
                        subtitle = "Tap Add Note to jot down a quick note, checklist idea, or snippet.",
                        actionLabel = "Add Note",
                        onAction = { showNew = true }
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(filtered, key = { it.id }) { note ->
                        val bgColor = when (note.colorTag) {
                            "TEAL" -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            "AMBER" -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                            "SLATE" -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                            else -> MaterialTheme.colorScheme.surface
                        }
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = bgColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable { editingNote = note }
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = note.title.ifBlank { "Untitled Note" },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { vm.togglePinNote(note) }) {
                                        Icon(
                                            Icons.Rounded.PushPin,
                                            contentDescription = if (note.isPinned) "Unpin" else "Pin",
                                            tint = if (note.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = {
                                        copyToClipboard(context, "Note", "${note.title}\n${note.content}".trim())
                                    }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy note")
                                    }
                                    IconButton(onClick = { vm.deleteNote(note) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete note")
                                    }
                                }
                                if (note.content.isNotBlank()) {
                                    Text(
                                        text = note.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 5,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                val words = note.content.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                                Text(
                                    text = "$words words",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteEditorDialog(
    existing: NoteEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var content by remember { mutableStateOf(existing?.content ?: "") }
    var tag by remember { mutableStateOf(existing?.colorTag ?: "DEFAULT") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Note" else "Edit Note") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Write note…") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("DEFAULT" to "Neutral", "TEAL" to "Teal", "AMBER" to "Warm", "SLATE" to "Slate").forEach { (k, lbl) ->
                        FilterChip(selected = tag == k, onClick = { tag = k }, label = { Text(lbl) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, content, tag) },
                enabled = title.isNotBlank() || content.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ---------- 3. SHOPPING & GROCERY ----------
@Composable
fun ShoppingScreen(
    vm: ProductivityViewModel,
    currencySymbol: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    initialQuery: String? = null,
    onBack: () -> Unit
) {
    val allItems by vm.shoppingItems.collectAsStateWithLifecycle()
    val items = remember(allItems, initialQuery) {
        if (initialQuery.isNullOrBlank()) allItems
        else allItems.filter { it.name.contains(initialQuery, true) || it.category.contains(initialQuery, true) }
    }
    var name by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("1") }
    var priceText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Produce") }
    val categories = listOf("Produce", "Dairy", "Pantry", "Bakery", "Household", "General")
    val snackbarHost = remember { SnackbarHostState() }
    DeleteUndoSnackbar(vm, snackbarHost)

    val totalEst = remember(items) { items.sumOf { it.estimatedPrice } }
    val remainingEst = remember(items) { items.filter { !it.isChecked }.sumOf { it.estimatedPrice } }

    AppletScaffold(
        title = "Shopping & Grocery",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        snackbarHostState = snackbarHost,
        actions = {
            if (items.any { it.isChecked }) {
                TextButton(onClick = { vm.clearCheckedShopping() }) { Text("Clear Checked") }
            }
        }
    ) { mod ->
        LazyColumn(
            modifier = mod,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                OemHeroCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("REMAINING BASKET", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                            Text(
                                "$currencySymbol${String.format(Locale.US, "%.2f", remainingEst)}",
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("TOTAL EST.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "$currencySymbol${String.format(Locale.US, "%.2f", totalEst)}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            item {
                TonalSectionCard {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Add grocery item") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qty,
                            onValueChange = { qty = it },
                            label = { Text("Qty / Unit") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it },
                            label = { Text("Est. Price ($currencySymbol)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OemSegmentedTabs(
                        options = categories,
                        selectedIndex = categories.indexOf(category).coerceAtLeast(0),
                        onSelect = { category = categories[it] }
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            vm.addShoppingItem(name, qty, category, priceText.toDoubleOrNull() ?: 0.0)
                            name = ""
                            qty = "1"
                            priceText = ""
                        },
                        enabled = name.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Add to List")
                    }
                }
            }
            if (items.isEmpty()) {
                item {
                    TonalSectionCard {
                        EmptyStateView(
                            icon = Icons.Rounded.ShoppingCart,
                            title = if (initialQuery.isNullOrBlank()) "Shopping list is empty" else "No items match \u201C$initialQuery\u201D",
                            subtitle = if (initialQuery.isNullOrBlank()) {
                                "Add items above with quantities and optional prices. Checked items are cleared from the list and the basket estimate is split by aisle."
                            } else {
                                "Your list has ${allItems.size} items, but none match that word. Go back and try another name."
                            }
                        )
                    }
                }
            } else {
                item {
                    OemGroupedCard {
                        items.forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = item.isChecked, onCheckedChange = { vm.toggleShoppingItem(item) })
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.name} (${item.quantity})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Medium,
                                        textDecoration = if (item.isChecked) TextDecoration.LineThrough else null
                                    )
                                    Text(
                                        text = buildString {
                                            append(item.category)
                                            if (item.estimatedPrice > 0) {
                                                append(" • $currencySymbol${String.format(Locale.US, "%.2f", item.estimatedPrice)}")
                                            }
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { vm.deleteShoppingItem(item) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove item", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (idx < items.lastIndex) OemGroupDivider()
                        }
                    }
                }
            }
        }
    }
}

// ---------- 4. REMINDERS ----------
@Composable
fun RemindersScreen(
    vm: ProductivityViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    initialQuery: String? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val allReminders by vm.reminders.collectAsStateWithLifecycle()
    val general = remember(allReminders, initialQuery) {
        allReminders
            .filter { it.category == "GENERAL" }
            .filter {
                initialQuery.isNullOrBlank() ||
                    it.title.contains(initialQuery, true) ||
                    it.notes.contains(initialQuery, true) ||
                    it.metadataText.contains(initialQuery, true)
            }
    }
    var showAdd by remember { mutableStateOf(false) }
    val snackbarHost = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    DeleteUndoSnackbar(vm, snackbarHost)
    var hasNotifPerm by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotifPerm = granted
        if (!granted) {
            scope.launch {
                snackbarHost.showSnackbar("Reminder saved, but notifications are blocked so it will not ring. Enable them in Settings to get alerts.")
            }
        }
    }

    if (showAdd) {
        ReminderCreateDialog(
            category = "GENERAL",
            metadataLabel = "Tag (optional)",
            onDismiss = { showAdd = false },
            onSave = { title, notes, triggerMillis, rec, meta ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPerm) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                vm.saveReminder(title, notes, "GENERAL", triggerMillis, rec, 2, meta)
                showAdd = false
                scope.launch {
                    val whenText = Instant.ofEpochMilli(triggerMillis).atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("MMM d, h:mm a"))
                    val repeatText = if (rec == "NONE") "once" else rec.lowercase()
                    snackbarHost.showSnackbar("Reminder saved for $whenText ($repeatText).")
                }
            }
        )
    }

    AppletScaffold(
        title = "Reminders",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        snackbarHostState = snackbarHost,
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, shape = CircleShape) {
                Icon(Icons.Rounded.Add, contentDescription = "Add reminder")
            }
        }
    ) { mod ->
        Column(modifier = mod.padding(horizontal = 20.dp)) {
            if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                TonalSectionCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "Allow notifications so reminders ring on schedule.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                            Text("Enable")
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            if (general.isEmpty()) {
                TonalSectionCard {
                    if (!initialQuery.isNullOrBlank()) {
                        EmptyStateView(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "No reminders match \u201C$initialQuery\u201D",
                            subtitle = "You have ${allReminders.count { it.category == "GENERAL" }} general reminders, but none match that word."
                        )
                    } else {
                        EmptyStateView(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "No reminders yet",
                            subtitle = "Create a one-time or recurring (daily, weekly, monthly, yearly) alert for anything you need to remember.",
                            actionLabel = "Add Reminder",
                            onAction = { showAdd = true }
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OemGroupedCard {
                            general.forEachIndexed { idx, rem ->
                                ReminderGroupedRow(
                                    reminder = rem,
                                    onToggle = {
                                        if (!rem.isEnabled && AlarmScheduler.computeNextTriggerMillis(rem) == null) {
                                            scope.launch {
                                                snackbarHost.showSnackbar("Can't turn this on: its time has already passed. Create a new reminder with a future time.")
                                            }
                                        } else {
                                            vm.toggleReminderEnabled(rem)
                                        }
                                    },
                                    onDelete = { vm.deleteReminder(rem) }
                                )
                                if (idx < general.lastIndex) OemGroupDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReminderGroupedRow(
    reminder: ReminderEntity,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    extraAction: (@Composable () -> Unit)? = null
) {
    val visibleTrigger = if (reminder.isEnabled && reminder.category != "BILL") {
        AlarmScheduler.computeNextTriggerMillis(reminder) ?: reminder.triggerAtMillis
    } else reminder.triggerAtMillis
    val timeStr = remember(visibleTrigger) {
        Instant.ofEpochMilli(visibleTrigger)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("EEE, MMM d • h:mm a"))
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(reminder.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            Text(
                text = buildString {
                    append(timeStr)
                    if (reminder.recurrence != "NONE") append(" • ${reminder.recurrence.lowercase().replaceFirstChar { it.uppercase() }}")
                    if (reminder.metadataText.isNotBlank()) append(" • ${reminder.metadataText}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (reminder.notes.isNotBlank()) {
                Text(reminder.notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            extraAction?.invoke()
        }
        Switch(checked = reminder.isEnabled, onCheckedChange = { onToggle() })
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete reminder", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ReminderRowCard(
    reminder: ReminderEntity,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    extraAction: (@Composable () -> Unit)? = null
) {
    OemGroupedCard {
        ReminderGroupedRow(reminder, onToggle, onDelete, extraAction)
    }
}

@Composable
fun ReminderCreateDialog(
    category: String,
    metadataLabel: String,
    onDismiss: () -> Unit,
    onSave: (title: String, notes: String, triggerAtMillis: Long, recurrence: String, metadata: String) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var metadata by remember { mutableStateOf("") }
    var recurrence by remember { mutableStateOf("NONE") }
    var calMillis by remember {
        mutableLongStateOf(
            Calendar.getInstance().apply { add(Calendar.HOUR_OF_DAY, 1); set(Calendar.MINUTE, 0) }.timeInMillis
        )
    }

    val formattedTime = remember(calMillis) {
        Instant.ofEpochMilli(calMillis).atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("MMM d, yyyy • h:mm a"))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule ${category.lowercase().replaceFirstChar { it.uppercase() }} Reminder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = metadata,
                    onValueChange = { metadata = it },
                    label = { Text(metadataLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        val c = Calendar.getInstance().apply { timeInMillis = calMillis }
                        DatePickerDialog(context, { _, y, m, d ->
                            c.set(y, m, d)
                            TimePickerDialog(context, { _, h, min ->
                                c.set(Calendar.HOUR_OF_DAY, h)
                                c.set(Calendar.MINUTE, min)
                                c.set(Calendar.SECOND, 0)
                                calMillis = c.timeInMillis
                            }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), false).show()
                        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(formattedTime)
                }
                if (calMillis <= System.currentTimeMillis()) {
                    Text("Choose a future date and time.", color = MaterialTheme.colorScheme.error)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("NONE" to "Once", "DAILY" to "Daily", "WEEKLY" to "Weekly", "MONTHLY" to "Monthly", "YEARLY" to "Yearly")) { (k, lbl) ->
                        FilterChip(selected = recurrence == k, onClick = { recurrence = k }, label = { Text(lbl) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, notes, calMillis, recurrence, metadata) },
                enabled = title.isNotBlank() && calMillis > System.currentTimeMillis()) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ---------- 5. IMPORTANT DATES ----------
@Composable
fun ImportantDatesScreen(
    vm: ProductivityViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    initialQuery: String? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val dates by vm.importantDates.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    val snackbarHost = remember { SnackbarHostState() }
    DeleteUndoSnackbar(vm, snackbarHost)

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("BIRTHDAY") }
        var selectedDate by remember { mutableStateOf(LocalDate.now()) }
        var includeYear by remember { mutableStateOf(true) }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Important Date") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Name / Occasion") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("BIRTHDAY" to "Birthday", "ANNIVERSARY" to "Anniversary", "MILESTONE" to "Event").forEach { (k, lbl) ->
                            FilterChip(selected = type == k, onClick = { type = k }, label = { Text(lbl) })
                        }
                    }
                    OutlinedButton(onClick = {
                        DatePickerDialog(context, { _, y, m, d ->
                            selectedDate = LocalDate.of(y, m + 1, d)
                        }, selectedDate.year, selectedDate.monthValue - 1, selectedDate.dayOfMonth).show()
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text(selectedDate.format(DateTimeFormatter.ofPattern("MMMM d, yyyy")))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Track age / year count", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = includeYear, onCheckedChange = { includeYear = it })
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Gift or note idea") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.saveImportantDate(
                            title = title,
                            type = type,
                            year = if (includeYear) selectedDate.year else null,
                            month = selectedDate.monthValue,
                            day = selectedDate.dayOfMonth,
                            notes = notes,
                            notifyOnDay = true
                        )
                        showAdd = false
                    },
                    enabled = title.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }

    val today = LocalDate.now()
    val sorted = remember(dates, today, initialQuery) {
        dates.mapNotNull { item -> nextImportantOccurrence(item, today)?.let { item to it } }
            .filter { (item, _) ->
                initialQuery.isNullOrBlank() ||
                    item.title.contains(initialQuery, true) ||
                    item.notes.contains(initialQuery, true)
            }
            .sortedBy { it.second }
    }

    AppletScaffold(
        title = "Important Dates",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        snackbarHostState = snackbarHost,
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, shape = CircleShape) {
                Icon(Icons.Rounded.Add, contentDescription = "Add date")
            }
        }
    ) { mod ->
        if (sorted.isEmpty()) {
            Box(modifier = mod.padding(20.dp)) {
                TonalSectionCard {
                    if (!initialQuery.isNullOrBlank()) {
                        EmptyStateView(
                            icon = Icons.Rounded.Cake,
                            title = "No dates match \u201C$initialQuery\u201D",
                            subtitle = "Nothing saved matches that name. Go back and try another word, or open this tool from Home to see all ${dates.size} tracked dates."
                        )
                    } else {
                        EmptyStateView(
                            icon = Icons.Rounded.Cake,
                            title = "No dates tracked",
                            subtitle = "Save birthdays and anniversaries to see automatic countdowns and next-year previews here.",
                            actionLabel = "Add Date",
                            onAction = { showAdd = true }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = mod,
                contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OemGroupedCard {
                        sorted.forEachIndexed { idx, (item, nextDate) ->
                            val daysAway = ChronoUnit.DAYS.between(today, nextDate)
                            val turning = item.year?.let { nextDate.year - it }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (daysAway == 0L) "Today" else "${daysAway}d",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = buildString {
                                            append(nextDate.format(DateTimeFormatter.ofPattern("MMM d")))
                                            append(" • ${item.type.lowercase().replaceFirstChar { it.uppercase() }}")
                                            if (turning != null && turning > 0) {
                                                append(if (item.type == "BIRTHDAY") " • Turning $turning" else " • Year $turning")
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (item.notes.isNotBlank()) {
                                        Text(item.notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                IconButton(onClick = { vm.deleteImportantDate(item) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete date", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (idx < sorted.lastIndex) OemGroupDivider()
                        }
                    }
                }
            }
        }
    }
}

// ---------- 6. CALENDAR & AGENDA ----------
@Composable
fun CalendarAgendaScreen(
    vm: ProductivityViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val reminders by vm.reminders.collectAsStateWithLifecycle()
    val dates by vm.importantDates.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }
    DeleteUndoSnackbar(vm, snackbarHost)

    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    val today = LocalDate.now()

    val eventDaysInMonth = remember(currentMonth, tasks, reminders, dates) {
        val set = mutableSetOf<Int>()
        tasks.forEach { t ->
            t.dueDateEpochDay?.let {
                val d = LocalDate.ofEpochDay(it)
                if (d.year == currentMonth.year && d.monthValue == currentMonth.monthValue) set.add(d.dayOfMonth)
            }
        }
        reminders.filter { it.isEnabled }.forEach { r ->
            val zone = ZoneId.systemDefault()
            for (day in 1..currentMonth.lengthOfMonth()) {
                val date = currentMonth.atDay(day)
                val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
                val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                val next = AlarmScheduler.computeNextTriggerMillis(r, start - 1, zone)
                if (next != null && next < end) set.add(day)
            }
        }
        dates.forEach { d ->
            importantOccurrenceInYear(d, currentMonth.year)?.takeIf { it.monthValue == currentMonth.monthValue }
                ?.let { set.add(it.dayOfMonth) }
        }
        set
    }

    val agendaItems = remember(selectedDate, tasks, reminders, dates) {
        val list = mutableListOf<Pair<String, String>>()
        val epoch = selectedDate.toEpochDay()
        tasks.filter { it.dueDateEpochDay == epoch }.forEach {
            list.add("Task" to (it.title + if (it.isCompleted) " (Done)" else ""))
        }
        reminders.filter { it.isEnabled }.forEach { r ->
            val dayStart = selectedDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val next = AlarmScheduler.computeNextTriggerMillis(r, dayStart - 1) ?: return@forEach
            val zdt = Instant.ofEpochMilli(next).atZone(ZoneId.systemDefault())
            if (zdt.toLocalDate() == selectedDate) {
                list.add("Reminder" to "${r.title} • ${zdt.format(DateTimeFormatter.ofPattern("h:mm a"))}")
            }
        }
        dates.filter { importantOccurrenceInYear(it, selectedDate.year) == selectedDate }.forEach {
            list.add(it.type.lowercase().replaceFirstChar { c -> c.uppercase() } to it.title)
        }
        list
    }

    AppletScaffold(
        title = "Calendar & Agenda",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        snackbarHostState = snackbarHost
    ) { mod ->
        LazyColumn(
            modifier = mod,
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                TonalSectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                        }
                        Text(
                            text = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { dow ->
                            Text(
                                text = dow,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val firstDay = currentMonth.atDay(1)
                    val leadingEmpty = firstDay.dayOfWeek.value - 1
                    val daysInMonth = currentMonth.lengthOfMonth()
                    val cells = buildList<Int?> {
                        repeat(leadingEmpty) { add(null) }
                        for (d in 1..daysInMonth) add(d)
                        while (size % 7 != 0) add(null)
                    }
                    cells.chunked(7).forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            week.forEach { dayNum ->
                                if (dayNum == null) {
                                    Spacer(Modifier.weight(1f).aspectRatio(1f))
                                } else {
                                    val cellDate = currentMonth.atDay(dayNum)
                                    val isSelected = cellDate == selectedDate
                                    val isToday = cellDate == today
                                    val hasEvent = dayNum in eventDaysInMonth
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .padding(2.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    isToday -> MaterialTheme.colorScheme.primaryContainer
                                                    else -> androidx.compose.ui.graphics.Color.Transparent
                                                }
                                            )
                                            .clickable { selectedDate = cellDate },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = dayNum.toString(),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (hasEvent) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                            else MaterialTheme.colorScheme.tertiary
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionLabel("Agenda for ${selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d"))}")
            }

            if (agendaItems.isEmpty()) {
                item {
                    TonalSectionCard {
                        EmptyStateView(
                            icon = Icons.Rounded.CalendarMonth,
                            title = "Nothing scheduled on ${selectedDate.format(DateTimeFormatter.ofPattern("MMM d"))}",
                            subtitle = "Pick a day with a dot on the calendar, or add a task or important date from the tools below.",
                            actionLabel = "Open Tasks",
                            onAction = onBack
                        )
                    }
                }
            } else {
                item {
                    OemGroupedCard {
                        agendaItems.forEachIndexed { idx, (kind, desc) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(
                                        kind,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(desc, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (idx < agendaItems.lastIndex) OemGroupDivider()
                        }
                    }
                }
            }
        }
    }
}

// ---------- 7. HABIT TRACKER ----------
@Composable
fun HabitsScreen(
    vm: ProductivityViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val habits by vm.habits.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    val today = LocalDate.now()
    val todayEpoch = today.toEpochDay()
    val snackbarHost = remember { SnackbarHostState() }
    DeleteUndoSnackbar(vm, snackbarHost)

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var target by remember { mutableIntStateOf(7) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("New Habit") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Habit name (e.g., Read 20 min)") }, singleLine = true)
                    Text("Weekly target: $target days/week", style = MaterialTheme.typography.bodySmall)
                    Slider(value = target.toFloat(), onValueChange = { target = it.toInt() }, valueRange = 1f..7f, steps = 5)
                }
            },
            confirmButton = {
                Button(onClick = { vm.addHabit(name, target); showAdd = false }, enabled = name.isNotBlank()) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }

    AppletScaffold(
        title = "Habit Tracker",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        snackbarHostState = snackbarHost,
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, shape = CircleShape) {
                Icon(Icons.Rounded.Add, contentDescription = "Add habit")
            }
        }
    ) { mod ->
        if (habits.isEmpty()) {
            Box(modifier = mod.padding(20.dp)) {
                TonalSectionCard {
                    EmptyStateView(
                        icon = Icons.Rounded.Repeat,
                        title = "No habits yet",
                        subtitle = "Create a habit to tick off each day and watch your streak build over the last 7 days.",
                        actionLabel = "Add Habit",
                        onAction = { showAdd = true }
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = mod,
                contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(habits, key = { it.id }) { habit ->
                    val completedSet = remember(habit.historyEpochDaysCsv) {
                        habit.historyEpochDaysCsv.split(",").mapNotNull { it.trim().toLongOrNull() }.toSet()
                    }
                    val streak = remember(completedSet) {
                        var s = 0
                        var d = if (completedSet.contains(todayEpoch)) todayEpoch else todayEpoch - 1
                        while (completedSet.contains(d)) {
                            s++
                            d--
                        }
                        s
                    }
                    val doneToday = todayEpoch in completedSet
                    TonalSectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(habit.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Streak: $streak days • Target ${habit.targetPerWeek}/wk",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { vm.toggleHabitDay(habit, todayEpoch) },
                                shape = CircleShape
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (doneToday) "Done" else "Check in")
                            }
                            IconButton(onClick = { vm.deleteHabit(habit) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete habit")
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            for (offset in 6 downTo 0) {
                                val dayEpoch = todayEpoch - offset
                                val dayDate = today.minusDays(offset.toLong())
                                val checked = dayEpoch in completedSet
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { vm.toggleHabitDay(habit, dayEpoch) }
                                        .padding(4.dp)
                                ) {
                                    Text(
                                        dayDate.format(DateTimeFormatter.ofPattern("EEEEE")),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(5.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (checked) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceContainer
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------- 8. POMODORO FOCUS TIMER ----------
@Composable
fun PomodoroScreen(
    vm: ProductivityViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val state by vm.pomodoro.collectAsStateWithLifecycle()
    var showConfig by remember { mutableStateOf(false) }

    if (showConfig) {
        var f by remember { mutableIntStateOf(state.focusMinutes) }
        var s by remember { mutableIntStateOf(state.shortBreakMinutes) }
        var l by remember { mutableIntStateOf(state.longBreakMinutes) }
        AlertDialog(
            onDismissRequest = { showConfig = false },
            title = { Text("Focus Durations") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Focus: $f min")
                    Slider(value = f.toFloat(), onValueChange = { f = it.toInt() }, valueRange = 5f..60f)
                    Text("Short Break: $s min")
                    Slider(value = s.toFloat(), onValueChange = { s = it.toInt() }, valueRange = 1f..20f)
                    Text("Long Break: $l min")
                    Slider(value = l.toFloat(), onValueChange = { l = it.toInt() }, valueRange = 5f..45f)
                }
            },
            confirmButton = {
                Button(onClick = { vm.updatePomodoroDurations(f, s, l); showConfig = false }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { showConfig = false }) { Text("Cancel") } }
        )
    }

    AppletScaffold(
        title = "Pomodoro Focus",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        actions = {
            TextButton(onClick = { showConfig = true }) { Text("Durations") }
        }
    ) { mod ->
        Column(
            modifier = mod.padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            OemSegmentedTabs(
                options = PomodoroPhase.entries.map { it.label },
                selectedIndex = PomodoroPhase.entries.indexOf(state.phase),
                onSelect = { idx -> vm.selectPomodoroPhase(PomodoroPhase.entries[idx]) }
            )

            val progress = if (state.totalSeconds > 0) {
                state.remainingSeconds.toFloat() / state.totalSeconds.toFloat()
            } else 1f
            val trackColor = MaterialTheme.colorScheme.surfaceContainer
            val activeColor = if (state.phase == PomodoroPhase.FOCUS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary

            TonalSectionCard(modifier = Modifier.padding(vertical = 12.dp)) {
                Box(
                    modifier = Modifier
                        .size(260.dp)
                        .align(Alignment.CenterHorizontally),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val haloStroke = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Round)
                        val ringStroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                        drawArc(color = activeColor.copy(alpha = 0.08f), startAngle = -90f, sweepAngle = 360f, useCenter = false, style = haloStroke)
                        drawArc(color = trackColor, startAngle = -90f, sweepAngle = 360f, useCenter = false, style = ringStroke)
                        drawArc(color = activeColor, startAngle = -90f, sweepAngle = 360f * progress, useCenter = false, style = ringStroke)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val min = state.remainingSeconds / 60
                        val sec = state.remainingSeconds % 60
                        Text(
                            text = String.format(Locale.US, "%02d:%02d", min, sec),
                            style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            shape = CircleShape,
                            color = activeColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "${state.phase.label} • ${state.completedSessions} done",
                                style = MaterialTheme.typography.labelMedium,
                                color = activeColor,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { vm.resetPomodoro() },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset")
                    Spacer(Modifier.width(6.dp))
                    Text("Reset")
                }
                Button(
                    onClick = { vm.togglePomodoroRun() },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(54.dp)
                        .testTag("pomodoro_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (state.isRunning) "Pause" else "Start Focus")
                }
            }
        }
    }
}
