package com.example.ui.search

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.AppletScaffold
import com.example.ui.components.EmptyStateView
import com.example.ui.components.OemGroupDivider
import com.example.ui.components.OemGroupedCard
import com.example.ui.components.OemSegmentedTabs
import com.example.ui.components.SectionLabel
import com.example.ui.components.pressable

private val searchFilters = listOf("All", "Tasks", "Notes", "Money", "Reminders")

private fun kindIcon(kind: SearchKind): ImageVector = when (kind) {
    SearchKind.TASK -> Icons.Rounded.Checklist
    SearchKind.NOTE -> Icons.Rounded.StickyNote2
    SearchKind.SHOPPING -> Icons.Rounded.ShoppingCart
    SearchKind.REMINDER -> Icons.Rounded.NotificationsActive
    SearchKind.DATE -> Icons.Rounded.Cake
    SearchKind.MONEY -> Icons.Rounded.AccountBalanceWallet
    SearchKind.APPLET -> Icons.Rounded.Apps
}

@Composable
private fun kindTint(kind: SearchKind): Color = when (kind) {
    SearchKind.TASK, SearchKind.SHOPPING -> MaterialTheme.colorScheme.primary
    SearchKind.NOTE, SearchKind.DATE -> MaterialTheme.colorScheme.tertiary
    SearchKind.REMINDER -> MaterialTheme.colorScheme.secondary
    SearchKind.MONEY -> MaterialTheme.colorScheme.primary
    SearchKind.APPLET -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
fun GlobalSearchScreen(
    onBack: () -> Unit,
    onOpenRoute: (String) -> Unit
) {
    val vm: GlobalSearchViewModel = viewModel()
    val data by vm.data.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var filterIndex by rememberSaveable { mutableIntStateOf(0) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    val allGroups = remember(data, query) { GlobalSearchEngine.search(data, query) }
    val groups = remember(allGroups, filterIndex) {
        when (filterIndex) {
            1 -> allGroups.filter { it.kind == SearchKind.TASK }
            2 -> allGroups.filter { it.kind == SearchKind.NOTE }
            3 -> allGroups.filter { it.kind == SearchKind.MONEY }
            4 -> allGroups.filter { it.kind == SearchKind.REMINDER || it.kind == SearchKind.DATE }
            else -> allGroups
        }
    }
    val totalHits = groups.sumOf { it.hits.size }

    AppletScaffold(title = "Search Everything", onBack = onBack) { mod ->
        LazyColumn(
            modifier = mod,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SearchPill(
                    query = query,
                    onQueryChange = { query = it },
                    focusRequester = focusRequester
                )
            }

            if (query.isBlank()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.Search,
                        title = "Search everything",
                        subtitle = "One field for tasks, notes, shopping items, reminders, important dates, money transactions and all 40+ tools."
                    )
                }
            } else {
                item {
                    OemSegmentedTabs(
                        options = searchFilters,
                        selectedIndex = filterIndex,
                        onSelect = { filterIndex = it }
                    )
                }

                if (totalHits == 0) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.Search,
                            title = "No results for \u201C$query\u201D",
                            subtitle = "Nothing saved matches that word. Try a shorter phrase, or clear the search to start again.",
                            actionLabel = "Clear search",
                            onAction = { query = "" }
                        )
                    }
                } else {
                    item {
                        Text(
                            text = "$totalHits ${if (totalHits == 1) "result" else "results"} for \u201C$query\u201D",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    groups.forEach { group ->
                        item(key = "header_${group.kind.name}") {
                            SectionLabel("${group.kind.label} \u00B7 ${group.hits.size}")
                        }
                        item(key = "group_${group.kind.name}") {
                            OemGroupedCard {
                                group.hits.forEachIndexed { idx, hit ->
                                    SearchResultRow(
                                        hit = hit,
                                        query = query,
                                        onClick = { onOpenRoute(hit.route) }
                                    )
                                    if (idx < group.hits.lastIndex) OemGroupDivider()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    focusRequester: FocusRequester
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("global_search_field")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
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
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = "Tasks, notes, money, tools\u2026",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    hit: SearchHit,
    query: String,
    onClick: () -> Unit
) {
    val tint = kindTint(hit.kind)
    val highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    val titleText = remember(hit.title, query, highlightColor) {
        highlight(hit.title, query, highlightColor)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(onClick = onClick, pressedScale = 0.985f)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .background(tint.copy(alpha = 0.14f), RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = kindIcon(hit.kind),
                contentDescription = hit.kind.label,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (hit.meta.isNotBlank()) {
                Text(
                    text = hit.meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
            contentDescription = null,
            modifier = Modifier.size(13.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        )
    }
}

/** Wraps every case-insensitive occurrence of [query] in [text] with a highlight span. */
private fun highlight(text: String, query: String, highlightColor: Color): AnnotatedString {
    if (query.isBlank()) return AnnotatedString(text)
    val lowerText = text.lowercase()
    val lowerQuery = query.lowercase()
    return buildAnnotatedString {
        var start = 0
        while (start <= text.length) {
            val index = lowerText.indexOf(lowerQuery, start)
            if (index < 0) {
                append(text.substring(start))
                break
            }
            append(text.substring(start, index))
            withStyle(SpanStyle(background = highlightColor, fontWeight = FontWeight.SemiBold)) {
                append(text.substring(index, index + query.length))
            }
            start = index + query.length
        }
    }
}
