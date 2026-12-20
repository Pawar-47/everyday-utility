package com.example.ui.weeklyreview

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.applets.AppletRegistry
import com.example.ui.components.AppletScaffold
import com.example.ui.components.EmptyStateView
import com.example.ui.components.OemHeroCard
import com.example.ui.components.SectionLabel
import com.example.ui.components.TonalSectionCard
import com.example.ui.components.copyToClipboard
import com.example.ui.theme.CatIslamicTint
import com.example.ui.theme.CatMoneyTint
import com.example.ui.theme.CatProductivityTint
import com.example.ui.theme.CatSensorTint
import com.example.ui.theme.JetBrainsMono
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun WeeklyReviewScreen(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenRoute: (String) -> Unit,
    onBack: () -> Unit
) {
    val vm: WeeklyReviewViewModel = viewModel()
    val data by vm.data.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val today = LocalDate.now()
    var weeksAgo by rememberSaveable { mutableStateOf(0) }

    val (start, end) = remember(today, weeksAgo) { WeeklyReviewEngine.window(today, weeksAgo) }
    val review = remember(data, start, end, today) {
        WeeklyReviewEngine.build(
            start = start,
            end = end,
            today = today,
            tasks = data.tasks,
            habits = data.habits,
            reminders = data.reminders,
            transactions = data.transactions,
            categories = data.categories,
            waterHistory = data.prefs.waterHistory,
            waterGoalMl = data.prefs.waterGoalMl
        )
    }
    val currency = data.prefs.currencySymbol
    val rangeLabel = remember(start, end) { formatRange(start, end) }
    val summaryText = remember(review, currency, rangeLabel) { buildSummary(review, currency, rangeLabel) }

    AppletScaffold(
        title = "Weekly Review",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        LazyColumn(
            modifier = mod,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                OemHeroCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { weeksAgo++ }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous week")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (weeksAgo == 0) "LAST 7 DAYS" else "${weeksAgo + 1} WEEKS AGO",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = rangeLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                        IconButton(onClick = { if (weeksAgo > 0) weeksAgo-- }, enabled = weeksAgo > 0) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next week",
                                tint = if (weeksAgo > 0) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            value = "${review.tasksDone}",
                            label = "Tasks done",
                            tint = CatProductivityTint,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            value = "${review.habitCheckIns}",
                            label = "Habit check-ins",
                            tint = CatSensorTint,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            value = formatMoney(review.netMoney, currency),
                            label = if (review.netMoney >= 0) "Net saved" else "Net spent",
                            tint = CatMoneyTint,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { copyToClipboard(context, "Weekly review", summaryText) },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Copy summary")
                }
            }

            item { SectionLabel("Productivity") }
            item {
                ReviewSectionCard(
                    icon = Icons.Rounded.Checklist,
                    tint = CatProductivityTint,
                    title = "Tasks",
                    summary = if (review.tasksDone + review.tasksOpen == 0) {
                        "Nothing on your list yet."
                    } else {
                        "${review.tasksDone} done \u00B7 ${review.tasksOpen} open \u00B7 ${review.tasksAdded} added this week"
                    },
                    progress = if (review.tasksDone + review.tasksOpen == 0) 0f
                    else review.tasksDone.toFloat() / (review.tasksDone + review.tasksOpen),
                    emptyTitle = "No tasks yet",
                    emptySubtitle = "Add your first task and next week's review will show what you finished.",
                    emptyAction = "Open Tasks",
                    onEmptyAction = { onOpenRoute(AppletRegistry.routeWithFocus("applet/todo", null)) },
                    isEmpty = review.tasksDone + review.tasksOpen == 0
                )
            }
            item {
                ReviewSectionCard(
                    icon = Icons.Rounded.Repeat,
                    tint = CatProductivityTint,
                    title = "Habits",
                    summary = if (review.habitsTracked == 0) {
                        "No habits tracked yet."
                    } else {
                        "${review.habitCheckIns} of ${review.habitPossible} check-ins \u00B7 best streak ${review.bestStreak} ${if (review.bestStreak == 1) "day" else "days"}"
                    },
                    progress = if (review.habitPossible == 0) 0f
                    else (review.habitCheckIns.toFloat() / review.habitPossible).coerceIn(0f, 1f),
                    emptyTitle = "No habits tracked",
                    emptySubtitle = "Create a habit and check in daily to see your weekly consistency here.",
                    emptyAction = "Open Habits",
                    onEmptyAction = { onOpenRoute("applet/habits") },
                    isEmpty = review.habitsTracked == 0
                )
            }

            item { SectionLabel("Money") }
            item {
                ReviewSectionCard(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    tint = CatMoneyTint,
                    title = "Spending",
                    summary = if (review.moneyIn == 0.0 && review.moneyOut == 0.0) {
                        "No transactions recorded this week."
                    } else {
                        buildString {
                            append("In ${formatMoney(review.moneyIn, currency)} \u00B7 Out ${formatMoney(review.moneyOut, currency)}")
                            review.topCategoryName?.let {
                                append(" \u00B7 Top: $it (${formatMoney(review.topCategoryAmount, currency)})")
                            }
                        }
                    },
                    progress = if (review.moneyIn + review.moneyOut == 0.0) 0f
                    else (review.moneyOut / (review.moneyIn + review.moneyOut)).toFloat().coerceIn(0f, 1f),
                    emptyTitle = "No money activity",
                    emptySubtitle = "Log an expense or income this week to see where your money went.",
                    emptyAction = "Open Money",
                    onEmptyAction = { onOpenRoute("applet/expense_tracker") },
                    isEmpty = review.moneyIn == 0.0 && review.moneyOut == 0.0
                )
            }

            item { SectionLabel("Reminders & Water") }
            item {
                ReviewSectionCard(
                    icon = Icons.Rounded.NotificationsActive,
                    tint = CatIslamicTint,
                    title = "Reminders",
                    summary = if (review.remindersActive == 0 && review.remindersCompleted == 0) {
                        "No reminders set up."
                    } else {
                        "${review.remindersCompleted} marked done \u00B7 ${review.remindersActive} still active"
                    },
                    progress = if (review.remindersActive == 0) 0f
                    else (review.remindersCompleted.toFloat() / review.remindersActive).coerceIn(0f, 1f),
                    emptyTitle = "No reminders",
                    emptySubtitle = "Schedule reminders for the things you keep forgetting and track them here.",
                    emptyAction = "Open Reminders",
                    onEmptyAction = { onOpenRoute(AppletRegistry.routeWithFocus("applet/reminders", null)) },
                    isEmpty = review.remindersActive == 0 && review.remindersCompleted == 0
                )
            }
            item {
                ReviewSectionCard(
                    icon = Icons.Rounded.WaterDrop,
                    tint = CatSensorTint,
                    title = "Water",
                    summary = if (review.waterDaysLogged == 0) {
                        "No water logged in this week."
                    } else {
                        "${formatLitres(review.waterAverageMl)} average per day \u00B7 ${review.waterDaysLogged} ${if (review.waterDaysLogged == 1) "day" else "days"} logged \u00B7 goal ${formatLitres(review.waterGoalMl)}"
                    },
                    progress = if (review.waterGoalMl <= 0) 0f
                    else (review.waterAverageMl.toFloat() / review.waterGoalMl).coerceIn(0f, 1f),
                    emptyTitle = "No water data",
                    emptySubtitle = "Log your water intake and daily averages will appear in next week's review.",
                    emptyAction = "Log Water",
                    onEmptyAction = { onOpenRoute("applet/life_reminders/WATER") },
                    isEmpty = review.waterDaysLogged == 0
                )
            }
        }
    }
}

