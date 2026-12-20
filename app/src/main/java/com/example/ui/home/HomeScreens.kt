package com.example.ui.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.UserPreferencesState
import com.example.ui.applets.AppletCategory
import com.example.ui.applets.AppletMeta
import com.example.ui.applets.AppletRegistry
import com.example.ui.components.AppletScaffold
import com.example.ui.components.EmptyStateView
import com.example.ui.components.OemGroupDivider
import com.example.ui.components.OemGroupedCard
import com.example.ui.components.OemHeroCard
import com.example.ui.components.OemSegmentedTabs
import com.example.ui.components.SectionLabel
import com.example.ui.components.TonalSectionCard
import com.example.ui.components.pressable
import com.example.ui.theme.CatCalculatorTint
import com.example.ui.theme.CatCareTint
import com.example.ui.theme.CatHouseholdTint
import com.example.ui.theme.CatIslamicTint
import com.example.ui.theme.CatMoneyTint
import com.example.ui.theme.CatProductivityTint
import com.example.ui.theme.CatSensorTint
import com.example.ui.theme.CatUtilityTint
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

fun categoryAccentColor(category: AppletCategory): Color = when (category) {
    AppletCategory.PRODUCTIVITY -> CatProductivityTint
    AppletCategory.CALCULATORS -> CatCalculatorTint
    AppletCategory.MONEY -> CatMoneyTint
    AppletCategory.NAVIGATION -> CatSensorTint
    AppletCategory.ISLAMIC -> CatIslamicTint
    AppletCategory.UTILITIES -> CatUtilityTint
    AppletCategory.HOUSEHOLD -> CatHouseholdTint
    AppletCategory.REMINDERS -> CatCareTint
}

