package com.example.ui.money

import android.app.DatePickerDialog
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ExpenseCategoryEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.ui.calculators.NumField
import com.example.ui.components.AppletScaffold
import com.example.ui.components.EmptyStateView
import com.example.ui.components.OemGroupDivider
import com.example.ui.components.OemGroupedCard
import com.example.ui.components.OemHeroCard
import com.example.ui.components.OemSegmentedTabs
import com.example.ui.components.SectionLabel
import com.example.ui.components.TonalSectionCard
import com.example.ui.components.pressable
import com.example.ui.productivity.ReminderCreateDialog
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val chartColors = listOf(
    Color(0xFF0C5B4C),
    Color(0xFFA9641C),
    Color(0xFF356859),
    Color(0xFF2C5A78),
    Color(0xFF8C5A2B),
    Color(0xFF4C5C57)
)

@Composable
fun MoneyScreen(
    vm: MoneyViewModel,
    currencySymbol: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val goals by vm.savingsGoals.collectAsStateWithLifecycle()
    val bills by vm.billReminders.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(message) {
        val msg = message ?: return@LaunchedEffect
        val hasUndo = msg.startsWith("Deleted ")
        val result = snackbarHost.showSnackbar(
            message = msg,
            actionLabel = if (hasUndo) "Undo" else null,
            withDismissAction = true,
            duration = if (hasUndo) SnackbarDuration.Long else SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed && hasUndo) vm.undoLastDelete()
        vm.clearMessage()
    }

    var tab by rememberSaveable { mutableIntStateOf(0) } // 0=Overview, 1=Wallets, 2=Budgets & Charts, 3=Bills, 4=Goals
    var showAddTx by remember { mutableStateOf(false) }
    var showAddWallet by remember { mutableStateOf(false) }
    var showAddCategory by remember { mutableStateOf(false) }
    var showAddBill by remember { mutableStateOf(false) }
    var showAddGoal by remember { mutableStateOf(false) }
    var depositGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }

    // Transaction filters (this month, wallet, category, type, note text).
    var onlyThisMonth by rememberSaveable { mutableStateOf(true) }
    var walletFilter by rememberSaveable { mutableStateOf<Long?>(null) }
    var categoryFilter by rememberSaveable { mutableStateOf<Long?>(null) }
    var typeFilter by rememberSaveable { mutableStateOf("ALL") }
    var noteFilter by rememberSaveable { mutableStateOf("") }
    val filtersActive = !onlyThisMonth || walletFilter != null || categoryFilter != null ||
        typeFilter != "ALL" || noteFilter.isNotBlank()

    val totalBalance = remember(wallets) { wallets.sumOf { it.balance } }
    val nowMonth = remember { LocalDate.now().withDayOfMonth(1) }
    val monthTxs = remember(transactions) {
        transactions.filter { tx ->
            val d = Instant.ofEpochMilli(tx.timestampMillis).atZone(ZoneId.systemDefault()).toLocalDate()
            !d.isBefore(nowMonth) && d.isBefore(nowMonth.plusMonths(1))
        }
    }
    val monthIncome = remember(monthTxs) { monthTxs.filter { it.type == "INCOME" }.sumOf { it.amount } }
    val monthExpense = remember(monthTxs) { monthTxs.filter { it.type == "EXPENSE" }.sumOf { it.amount } }

    val filteredTxs = remember(
        transactions, onlyThisMonth, walletFilter, categoryFilter, typeFilter, noteFilter, nowMonth
    ) {
        transactions.filter { tx ->
            val day = Instant.ofEpochMilli(tx.timestampMillis).atZone(ZoneId.systemDefault()).toLocalDate()
            val inPeriod = !onlyThisMonth || (!day.isBefore(nowMonth) && day.isBefore(nowMonth.plusMonths(1)))
            val walletOk = walletFilter == null || tx.walletId == walletFilter
            val categoryOk = categoryFilter == null || tx.categoryId == categoryFilter
            val typeOk = typeFilter == "ALL" || tx.type == typeFilter
            val noteOk = noteFilter.isBlank() || tx.note.contains(noteFilter, true)
            inPeriod && walletOk && categoryOk && typeOk && noteOk
        }
    }

    fun clearFilters() {
        onlyThisMonth = true
        walletFilter = null
        categoryFilter = null
        typeFilter = "ALL"
        noteFilter = ""
    }

    if (showAddTx && wallets.isNotEmpty() && categories.isNotEmpty()) {
        var type by remember { mutableStateOf("EXPENSE") }
        var amountStr by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var isRec by remember { mutableStateOf(false) }
        var walletId by remember { mutableLongStateOf(wallets.first().id) }
        val filteredCats = categories.filter { it.type == type }
        var catId by remember(type, filteredCats) { mutableLongStateOf(filteredCats.firstOrNull()?.id ?: 0L) }
        val amount = amountStr.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }

        AlertDialog(
            onDismissRequest = { showAddTx = false },
            title = { Text("Log Transaction") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == "EXPENSE", onClick = { type = "EXPENSE" }, label = { Text("Expense") })
                        FilterChip(selected = type == "INCOME", onClick = { type = "INCOME" }, label = { Text("Income") })
                    }
                    NumField(amountStr, { amountStr = it }, "Amount ($currencySymbol)", Modifier.fillMaxWidth())
                    Text("Wallet", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(wallets) { w ->
                            FilterChip(selected = walletId == w.id, onClick = { walletId = w.id }, label = { Text(w.name) })
                        }
                    }
                    Text("Category", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(filteredCats) { c ->
                            FilterChip(selected = catId == c.id, onClick = { catId = c.id }, label = { Text(c.name) })
                        }
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (optional)") }, singleLine = true)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Recurring label only (no automatic posting)", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = isRec, onCheckedChange = { isRec = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.addTransaction(walletId, catId, type, checkNotNull(amount), note, isRec)
                        showAddTx = false
                    },
                    enabled = amount != null && catId > 0 && wallets.any { it.id == walletId }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddTx = false }) { Text("Cancel") } }
        )
    }

    editingTx?.let { original ->
        var type by remember(original.id) { mutableStateOf(original.type) }
        var amountStr by remember(original.id) {
            mutableStateOf(String.format(Locale.US, "%.2f", original.amount))
        }
        var note by remember(original.id) { mutableStateOf(original.note) }
        var isRec by remember(original.id) { mutableStateOf(original.isRecurring) }
        var walletId by remember(original.id) { mutableLongStateOf(original.walletId) }
        val cats = categories.filter { it.type == type }
        var catId by remember(original.id, type, cats) {
            mutableLongStateOf(cats.firstOrNull()?.id ?: original.categoryId)
        }
        var day by remember(original.id) {
            mutableStateOf(
                Instant.ofEpochMilli(original.timestampMillis).atZone(ZoneId.systemDefault()).toLocalDate()
            )
        }
        val amount = amountStr.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }

        AlertDialog(
            onDismissRequest = { editingTx = null },
            title = { Text("Edit Transaction") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == "EXPENSE", onClick = { type = "EXPENSE" }, label = { Text("Expense") })
                        FilterChip(selected = type == "INCOME", onClick = { type = "INCOME" }, label = { Text("Income") })
                    }
                    NumField(amountStr, { amountStr = it }, "Amount ($currencySymbol)", Modifier.fillMaxWidth())
                    Text("Wallet", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(wallets) { w ->
                            FilterChip(selected = walletId == w.id, onClick = { walletId = w.id }, label = { Text(w.name) })
                        }
                    }
                    Text("Category", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(cats) { c ->
                            FilterChip(selected = catId == c.id, onClick = { catId = c.id }, label = { Text(c.name) })
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Note (optional)") },
                        singleLine = true
                    )
                    OutlinedButton(
                        onClick = {
                            DatePickerDialog(
                                context,
                                { _, y, m, d -> day = LocalDate.of(y, m + 1, d) },
                                day.year,
                                day.monthValue - 1,
                                day.dayOfMonth
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(day.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")))
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recurring label only", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = isRec, onCheckedChange = { isRec = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val time = Instant.ofEpochMilli(original.timestampMillis)
                            .atZone(ZoneId.systemDefault()).toLocalTime()
                        val millis = day.atTime(time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        vm.updateTransaction(
                            original = original,
                            walletId = walletId,
                            categoryId = catId,
                            type = type,
                            amount = checkNotNull(amount),
                            note = note,
                            isRecurring = isRec,
                            timestampMillis = millis
                        )
                        editingTx = null
                    },
                    enabled = amount != null && catId > 0 && wallets.any { it.id == walletId }
                ) { Text("Save Changes") }
            },
            dismissButton = { TextButton(onClick = { editingTx = null }) { Text("Cancel") } }
        )
    }

    if (showAddWallet) {
        var name by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("BANK") }
        var balance by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showAddWallet = false },
            title = { Text("Add Wallet / Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Account Name") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("CASH", "BANK", "CARD", "SAVINGS").forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                        }
                    }
                    NumField(balance, { balance = it }, "Current Balance ($currencySymbol)", Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.addWallet(name, type, balance.toDoubleOrNull() ?: 0.0, currencySymbol)
                    showAddWallet = false
                }, enabled = name.isNotBlank()) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showAddWallet = false }) { Text("Cancel") } }
        )
    }

    if (showAddCategory) {
        var name by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("EXPENSE") }
        var budget by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showAddCategory = false },
            title = { Text("New Custom Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category Name") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == "EXPENSE", onClick = { type = "EXPENSE" }, label = { Text("Expense") })
                        FilterChip(selected = type == "INCOME", onClick = { type = "INCOME" }, label = { Text("Income") })
                    }
                    if (type == "EXPENSE") {
                        NumField(budget, { budget = it }, "Monthly Budget ($currencySymbol, optional)", Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.addCategory(name, type, budget.toDoubleOrNull() ?: 0.0, categories.size % chartColors.size)
                    showAddCategory = false
                }, enabled = name.isNotBlank()) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddCategory = false }) { Text("Cancel") } }
        )
    }

    if (showAddBill) {
        ReminderCreateDialog(
            category = "BILL",
            metadataLabel = "Bill Amount (e.g., 65.00)",
            onDismiss = { showAddBill = false },
            onSave = { title, _, millis, rec, meta ->
                vm.addBillReminder(title, meta, millis, rec)
                showAddBill = false
            }
        )
    }

    if (showAddGoal) {
        var name by remember { mutableStateOf("") }
        var target by remember { mutableStateOf("1000") }
        AlertDialog(
            onDismissRequest = { showAddGoal = false },
            title = { Text("New Savings Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Goal Name (e.g., Emergency Fund)") }, singleLine = true)
                    NumField(target, { target = it }, "Target Amount ($currencySymbol)", Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.addSavingsGoal(name, target.toDoubleOrNull() ?: 0.0)
                    showAddGoal = false
                }, enabled = name.isNotBlank() && (target.toDoubleOrNull() ?: 0.0) > 0) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddGoal = false }) { Text("Cancel") } }
        )
    }

    depositGoal?.let { goal ->
        var amt by remember { mutableStateOf("100") }
        var selectedWalletId by remember { mutableStateOf(wallets.firstOrNull()?.id) }
        AlertDialog(
            onDismissRequest = { depositGoal = null },
            title = { Text("Add to ${goal.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(amt, { amt = it }, "Deposit Amount ($currencySymbol)", Modifier.fillMaxWidth())
                    Text("Deduct from wallet (optional)", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item { FilterChip(selected = selectedWalletId == null, onClick = { selectedWalletId = null }, label = { Text("None") }) }
                        items(wallets) { w ->
                            FilterChip(selected = selectedWalletId == w.id, onClick = { selectedWalletId = w.id }, label = { Text(w.name) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.contributeToGoal(goal, amt.toDoubleOrNull() ?: 0.0, selectedWalletId)
                    depositGoal = null
                }, enabled = (amt.toDoubleOrNull() ?: 0.0) > 0) { Text("Deposit") }
            },
            dismissButton = { TextButton(onClick = { depositGoal = null }) { Text("Cancel") } }
        )
    }

    AppletScaffold(
        title = "Money & Expenses",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        snackbarHostState = snackbarHost,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (tab) {
                        1 -> showAddWallet = true
                        2 -> showAddCategory = true
                        3 -> showAddBill = true
                        4 -> showAddGoal = true
                        else -> {
                            if (wallets.isEmpty()) {
                                vm.notify("Add a wallet first so transactions have somewhere to belong.")
                                showAddWallet = true
                            } else if (categories.none { it.type == "EXPENSE" } || categories.none { it.type == "INCOME" }) {
                                vm.notify("Add an income and an expense category first.")
                                showAddCategory = true
                            } else {
                                showAddTx = true
                            }
                        }
                    }
                },
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add item")
            }
        }
    ) { mod ->
        LazyColumn(
            modifier = mod,
            contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                OemSegmentedTabs(
                    options = listOf("Transactions", "Wallets", "Charts & Budgets", "Bills", "Goals"),
                    selectedIndex = tab,
                    onSelect = { tab = it }
                )
            }

            when (tab) {
                0 -> {
                    item {
                        OemHeroCard {
                            Text(
                                "NET BALANCE ACROSS WALLETS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "$currencySymbol${String.format(Locale.US, "%,.2f", totalBalance)}",
                                style = MaterialTheme.typography.headlineLarge.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "In: +$currencySymbol${String.format(Locale.US, "%,.2f", monthIncome)}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "Out: −$currencySymbol${String.format(Locale.US, "%,.2f", monthExpense)}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                    if (transactions.isNotEmpty()) {
                        item {
                            TonalSectionCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Filters",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (filtersActive) {
                                        TextButton(onClick = { clearFilters() }) { Text("Clear filters") }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = onlyThisMonth,
                                        onClick = { onlyThisMonth = !onlyThisMonth },
                                        label = { Text("This month") }
                                    )
                                    listOf("ALL" to "All", "EXPENSE" to "Expense", "INCOME" to "Income").forEach { (key, label) ->
                                        FilterChip(
                                            selected = typeFilter == key,
                                            onClick = { typeFilter = key },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item {
                                        FilterChip(
                                            selected = walletFilter == null,
                                            onClick = { walletFilter = null },
                                            label = { Text("All wallets") }
                                        )
                                    }
                                    items(wallets) { w ->
                                        FilterChip(
                                            selected = walletFilter == w.id,
                                            onClick = { walletFilter = if (walletFilter == w.id) null else w.id },
                                            label = { Text(w.name) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item {
                                        FilterChip(
                                            selected = categoryFilter == null,
                                            onClick = { categoryFilter = null },
                                            label = { Text("All categories") }
                                        )
                                    }
                                    items(categories) { c ->
                                        FilterChip(
                                            selected = categoryFilter == c.id,
                                            onClick = { categoryFilter = if (categoryFilter == c.id) null else c.id },
                                            label = { Text(c.name) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = noteFilter,
                                    onValueChange = { noteFilter = it },
                                    label = { Text("Filter by note") },
                                    singleLine = true,
                                    shape = CircleShape,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = if (filtersActive) {
                                        "${filteredTxs.size} of ${transactions.size} transactions match"
                                    } else {
                                        "${transactions.size} transactions \u00B7 showing all"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (filteredTxs.isEmpty()) {
                        item {
                            TonalSectionCard {
                                if (transactions.isEmpty()) {
                                    EmptyStateView(
                                        icon = Icons.Rounded.AccountBalanceWallet,
                                        title = "No transactions yet",
                                        subtitle = if (wallets.isEmpty()) "Add a wallet first, then log your first expense or income here." else "Log your first expense or income to start tracking budgets and spending.",
                                        actionLabel = if (wallets.isEmpty()) "Add Wallet" else "Log Transaction",
                                        onAction = { if (wallets.isEmpty()) showAddWallet = true else showAddTx = true }
                                    )
                                } else {
                                    EmptyStateView(
                                        icon = Icons.Rounded.AccountBalanceWallet,
                                        title = "No transactions match these filters",
                                        subtitle = "${transactions.size} transactions are saved, but none fit the current period, wallet, category, type and note filters.",
                                        actionLabel = "Clear filters",
                                        onAction = { clearFilters() }
                                    )
                                }
                            }
                        }
                    } else {
                        item {
                            OemGroupedCard {
                                filteredTxs.forEachIndexed { idx, tx ->
                                    val cat = categories.firstOrNull { it.id == tx.categoryId }
                                    val wallet = wallets.firstOrNull { it.id == tx.walletId }
                                    val dateStr = Instant.ofEpochMilli(tx.timestampMillis).atZone(ZoneId.systemDefault())
                                        .format(DateTimeFormatter.ofPattern("MMM d"))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .pressable(onClick = { editingTx = tx }, pressedScale = 0.99f)
                                            .padding(horizontal = 18.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(cat?.name ?: "Category", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                                            Text(
                                                text = listOfNotNull(
                                                    wallet?.name,
                                                    dateStr,
                                                    tx.note.takeIf { it.isNotBlank() },
                                                    if (tx.isRecurring) "Recurring" else null
                                                ).joinToString(" • "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "${if (tx.type == "INCOME") "+" else "−"}$currencySymbol${String.format(Locale.US, "%.2f", tx.amount)}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                            fontWeight = FontWeight.Bold,
                                            color = if (tx.type == "INCOME") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                                        )
                                        IconButton(onClick = {
                                            scope.launch {
                                                snackbarHost.currentSnackbarData?.dismiss()
                                                vm.deleteTransaction(tx)
                                            }
                                        }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete transaction", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    if (idx < filteredTxs.lastIndex) OemGroupDivider()
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item { SectionLabel("Accounts & Wallets") }
                    if (wallets.isEmpty()) {
                        item {
                            TonalSectionCard {
                                EmptyStateView(
                                    icon = Icons.Rounded.AccountBalanceWallet,
                                    title = "No wallets yet",
                                    subtitle = "Add a cash, bank, card, or savings account so you can log transactions and track balances.",
                                    actionLabel = "Add Wallet",
                                    onAction = { showAddWallet = true }
                                )
                            }
                        }
                    } else item {
                        OemGroupedCard {
                            wallets.forEachIndexed { idx, w ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(w.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Text(w.type, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        "$currencySymbol${String.format(Locale.US, "%,.2f", w.balance)}",
                                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (idx < wallets.lastIndex) OemGroupDivider()
                            }
                        }
                    }
                }

                2 -> {
                    val expenseCats = categories.filter { it.type == "EXPENSE" }
                    val spentByCat = expenseCats.map { cat ->
                        val spent = monthTxs.filter { it.type == "EXPENSE" && it.categoryId == cat.id }.sumOf { it.amount }
                        cat to spent
                    }
                    val totalSpent = spentByCat.sumOf { it.second }.coerceAtLeast(0.01)

                    item {
                        TonalSectionCard {
                            Text("Monthly Spending Breakdown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(16.dp))
                            if (monthExpense <= 0.0) {
                                EmptyStateView(
                                    icon = Icons.Rounded.AccountBalanceWallet,
                                    title = "No spending this month",
                                    subtitle = "Log an expense to see category distribution and budget progress here.",
                                    actionLabel = if (wallets.isEmpty()) "Add Wallet" else "Log Transaction",
                                    onAction = { if (wallets.isEmpty()) showAddWallet = true else showAddTx = true }
                                )
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                                    Box(
                                        modifier = Modifier.size(136.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Canvas(modifier = Modifier.size(136.dp)) {
                                            var start = -90f
                                            spentByCat.filter { it.second > 0 }.forEach { (cat, amt) ->
                                                val sweep = ((amt / totalSpent) * 360.0).toFloat()
                                                drawArc(
                                                    color = chartColors[cat.colorIndex % chartColors.size],
                                                    startAngle = start,
                                                    sweepAngle = sweep,
                                                    useCenter = false,
                                                    style = Stroke(width = 20.dp.toPx(), cap = StrokeCap.Butt)
                                                )
                                                start += sweep
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("SPENT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                "$currencySymbol${String.format(Locale.US, "%.0f", monthExpense)}",
                                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                        spentByCat.filter { it.second > 0 }.forEach { (cat, amt) ->
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(chartColors[cat.colorIndex % chartColors.size])
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    "${cat.name}: $currencySymbol${String.format(Locale.US, "%.0f", amt)} (${((amt / totalSpent) * 100).toInt()}%)",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item { SectionLabel("Category Budgets (Tap + to add custom)") }
                    if (spentByCat.isEmpty()) {
                        item {
                            TonalSectionCard {
                                EmptyStateView(
                                    icon = Icons.Rounded.AccountBalanceWallet,
                                    title = "No expense categories",
                                    subtitle = "Add an expense category to start tracking budgets and category spending.",
                                    actionLabel = "Add Category",
                                    onAction = { showAddCategory = true }
                                )
                            }
                        }
                    } else item {
                        OemGroupedCard {
                            spentByCat.forEachIndexed { idx, (cat, spent) ->
                                BudgetRowContent(cat, spent, currencySymbol) { newLimit ->
                                    vm.updateCategoryBudget(cat, newLimit)
                                }
                                if (idx < spentByCat.lastIndex) OemGroupDivider()
                            }
                        }
                    }
                }

                3 -> {
                    if (bills.isEmpty()) {
                        item {
                            TonalSectionCard {
                                EmptyStateView(
                                    icon = Icons.Rounded.CheckCircle,
                                    title = "No bill reminders",
                                    subtitle = "Track recurring rent, internet, or utility bills and mark them paid to log expenses automatically.",
                                    actionLabel = "Add Bill",
                                    onAction = { showAddBill = true }
                                )
                            }
                        }
                    } else {
                        item {
                            OemGroupedCard {
                                bills.forEachIndexed { idx, bill ->
                                    val dueDate = Instant.ofEpochMilli(bill.triggerAtMillis).atZone(ZoneId.systemDefault())
                                        .format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(bill.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "Due $dueDate • ${if (bill.metadataText.isNotBlank()) "$currencySymbol${bill.metadataText}" else "No amount"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                val wId = wallets.firstOrNull()?.id
                                                val cId = categories.firstOrNull { it.type == "EXPENSE" }?.id
                                                vm.markBillPaid(bill, wId, cId)
                                            },
                                            shape = CircleShape,
                                            enabled = bill.isEnabled
                                        ) { Text(if (bill.isEnabled) "Mark Paid" else "Paid") }
                                        IconButton(onClick = { vm.deleteBill(bill) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete bill", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    if (idx < bills.lastIndex) OemGroupDivider()
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (goals.isEmpty()) {
                        item {
                            TonalSectionCard {
                                EmptyStateView(
                                    icon = Icons.Rounded.Savings,
                                    title = "No savings goals",
                                    subtitle = "Create a goal for an emergency fund or big purchase and track progress toward it.",
                                    actionLabel = "Add Goal",
                                    onAction = { showAddGoal = true }
                                )
                            }
                        }
                    } else {
                        items(goals, key = { it.id }) { goal ->
                            val pct = (goal.savedAmount / goal.targetAmount.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                            TonalSectionCard {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(goal.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "$currencySymbol${String.format(Locale.US, "%,.0f", goal.savedAmount)} of $currencySymbol${String.format(Locale.US, "%,.0f", goal.targetAmount)} (${(pct * 100).toInt()}%)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(onClick = { depositGoal = goal }, shape = CircleShape) { Text("+ Deposit") }
                                    IconButton(onClick = { vm.deleteSavingsGoal(goal) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete goal")
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                LinearProgressIndicator(
                                    progress = { pct },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape)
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
private fun BudgetRowContent(
    cat: ExpenseCategoryEntity,
    spent: Double,
    currencySymbol: String,
    onUpdateBudget: (Double) -> Unit
) {
    var editing by remember { mutableStateOf(false) }
    if (editing) {
        var limitText by remember { mutableStateOf(if (cat.monthlyBudget > 0) cat.monthlyBudget.toInt().toString() else "500") }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("${cat.name} Monthly Budget") },
            text = { NumField(limitText, { limitText = it }, "Limit ($currencySymbol)", Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(onClick = { onUpdateBudget(limitText.toDoubleOrNull() ?: 0.0); editing = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancel") } }
        )
    }

    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(cat.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    if (cat.monthlyBudget > 0) {
                        "$currencySymbol${String.format(Locale.US, "%.0f", spent)} / $currencySymbol${String.format(Locale.US, "%.0f", cat.monthlyBudget)} (${((spent / cat.monthlyBudget) * 100).toInt()}%)"
                    } else {
                        "$currencySymbol${String.format(Locale.US, "%.0f", spent)} spent • No budget set"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (cat.monthlyBudget > 0 && spent > cat.monthlyBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = { editing = true }) {
                Text(if (cat.monthlyBudget > 0) "Edit Limit" else "Set Budget")
            }
        }
        if (cat.monthlyBudget > 0) {
            Spacer(Modifier.height(6.dp))
            val ratio = (spent / cat.monthlyBudget).toFloat().coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = if (spent > cat.monthlyBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        }
    }
}