@Composable
private fun StatTile(
    value: String,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                fontWeight = FontWeight.Bold,
                color = tint,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun ReviewSectionCard(
    icon: ImageVector,
    tint: Color,
    title: String,
    summary: String,
    progress: Float,
    emptyTitle: String,
    emptySubtitle: String,
    emptyAction: String,
    onEmptyAction: () -> Unit,
    isEmpty: Boolean
) {
    TonalSectionCard {
        if (isEmpty) {
            EmptyStateView(
                icon = icon,
                title = emptyTitle,
                subtitle = emptySubtitle,
                actionLabel = emptyAction,
                onAction = onEmptyAction
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(tint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
            )
        }
    }
}

private fun formatRange(start: LocalDate, end: LocalDate): String {
    val sameYear = start.year == end.year
    val startFmt = DateTimeFormatter.ofPattern(if (sameYear) "MMM d" else "MMM d, yyyy", Locale.US)
    val endFmt = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
    return "${start.format(startFmt)} \u2013 ${end.format(endFmt)}"
}

private fun formatMoney(value: Double, currency: String): String =
    "$currency${String.format(Locale.US, "%,.2f", value)}"

private fun formatLitres(ml: Int): String =
    String.format(Locale.US, "%.1f L", ml / 1000.0)

private fun buildSummary(review: WeeklyReview, currency: String, range: String): String = buildString {
    appendLine("Weekly review \u2014 $range")
    appendLine("\u2022 Tasks: ${review.tasksDone} done, ${review.tasksOpen} open (${review.tasksAdded} added)")
    appendLine("\u2022 Habits: ${review.habitCheckIns} check-ins, best streak ${review.bestStreak} days")
    append("\u2022 Money: in ${formatMoney(review.moneyIn, currency)}, out ${formatMoney(review.moneyOut, currency)}")
    review.topCategoryName?.let { append(", top category $it") }
    appendLine()
    appendLine("\u2022 Reminders: ${review.remindersCompleted} done, ${review.remindersActive} active")
    append("\u2022 Water: ${formatLitres(review.waterAverageMl)} average over ${review.waterDaysLogged} days")
}