@Composable
fun HomeScreen(
    prefs: UserPreferencesState,
    overview: DailyOverviewUi,
    onOpenApplet: (AppletMeta) -> Unit,
    onOpenCategory: (AppletCategory) -> Unit,
    onOpenSearch: () -> Unit
) {
    val favorites = remember(prefs.favoriteAppletIds) {
        prefs.favoriteAppletIds.mapNotNull { AppletRegistry.findById(it) }
    }
    val recents = remember(prefs.recentAppletIds, prefs.favoriteAppletIds) {
        prefs.recentAppletIds
            .filter { it !in prefs.favoriteAppletIds }
            .mapNotNull { AppletRegistry.findById(it) }
            .take(5)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Brand masthead: a full-width emerald panel carrying greeting, date and search.
        item {
            val now = LocalDate.now()
            val todayLabel = remember { now.format(DateTimeFormatter.ofPattern("EEEE, MMMM d")) }
            val greeting = remember {
                val hour = java.time.LocalTime.now().hour
                when {
                    hour < 5 -> "Good night"
                    hour < 12 -> "Good morning"
                    hour < 17 -> "Good afternoon"
                    hour < 21 -> "Good evening"
                    else -> "Good night"
                }
            }
            val onHeader = MaterialTheme.colorScheme.onPrimary
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
                                )
                            )
                        )
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.32f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(onHeader)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "EVERYDAY",
                                style = MaterialTheme.typography.labelSmall,
                                color = onHeader,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp
                            )
                        }
                        if (overview.hijriLabel.isNotBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = onHeader.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = overview.hijriLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = onHeader,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.8).sp,
                        color = onHeader
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = todayLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = onHeader.copy(alpha = 0.78f)
                    )
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        shape = CircleShape,
                        color = onHeader.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(CircleShape)
                            .pressable(onClick = onOpenSearch, pressedScale = 0.98f)
                            .testTag("home_search_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search",
                                tint = onHeader,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Search everything…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = onHeader.copy(alpha = 0.82f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(shape = CircleShape, color = onHeader.copy(alpha = 0.18f)) {
                                Text(
                                    text = "Go",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = onHeader,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Today At A Glance Hero Card
        item {
            DailyOverviewHero(
                overview = overview,
                onTapTasks = { AppletRegistry.findById("todo")?.let(onOpenApplet) },
                onTapPrayer = { AppletRegistry.findById("prayer_times")?.let(onOpenApplet) },
                onTapWater = { AppletRegistry.findById("life_water")?.let(onOpenApplet) }
            )
        }

        // Pinned Favorites (Compact 3-column squircle launchers)
        if (favorites.isNotEmpty()) {
            item {
                SectionLabel("Pinned Favorites")
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    favorites.chunked(3).forEach { triplet ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            triplet.forEach { applet ->
                                QuickSquircleTile(
                                    applet = applet,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onOpenApplet(applet) }
                                )
                            }
                            repeat(3 - triplet.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Recently Used Horizontal Strip
        if (recents.isNotEmpty()) {
            item {
                SectionLabel("Recently Used")
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(recents, key = { it.id }) { applet ->
                        val tint = categoryAccentColor(applet.category)
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(
                                width = 0.8.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .clip(CircleShape)
                                .pressable(onClick = { onOpenApplet(applet) }, pressedScale = 0.95f)
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 8.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(tint.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = applet.icon,
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = applet.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // 8 Organized Utility Categories (Clean 2-column OEM grid)
        item {
            SectionLabel("Categories")
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppletCategory.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { cat ->
                            CategoryTile(
                                category = cat,
                                count = AppletRegistry.byCategory(cat).size,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenCategory(cat) }
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun OemSearchPill(
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                Text(
                    text = "Search",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun DailyOverviewHero(
    overview: DailyOverviewUi,
    onTapTasks: () -> Unit,
    onTapPrayer: () -> Unit,
    onTapWater: () -> Unit
) {
    val totalTasks = overview.openTasksCount + overview.completedTasksCount
    val taskProgress = if (totalTasks == 0) 0f
    else overview.completedTasksCount.toFloat() / totalTasks
    val waterProgress = if (overview.waterGoalMl <= 0) 0f
    else (overview.waterMl.toFloat() / overview.waterGoalMl).coerceIn(0f, 1f)

    OemHeroCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "NEXT PRAYER",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Mosque,
                        contentDescription = null,
                        tint = CatIslamicTint,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (overview.nextPrayerLabel.isBlank()) "Prayer times" else overview.nextPrayerLabel,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                border = androidx.compose.foundation.BorderStroke(
                    width = 0.8.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                ),
                modifier = Modifier
                    .clip(CircleShape)
                    .pressable(onClick = onTapPrayer, pressedScale = 0.94f)
            ) {
                Text(
                    text = overview.nextPrayerTime.ifBlank { "--:--" },
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider(
            thickness = 0.7.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )
        Spacer(Modifier.height(14.dp))

        HeroProgressRow(
            icon = Icons.Rounded.CheckCircle,
            tint = CatProductivityTint,
            title = "Tasks",
            detail = if (totalTasks == 0) "Nothing added yet" else "${overview.completedTasksCount} of $totalTasks done \u00B7 ${overview.openTasksCount} left",
            progress = taskProgress,
            onClick = onTapTasks
        )
        Spacer(Modifier.height(12.dp))
        HeroProgressRow(
            icon = Icons.Rounded.WaterDrop,
            tint = CatSensorTint,
            title = "Water",
            detail = "${overview.waterMl} of ${overview.waterGoalMl} ml",
            progress = waterProgress,
            onClick = onTapWater
        )
    }
}

@Composable
private fun HeroProgressRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    detail: String,
    progress: Float,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .pressable(onClick = onClick, pressedScale = 0.98f)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape),
                color = tint,
                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
private fun QuickSquircleTile(
    applet: AppletMeta,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tint = categoryAccentColor(applet.category)
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .pressable(onClick = onClick)
            .testTag("quick_tile_${applet.id}"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            width = 0.8.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(tint.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = applet.icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = applet.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CategoryTile(
    category: AppletCategory,
    count: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tint = categoryAccentColor(category)
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .pressable(onClick = onClick)
            .testTag("category_tile_${category.id}"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            width = 0.8.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tint.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                        contentDescription = null,
                        modifier = Modifier.size(11.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = category.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = category.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AppletGroupedRow(
    applet: AppletMeta,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: (() -> Unit)? = null
) {
    val tint = categoryAccentColor(applet.category)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(onClick = onClick, pressedScale = 0.985f)
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag("applet_row_${applet.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = applet.icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = applet.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = applet.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (applet.requirementNote != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = applet.requirementNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        if (onToggleFavorite != null) {
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                    contentDescription = if (isFavorite) "Unfavorite" else "Favorite",
                    tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
fun ExploreScreen(
    prefs: UserPreferencesState,
    onOpenApplet: (AppletMeta) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenSearch: () -> Unit
) {
    var selectedCategory by rememberSaveable { mutableStateOf<AppletCategory?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "All Utilities",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))
            OemSearchPill(
                placeholder = "Search everything you have saved…",
                onClick = onOpenSearch,
                modifier = Modifier.testTag("explore_search_bar")
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OemCategoryPill(
                    label = "All",
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null }
                )
                AppletCategory.entries.forEach { cat ->
                    OemCategoryPill(
                        label = cat.title,
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat }
                    )
                }
            }
        }

        val categoriesToShow = selectedCategory?.let { listOf(it) } ?: AppletCategory.entries
        items(categoriesToShow, key = { it.id }) { cat ->
            val applets = AppletRegistry.byCategory(cat)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(cat.title)
                OemGroupedCard {
                    applets.forEachIndexed { idx, applet ->
                        AppletGroupedRow(
                            applet = applet,
                            isFavorite = applet.id in prefs.favoriteAppletIds,
                            onClick = { onOpenApplet(applet) },
                            onToggleFavorite = { onToggleFavorite(applet.id) }
                        )
                        if (idx < applets.lastIndex) OemGroupDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun OemCategoryPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
        )
    }
}

@Composable
fun CategoryDetailScreen(
    category: AppletCategory,
    prefs: UserPreferencesState,
    onBack: () -> Unit,
    onOpenApplet: (AppletMeta) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val applets = remember(category) { AppletRegistry.byCategory(category) }
    val tint = categoryAccentColor(category)

    AppletScaffold(title = category.title, onBack = onBack) { mod ->
        LazyColumn(
            modifier = mod,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                OemHeroCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(tint.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = category.icon,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${applets.size} Built-in Utilities",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = category.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            item {
                OemGroupedCard {
                    applets.forEachIndexed { idx, applet ->
                        AppletGroupedRow(
                            applet = applet,
                            isFavorite = applet.id in prefs.favoriteAppletIds,
                            onClick = { onOpenApplet(applet) },
                            onToggleFavorite = { onToggleFavorite(applet.id) }
                        )
                        if (idx < applets.lastIndex) OemGroupDivider()
                    }
                }
            }
        }
    }
}

@Composable
fun FavoritesScreen(
    prefs: UserPreferencesState,
    onOpenApplet: (AppletMeta) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenSearch: () -> Unit
) {
    val favorites = remember(prefs.favoriteAppletIds) {
        prefs.favoriteAppletIds.mapNotNull { AppletRegistry.findById(it) }
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Favorites",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Tap the star inside any tool to pin or unpin it here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (favorites.isEmpty()) {
            item {
                TonalSectionCard {
                    EmptyStateView(
                        icon = Icons.Rounded.Star,
                        title = "No pinned favorites yet",
                        subtitle = "Pick the tools you open every day: tap the star beside any tool and it will wait for you here.",
                        actionLabel = "Find a tool",
                        onAction = onOpenSearch
                    )
                }
            }
        } else {
            item {
                OemGroupedCard {
                    favorites.forEachIndexed { idx, applet ->
                        AppletGroupedRow(
                            applet = applet,
                            isFavorite = true,
                            onClick = { onOpenApplet(applet) },
                            onToggleFavorite = { onToggleFavorite(applet.id) }
                        )
                        if (idx < favorites.lastIndex) OemGroupDivider()
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    prefs: UserPreferencesState,
    viewModel: HomeViewModel,
    backupStatus: String?,
    backupInProgress: Boolean,
    backupError: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.generateBackupJson()
                    withContext(Dispatchers.IO) {
                        val stream = checkNotNull(context.contentResolver.openOutputStream(uri)) { "Cannot open destination" }
                        stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                    }
                    json.toByteArray(Charsets.UTF_8).size
                }.onSuccess { bytes ->
                    viewModel.setBackupStatus("Backup saved (${bytes / 1024} KB). Store this file somewhere safe; you can restore it from here anytime.")
                }.onFailure {
                    viewModel.setBackupStatus("Export failed: ${it.message ?: "Unknown error"}. Your data is still on this device. Try a different folder or filename.", isError = true)
                }
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        val stream = checkNotNull(context.contentResolver.openInputStream(uri)) { "Cannot open backup" }
                        stream.bufferedReader().use { reader ->
                            val text = StringBuilder()
                            val buffer = CharArray(8192)
                            while (true) {
                                val read = reader.read(buffer)
                                if (read < 0) break
                                require(text.length + read <= 10_000_000) { "Backup exceeds the import size limit." }
                                text.append(buffer, 0, read)
                            }
                            require(text.isNotBlank()) { "Backup file is empty." }
                            text.toString()
                        }
                    }
                }.onSuccess { text ->
                    pendingRestoreJson = text
                }.onFailure {
                    viewModel.setBackupStatus("Unable to read backup: ${it.message ?: "Unknown error"}. Nothing on this device was changed. Pick the original JSON export file.", isError = true)
                }
            }
        }
    }

    if (pendingRestoreJson != null) {
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            title = { Text("Restore Local Backup?") },
            text = {
                Text("Restoring replaces your current tasks, notes, shopping items, reminders, habits, and money records with the backup file. This cannot be undone. If you are unsure, cancel and export a backup of your current data first.")
            },
            confirmButton = {
                Button(onClick = {
                    val json = pendingRestoreJson!!
                    pendingRestoreJson = null
                    viewModel.restoreFromJson(json)
                }) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreJson = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
        }

        // Appearance Group
        item {
            SectionLabel("Appearance")
            Spacer(Modifier.height(6.dp))
            OemGroupedCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.DarkMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text("Theme Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(12.dp))
                    OemSegmentedTabs(
                        options = listOf("System", "Light", "Dark"),
                        selectedIndex = ThemeMode.entries.indexOf(prefs.themeMode).coerceAtLeast(0),
                        onSelect = { idx -> viewModel.setThemeMode(ThemeMode.entries[idx]) }
                    )
                }
                OemGroupDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Dynamic Wallpaper Color", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                            Text(
                                "Adapt palette from wallpaper (Android 12+)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = prefs.dynamicColor,
                        onCheckedChange = { viewModel.setDynamicColor(it) }
                    )
                }
            }
        }

        // Currency Symbol Group
        item {
            SectionLabel("Regional")
            Spacer(Modifier.height(6.dp))
            TonalSectionCard {
                Text("Default Currency Symbol", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                val symbols = listOf("$", "€", "£", "₹", "₨", "AED", "SAR", "¥")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(symbols) { sym ->
                        val selected = prefs.currencySymbol == sym
                        Surface(
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { viewModel.setCurrencySymbol(sym) }
                        ) {
                            Text(
                                text = sym,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }

        // Local Backup & Restore
        item {
            SectionLabel("Backup & Privacy")
            Spacer(Modifier.height(6.dp))
            OemGroupedCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(CatCalculatorTint.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Backup,
                                contentDescription = null,
                                tint = CatCalculatorTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text("Local Backup & Restore", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Your tasks, notes, reminders, habits, and money records stay strictly on device. Export a JSON snapshot anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val dateStr = LocalDate.now().toString()
                                exportLauncher.launch("everyday-backup-$dateStr.json")
                            },
                            enabled = !backupInProgress,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (backupInProgress) "Working…" else "Export")
                        }
                        OutlinedButton(
                            onClick = { restoreLauncher.launch(arrayOf("application/json", "text/plain")) },
                            enabled = !backupInProgress,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }
                    AnimatedVisibility(visible = backupStatus != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = if (backupError) MaterialTheme.colorScheme.errorContainer
                            else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = backupStatus.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (backupError) MaterialTheme.colorScheme.onErrorContainer
                                    else MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { viewModel.clearBackupStatus() }) {
                                    Text("Dismiss")
                                }
                            }
                        }
                    }
                }
                OemGroupDivider()
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Offline-First & Private", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "No accounts or cloud tracking. Camera, Location, and Notifications are requested only when you launch a tool that requires them.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Build identity — lets you confirm which build is installed.
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Everyday ${com.example.BuildConfig.VERSION_NAME} (build ${com.example.BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
