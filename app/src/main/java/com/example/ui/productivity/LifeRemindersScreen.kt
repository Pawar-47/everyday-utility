package com.example.ui.productivity

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AppletScaffold
import com.example.ui.components.EmptyStateView
import com.example.ui.components.OemGroupDivider
import com.example.ui.components.OemGroupedCard
import com.example.ui.components.OemHeroCard
import com.example.ui.components.OemSegmentedTabs
import com.example.ui.components.TonalSectionCard
import com.example.ui.theme.JetBrainsMono
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class LifeReminderTab(val key: String, val label: String, val appletId: String) {
    MEDICATION("MEDICATION", "Meds", "life_meds"),
    WATER("WATER", "Water", "life_water"),
    WARRANTY("WARRANTY", "Warranty", "life_warranty"),
    SUBSCRIPTION("SUBSCRIPTION", "Renewals", "life_subscription"),
    DOCUMENT("DOCUMENT", "Docs", "life_document")
}

@Composable
fun LifeRemindersScreen(
    initialTabKey: String,
    vm: ProductivityViewModel,
    favoriteAppletIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val allReminders by vm.reminders.collectAsStateWithLifecycle()
    val waterStats by vm.waterStats.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }
    DeleteUndoSnackbar(vm, snackbarHost)

    var activeTab by remember(initialTabKey) {
        mutableStateOf(LifeReminderTab.entries.firstOrNull { it.key == initialTabKey } ?: LifeReminderTab.MEDICATION)
    }
    var showAdd by remember { mutableStateOf(false) }

    var hasNotifPerm by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasNotifPerm = it
    }

    val filtered = remember(allReminders, activeTab) {
        allReminders.filter { it.category == activeTab.key }
    }

    if (showAdd) {
        val metaLabel = when (activeTab) {
            LifeReminderTab.MEDICATION -> "Dosage (e.g., 1 tablet after meal)"
            LifeReminderTab.WATER -> "Cup size note (e.g., 250 ml)"
            LifeReminderTab.WARRANTY -> "Store / Serial ref"
            LifeReminderTab.SUBSCRIPTION -> "Price & plan (e.g., $9.99/mo)"
            LifeReminderTab.DOCUMENT -> "Doc number / authority"
        }
        ReminderCreateDialog(
            category = activeTab.key,
            metadataLabel = metaLabel,
            onDismiss = { showAdd = false },
            onSave = { title, notes, triggerMillis, rec, meta ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPerm) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                vm.saveReminder(title, notes, activeTab.key, triggerMillis, rec, 2, meta)
                showAdd = false
            }
        )
    }

    AppletScaffold(
        title = "Personal Care & Expiry",
        onBack = onBack,
        isFavorite = activeTab.appletId in favoriteAppletIds,
        onToggleFavorite = { onToggleFavorite(activeTab.appletId) },
        snackbarHostState = snackbarHost,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add ${activeTab.label}")
            }
        }
    ) { mod ->
        LazyColumn(
            modifier = mod,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                OemSegmentedTabs(
                    options = LifeReminderTab.entries.map { it.label },
                    selectedIndex = LifeReminderTab.entries.indexOf(activeTab),
                    onSelect = { idx -> activeTab = LifeReminderTab.entries[idx] }
                )
            }

            if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    TonalSectionCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Enable notifications to receive timely local alerts.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                Text("Allow")
                            }
                        }
                    }
                }
            }

            if (activeTab == LifeReminderTab.WATER) {
                item {
                    val (consumed, goal) = waterStats
                    val progress = (consumed.toFloat() / goal.coerceAtLeast(1)).coerceIn(0f, 1f)
                    var intervalHrs by remember { mutableIntStateOf(2) }
                    OemHeroCard {
                        Text(
                            "TODAY'S HYDRATION",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                "$consumed / $goal ml",
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { vm.addWaterIntake(250) },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) { Text("+250 ml") }
                            OutlinedButton(
                                onClick = { vm.addWaterIntake(500) },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) { Text("+500 ml") }
                            TextButton(onClick = { vm.addWaterIntake(-250) }) { Text("-250") }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val intervals = listOf(1, 2, 3)
                            OemSegmentedTabs(
                                options = intervals.map { "Every ${it}h" },
                                selectedIndex = intervals.indexOf(intervalHrs),
                                onSelect = { intervalHrs = intervals[it] },
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPerm) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                vm.saveReminder(
                                    title = "Drink Water",
                                    notes = "Stay hydrated",
                                    category = "WATER",
                                    triggerAtMillis = System.currentTimeMillis() + intervalHrs * 3600_000L,
                                    recurrence = "INTERVAL_HOURS",
                                    intervalHours = intervalHrs,
                                    metadataText = "Every ${intervalHrs}h"
                                )
                            }) {
                                Text("Set Alert")
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    val (icon, title, sub) = when (activeTab) {
                        LifeReminderTab.MEDICATION -> Triple(Icons.Rounded.Medication, "No medication reminders", "Keep simple daily dose times with optional dosage notes.")
                        LifeReminderTab.WATER -> Triple(Icons.Rounded.WaterDrop, "No water alerts scheduled", "Use 'Set Alert' above or + to schedule hydration nudges.")
                        LifeReminderTab.WARRANTY -> Triple(Icons.Rounded.Shield, "No warranty expiries", "Add appliance or electronics warranty end dates to get alerted early.")
                        LifeReminderTab.SUBSCRIPTION -> Triple(Icons.Rounded.Repeat, "No subscription renewals", "Track upcoming monthly or yearly renewals before they bill.")
                        LifeReminderTab.DOCUMENT -> Triple(Icons.Rounded.Description, "No document expiries", "Track passport, ID card, or driver's license expiry dates.")
                    }
                    TonalSectionCard {
                        EmptyStateView(icon = icon, title = title, subtitle = sub)
                    }
                }
            } else {
                item {
                    val todayEpoch = LocalDate.now().toEpochDay()
                    OemGroupedCard {
                        filtered.forEachIndexed { idx, rem ->
                            val daysLeft = ChronoUnit.DAYS.between(
                                LocalDate.now(),
                                Instant.ofEpochMilli(rem.triggerAtMillis).atZone(ZoneId.systemDefault()).toLocalDate()
                            )
                            ReminderGroupedRow(
                                reminder = rem,
                                onToggle = { vm.toggleReminderEnabled(rem) },
                                onDelete = { vm.deleteReminder(rem) },
                                extraAction = {
                                    if (activeTab == LifeReminderTab.MEDICATION) {
                                        val takenToday = rem.lastCompletedEpochDay == todayEpoch
                                        TextButton(onClick = { vm.markReminderCompletedToday(rem) }) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                                            Text(if (takenToday) "Taken today" else "Mark taken today")
                                        }
                                    } else if (activeTab in listOf(LifeReminderTab.WARRANTY, LifeReminderTab.SUBSCRIPTION, LifeReminderTab.DOCUMENT)) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (daysLeft <= 14) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                                            modifier = Modifier.padding(top = 6.dp)
                                        ) {
                                            Text(
                                                text = when {
                                                    daysLeft < 0 -> "Expired ${-daysLeft}d ago"
                                                    daysLeft == 0L -> "Due today"
                                                    else -> "In $daysLeft days"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            )
                            if (idx < filtered.lastIndex) OemGroupDivider()
                        }
                    }
                }
            }
        }
    }
}
