package com.example.ui.utilities

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.RingtoneManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.ExpressionEvaluator
import com.example.domain.randomIntegers
import com.example.domain.ReferenceData
import com.example.domain.UnitCategory
import com.example.domain.UnitConverterEngine
import com.example.ui.calculators.KeyValueRow
import com.example.ui.calculators.NumField
import com.example.ui.calculators.ResultBanner
import com.example.ui.components.AppletScaffold
import com.example.ui.components.OemGroupDivider
import com.example.ui.components.OemGroupedCard
import com.example.ui.components.OemHeroCard
import com.example.ui.components.OemSegmentedTabs
import com.example.ui.components.SectionLabel
import com.example.ui.components.TonalSectionCard
import com.example.ui.components.copyToClipboard
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.log2

// ---------- 1. PASSWORD, RNG, DICE & COIN ----------
@Composable
fun PasswordRandomScreen(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) } // 0=Password, 1=Random Number, 2=Dice & Coin

    AppletScaffold(
        title = "Password & Random Lab",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        LazyColumn(modifier = mod, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                OemSegmentedTabs(
                    options = listOf("Password", "Random", "Dice & Coin"),
                    selectedIndex = tab,
                    onSelect = { tab = it }
                )
            }

            when (tab) {
                0 -> item {
                    var length by remember { mutableIntStateOf(16) }
                    var upper by remember { mutableStateOf(true) }
                    var lower by remember { mutableStateOf(true) }
                    var digits by remember { mutableStateOf(true) }
                    var symbols by remember { mutableStateOf(true) }
                    var noAmbiguous by remember { mutableStateOf(true) }

                    fun generate(): String {
                        val rng = SecureRandom()
                        var pool = ""
                        if (upper) pool += "ABCDEFGHJKLMNPQRSTUVWXYZ" + if (!noAmbiguous) "IO" else ""
                        if (lower) pool += "abcdefghijkmnopqrstuvwxyz" + if (!noAmbiguous) "l" else ""
                        if (digits) pool += "23456789" + if (!noAmbiguous) "01" else ""
                        if (symbols) pool += "!@#$%^&*-_+=?"
                        if (pool.isEmpty()) pool = "abcdefghijkmnopqrstuvwxyz23456789"
                        return (1..length).map { pool[rng.nextInt(pool.length)] }.joinToString("")
                    }

                    var password by remember { mutableStateOf(generate()) }
                    val poolSize = (if (upper) 24 else 0) + (if (lower) 25 else 0) + (if (digits) 8 else 0) + (if (symbols) 13 else 0)
                    val entropy = if (poolSize > 1) length * log2(poolSize.toDouble()) else 0.0

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OemHeroCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = password,
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    modifier = Modifier.size(40.dp).clip(CircleShape).clickable {
                                        copyToClipboard(context, "Password", password, sensitive = true)
                                    }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy password", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)) {
                                Text(
                                    "Entropy ~${entropy.toInt()} bits • ${if (entropy >= 80) "Very Strong" else if (entropy >= 55) "Strong" else "Moderate"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }

                        TonalSectionCard {
                            Text("Length: $length", style = MaterialTheme.typography.labelLarge)
                            Slider(value = length.toFloat(), onValueChange = { length = it.toInt(); password = generate() }, valueRange = 8f..48f)

                            ToggleLine("Uppercase (A–Z)", upper) { upper = it; password = generate() }
                            ToggleLine("Lowercase (a–z)", lower) { lower = it; password = generate() }
                            ToggleLine("Numbers (0–9)", digits) { digits = it; password = generate() }
                            ToggleLine("Symbols (!@#\$%)", symbols) { symbols = it; password = generate() }
                            ToggleLine("Avoid ambiguous (0, O, 1, l, I)", noAmbiguous) { noAmbiguous = it; password = generate() }

                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { password = generate() }, shape = CircleShape, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Generate New Password")
                            }
                        }
                    }
                }

                1 -> item {
                    var minStr by remember { mutableStateOf("1") }
                    var maxStr by remember { mutableStateOf("100") }
                    var countStr by remember { mutableStateOf("5") }
                    var unique by remember { mutableStateOf(true) }
                    var results by remember { mutableStateOf(listOf<Int>()) }
                    var randomError by remember { mutableStateOf(false) }

                    TonalSectionCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField(minStr, { minStr = it }, "Min", Modifier.weight(1f))
                            NumField(maxStr, { maxStr = it }, "Max", Modifier.weight(1f))
                            NumField(countStr, { countStr = it }, "Count", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        ToggleLine("Unique values (no duplicates)", unique) { unique = it }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val min = minStr.toIntOrNull()
                                val max = maxStr.toIntOrNull()
                                val count = countStr.toIntOrNull()
                                val valid = min != null && max != null && count != null && min <= max &&
                                    count in 1..50 && (!unique || count.toLong() <= max.toLong() - min + 1)
                                if (valid) {
                                    results = randomIntegers(checkNotNull(min), checkNotNull(max), checkNotNull(count), unique, SecureRandom())
                                    randomError = false
                                } else {
                                    results = emptyList()
                                    randomError = true
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Generate Numbers")
                        }
                        if (randomError) {
                            Text("Enter whole-number bounds and a count from 1 to 50. For unique results, the range must contain at least that many numbers.", color = MaterialTheme.colorScheme.error)
                        }
                        if (results.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            ResultBanner("Results", results.joinToString(", "))
                        }
                    }
                }

                else -> item {
                    var diceCount by remember { mutableIntStateOf(2) }
                    var diceValues by remember { mutableStateOf(listOf(4, 6)) }
                    var coinResult by remember { mutableStateOf("Heads") }
                    var headsCount by remember { mutableIntStateOf(0) }
                    var tailsCount by remember { mutableIntStateOf(0) }
                    val rng = remember { SecureRandom() }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TonalSectionCard {
                            Text("Dice Simulator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(10.dp))
                            OemSegmentedTabs(
                                options = (1..6).map { "$it" },
                                selectedIndex = diceCount - 1,
                                onSelect = { idx ->
                                    val n = idx + 1
                                    diceCount = n
                                    diceValues = List(n) { rng.nextInt(6) + 1 }
                                }
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                diceValues.forEach { v ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                                        modifier = Modifier.size(52.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                v.toString(),
                                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Total: ${diceValues.sum()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Button(onClick = { diceValues = List(diceCount) { rng.nextInt(6) + 1 } }, shape = CircleShape) {
                                    Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Roll Dice")
                                }
                            }
                        }

                        OemHeroCard {
                            Text("COIN FLIP", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(coinResult, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text("Heads: $headsCount • Tails: $tailsCount", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Button(
                                    onClick = {
                                        val isHeads = rng.nextBoolean()
                                        coinResult = if (isHeads) "Heads" else "Tails"
                                        if (isHeads) headsCount++ else tailsCount++
                                    },
                                    shape = CircleShape
                                ) { Text("Flip Coin") }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------- 2. STOPWATCH, MULTIPLE TIMERS & TALLY COUNTER ----------
data class TimerItem(
    val id: Long,
    val label: String,
    val totalSeconds: Int,
    val remainingSeconds: Int,
    val isRunning: Boolean,
    val deadlineMs: Long = 0L
)

@Composable
fun TimersStopwatchScreen(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) } // 0=Stopwatch, 1=Timers, 2=Tally

    // Stopwatch state
    var swRunning by remember { mutableStateOf(false) }
    var swElapsedMs by remember { mutableLongStateOf(0L) }
    val laps = remember { mutableStateListOf<Long>() }

    var swLastTick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(swRunning) {
        if (!swRunning) return@LaunchedEffect
        while (swRunning) {
            val now = SystemClock.elapsedRealtime()
            swElapsedMs += now - swLastTick
            swLastTick = now
            delay(30L)
        }
    }

    // Multiple timers state
    val timers = remember {
        mutableStateListOf(
            TimerItem(1L, "Tea Steep", 180, 180, false),
            TimerItem(2L, "Laundry", 1800, 1800, false)
        )
    }
    LaunchedEffect(timers.any { it.isRunning }) {
        while (timers.any { it.isRunning }) {
            val now = SystemClock.elapsedRealtime()
            for (i in timers.indices) {
                val t = timers[i]
                if (!t.isRunning) continue
                val next = secondsUntil(t.deadlineMs, now)
                if (next == 0) {
                    timers[i] = t.copy(remainingSeconds = 0, isRunning = false, deadlineMs = 0)
                    runCatching {
                        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                        RingtoneManager.getRingtone(context, uri)?.play()
                    }
                } else if (next != t.remainingSeconds) {
                    timers[i] = t.copy(remainingSeconds = next)
                }
            }
            delay(150L)
        }
    }

    // Tally counters state
    val tallies = remember { mutableStateListOf("Count A" to 0, "Count B" to 0) }

    AppletScaffold(
        title = "Stopwatch, Timers & Tally",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        LazyColumn(modifier = mod, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                OemSegmentedTabs(
                    options = listOf("Stopwatch", "Timers", "Tally"),
                    selectedIndex = tab,
                    onSelect = { tab = it }
                )
            }

            when (tab) {
                0 -> {
                    item {
                        OemHeroCard {
                            Text(
                                text = formatStopwatchMs(swElapsedMs),
                                style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp)
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        if (swRunning) laps.add(0, swElapsedMs)
                                        else { swElapsedMs = 0L; laps.clear() }
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(if (swRunning) "Lap" else "Reset")
                                }
                                Button(
                                    onClick = {
                                        if (swRunning) {
                                            swElapsedMs += (SystemClock.elapsedRealtime() - swLastTick).coerceAtLeast(0L)
                                            swRunning = false
                                        } else {
                                            val now = SystemClock.elapsedRealtime()
                                            swLastTick = now
                                            swRunning = true
                                        }
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(if (swRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (swRunning) "Pause" else "Start")
                                }
                            }
                        }
                    }
                    if (laps.isNotEmpty()) {
                        item {
                            OemGroupedCard {
                                laps.forEachIndexed { idx, ms ->
                                    Row(
                                        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Lap ${laps.size - idx}", style = MaterialTheme.typography.bodyMedium)
                                        Text(formatStopwatchMs(ms), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono), fontWeight = FontWeight.SemiBold)
                                    }
                                    if (idx < laps.lastIndex) OemGroupDivider()
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        var label by remember { mutableStateOf("") }
                        var minsStr by remember { mutableStateOf("5") }
                        TonalSectionCard {
                            Text("Add Countdown Timer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1.3f))
                                NumField(minsStr, { minsStr = it }, "Minutes", Modifier.weight(0.8f))
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(1, 5, 10, 25).forEach { m ->
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            modifier = Modifier.clip(CircleShape).clickable {
                                                val secs = m * 60
                                                 timers.add(TimerItem(System.nanoTime(), "$m min Timer", secs, secs, true,
                                                     SystemClock.elapsedRealtime() + secs * 1000L))
                                            }
                                        ) {
                                            Text(
                                                "${m}m",
                                                style = MaterialTheme.typography.labelLarge,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                                Button(
                                    onClick = {
                                        val secs = ((minsStr.toDoubleOrNull() ?: 1.0) * 60).toInt().coerceAtLeast(5)
                                        timers.add(TimerItem(System.nanoTime(), label.ifBlank { "Timer ${timers.size + 1}" }, secs, secs, false))
                                        label = ""
                                    },
                                    shape = CircleShape
                                ) { Text("Add") }
                            }
                        }
                    }
                    items(timers.size, key = { timers[it].id }) { idx ->
                        val t = timers[idx]
                        val rem = t.remainingSeconds
                        val h = rem / 3600
                        val m = (rem % 3600) / 60
                        val s = rem % 60
                        TonalSectionCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(t.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        String.format(Locale.US, "%02d:%02d:%02d", h, m, s),
                                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMono),
                                        fontWeight = FontWeight.Bold,
                                        color = if (rem == 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                        modifier = Modifier.size(40.dp).clip(CircleShape).clickable {
                                            val i = timers.indexOfFirst { it.id == t.id }
                                            if (i >= 0) {
                                                val current = timers[i]
                                                val now = SystemClock.elapsedRealtime()
                                                timers[i] = if (current.isRunning) {
                                                    current.copy(remainingSeconds = secondsUntil(current.deadlineMs, now), isRunning = false, deadlineMs = 0)
                                                } else {
                                                    val remaining = current.remainingSeconds.takeIf { it > 0 } ?: current.totalSeconds
                                                    current.copy(remainingSeconds = remaining, isRunning = true, deadlineMs = now + remaining * 1000L)
                                                }
                                            }
                                        }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(if (t.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Toggle timer", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    IconButton(onClick = {
                                        val i = timers.indexOfFirst { it.id == t.id }
                                        if (i >= 0) timers[i] = t.copy(remainingSeconds = t.totalSeconds, isRunning = false)
                                    }) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer")
                                    }
                                    IconButton(onClick = { timers.removeAll { it.id == t.id } }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete timer", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { if (t.totalSeconds > 0) rem.toFloat() / t.totalSeconds else 0f },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                            )
                        }
                    }
                }

                else -> {
                    item {
                        var newName by remember { mutableStateOf("") }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("New counter name") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
                            Button(
                                onClick = {
                                    tallies.add(newName.ifBlank { "Counter ${tallies.size + 1}" } to 0)
                                    newName = ""
                                },
                                shape = CircleShape,
                                modifier = Modifier.height(48.dp)
                            ) { Text("Add") }
                        }
                    }
                    items(tallies.size) { idx ->
                        val pair = tallies[idx]
                        TonalSectionCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(pair.first, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(pair.second.toString(), style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMono), fontWeight = FontWeight.Bold)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton(
                                        onClick = { tallies[idx] = pair.first to (pair.second - 1) },
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(0.dp),
                                        modifier = Modifier.size(48.dp)
                                    ) { Text("−", style = MaterialTheme.typography.titleLarge) }
                                    Button(
                                        onClick = { tallies[idx] = pair.first to (pair.second + 1) },
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(0.dp),
                                        modifier = Modifier.size(48.dp)
                                    ) { Text("+", style = MaterialTheme.typography.titleLarge) }
                                    IconButton(onClick = { tallies[idx] = pair.first to 0 }) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------- 3. FLASHLIGHT & MAGNIFIER ----------
@Composable
fun FlashlightMagnifierScreen(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val camMgr = remember { context.getSystemService(Context.CAMERA_SERVICE) as CameraManager }
    val backFlashId = remember {
        runCatching {
            camMgr.cameraIdList.firstOrNull { id ->
                val chars = camMgr.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            }
        }.getOrNull()
    }

    var tab by remember { mutableIntStateOf(0) } // 0=Flashlight, 1=Magnifier
    var torchOn by remember { mutableStateOf(false) }
    var strobeMode by remember { mutableStateOf(false) }
    var sosMode by remember { mutableStateOf(false) }
    var screenLightOn by remember { mutableStateOf(false) }

    fun setHardwareTorch(on: Boolean) {
        if (backFlashId != null) {
            runCatching { camMgr.setTorchMode(backFlashId, on) }
        }
    }

    DisposableEffect(Unit) {
        onDispose { setHardwareTorch(false) }
    }

    LaunchedEffect(torchOn, strobeMode, sosMode, tab) {
        if (tab != 0) return@LaunchedEffect
        if (!torchOn) {
            setHardwareTorch(false)
            return@LaunchedEffect
        }
        if (sosMode) {
            val pattern = listOf(180L, 180L, 180L, 500L, 500L, 500L, 180L, 180L, 180L)
            while (torchOn && sosMode) {
                for (dur in pattern) {
                    if (!torchOn || !sosMode) break
                    setHardwareTorch(true)
                    delay(dur)
                    setHardwareTorch(false)
                    delay(180L)
                }
                delay(700L)
            }
        } else if (strobeMode) {
            while (torchOn && strobeMode) {
                setHardwareTorch(true)
                delay(120L)
                setHardwareTorch(false)
                delay(120L)
            }
        } else {
            setHardwareTorch(true)
        }
    }

    if (screenLightOn) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .clickable { screenLightOn = false },
            contentAlignment = Alignment.Center
        ) {
            Text("Tap anywhere to exit Screen Light", color = Color.Black, style = MaterialTheme.typography.titleMedium)
        }
        return
    }

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasCameraPerm = it
    }
    var zoomLevel by remember { mutableFloatStateOf(0.35f) }
    var magCamera by remember { mutableStateOf<Camera?>(null) }
    var magTorch by remember { mutableStateOf(false) }

    AppletScaffold(
        title = "Flashlight & Magnifier",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        Column(modifier = mod.padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OemSegmentedTabs(
                options = listOf("Flashlight", "Magnifier"),
                selectedIndex = tab,
                onSelect = { idx ->
                    if (idx == 1) {
                        torchOn = false
                        setHardwareTorch(false)
                    }
                    tab = idx
                }
            )

            if (tab == 0) {
                val primaryGlow = MaterialTheme.colorScheme.primary
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Box(modifier = Modifier.size(240.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            if (torchOn) {
                                drawCircle(color = primaryGlow.copy(alpha = 0.10f), radius = size.minDimension / 2f)
                                drawCircle(color = primaryGlow.copy(alpha = 0.16f), radius = size.minDimension / 2f - 18.dp.toPx())
                            } else {
                                drawCircle(color = primaryGlow.copy(alpha = 0.05f), radius = size.minDimension / 2f - 12.dp.toPx())
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (torchOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .size(176.dp)
                                .clip(CircleShape)
                                .clickable(enabled = backFlashId != null) { torchOn = !torchOn }
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                                    contentDescription = "Toggle flashlight",
                                    tint = if (torchOn) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(52.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = when {
                                        backFlashId == null -> "No Flash LED"
                                        torchOn -> "ON"
                                        else -> "OFF"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (torchOn) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    TonalSectionCard {
                        val modeIdx = when {
                            sosMode -> 2
                            strobeMode -> 1
                            else -> 0
                        }
                        OemSegmentedTabs(
                            options = listOf("Steady", "Strobe", "SOS Signal"),
                            selectedIndex = modeIdx,
                            onSelect = {
                                strobeMode = it == 1
                                sosMode = it == 2
                            }
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(onClick = { screenLightOn = true }, shape = CircleShape, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text("Use Full-Screen White Light")
                        }
                    }
                }
            } else {
                if (!hasCameraPerm) {
                    TonalSectionCard {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.ZoomIn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Camera Permission Needed for Magnifier", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text("Magnifier uses the rear camera with optical/digital zoom and optional torch assist.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = { permLauncher.launch(Manifest.permission.CAMERA) }, shape = CircleShape) { Text("Grant Camera") }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(26.dp))
                            .background(Color.Black)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx)
                                val pf = ProcessCameraProvider.getInstance(ctx)
                                pf.addListener({
                                    val provider = pf.get()
                                    val preview = Preview.Builder().build().apply {
                                        surfaceProvider = previewView.surfaceProvider
                                    }
                                    runCatching {
                                        provider.unbindAll()
                                        magCamera = provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview)
                                        magCamera?.cameraControl?.setLinearZoom(zoomLevel)
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    TonalSectionCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Zoom ${(1f + zoomLevel * 7f).let { String.format(Locale.US, "%.1f×", it) }}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = CircleShape,
                                color = if (magTorch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.clip(CircleShape).clickable {
                                    magTorch = !magTorch
                                    magCamera?.cameraControl?.enableTorch(magTorch)
                                }
                            ) {
                                Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (magTorch) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                                        contentDescription = null,
                                        tint = if (magTorch) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (magTorch) "Light On" else "Light Off",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (magTorch) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        Slider(value = zoomLevel, onValueChange = {
                            zoomLevel = it
                            magCamera?.cameraControl?.setLinearZoom(it)
                        })
                    }
                }
            }
        }
    }
}

// ---------- 4. TEXT UTILITIES ----------
@Composable
fun TextToolsScreen(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("Everyday makes simple daily tasks effortless.\nEveryday makes simple daily tasks effortless.") }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var caseSensitive by remember { mutableStateOf(false) }

    val chars = text.length
    val charsNoSpace = text.count { !it.isWhitespace() }
    val words = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    val lines = if (text.isEmpty()) 0 else text.lines().size
    val readSec = (words * 60 / 200).coerceAtLeast(if (words > 0) 1 else 0)

    AppletScaffold(
        title = "Text Utilities",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        actions = {
            IconButton(onClick = { copyToClipboard(context, "Text", text) }) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy text")
            }
        }
    ) { mod ->
        LazyColumn(modifier = mod, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                OemHeroCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        StatBadge("Words", "$words")
                        StatBadge("Chars", "$chars")
                        StatBadge("No Space", "$charsNoSpace")
                        StatBadge("Lines", "$lines")
                        StatBadge("Read", "${readSec}s")
                    }
                }
            }
            item {
                TonalSectionCard {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("Input / Output Text") },
                        minLines = 6,
                        maxLines = 12,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            item {
                SectionLabel("Case & Line Cleanup")
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        OutlinedButton(onClick = { text = text.uppercase() }, shape = CircleShape) { Text("UPPER") }
                    }
                    item {
                        OutlinedButton(onClick = { text = text.lowercase() }, shape = CircleShape) { Text("lower") }
                    }
                    item {
                        OutlinedButton(
                            onClick = {
                                text = text.lowercase().split(" ").joinToString(" ") { w ->
                                    w.replaceFirstChar { it.titlecase() }
                                }
                            },
                            shape = CircleShape
                        ) { Text("Title Case") }
                    }
                    item {
                        OutlinedButton(
                            onClick = { text = text.lines().distinct().joinToString("\n") },
                            shape = CircleShape
                        ) { Text("Remove Duplicate Lines") }
                    }
                    item {
                        OutlinedButton(
                            onClick = { text = text.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n") },
                            shape = CircleShape
                        ) { Text("Trim Blank Lines") }
                    }
                    item {
                        OutlinedButton(
                            onClick = { text = text.lines().sorted().joinToString("\n") },
                            shape = CircleShape
                        ) { Text("Sort A–Z") }
                    }
                }
            }
            item {
                TonalSectionCard {
                    Text("Find & Replace", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = findQuery, onValueChange = { findQuery = it }, label = { Text("Find") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = replaceQuery, onValueChange = { replaceQuery = it }, label = { Text("Replace") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(checked = caseSensitive, onCheckedChange = { caseSensitive = it })
                            Spacer(Modifier.width(8.dp))
                            Text("Match case", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = {
                                if (findQuery.isNotEmpty()) {
                                    text = text.replace(findQuery, replaceQuery, ignoreCase = !caseSensitive)
                                }
                            },
                            enabled = findQuery.isNotEmpty(),
                            shape = CircleShape
                        ) { Text("Replace All") }
                    }
                }
            }
        }
    }
}

// ---------- 5. COLOR PICKER, FILE SIZE & CALLING CODES ----------
@Composable
fun ColorFileCodeScreen(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) } // 0=Color Picker, 1=File Size, 2=Calling Codes

    AppletScaffold(
        title = "Color, File Size & Dial Codes",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        LazyColumn(modifier = mod, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                OemSegmentedTabs(
                    options = listOf("Color Picker", "File Size", "Dial Codes"),
                    selectedIndex = tab,
                    onSelect = { tab = it }
                )
            }

            when (tab) {
                0 -> item {
                    var r by remember { mutableIntStateOf(21) }
                    var g by remember { mutableIntStateOf(84) }
                    var b by remember { mutableIntStateOf(102) }
                    val swatch = Color(r, g, b)
                    val hex = String.format(Locale.US, "#%02X%02X%02X", r, g, b)
                    val rgbStr = "rgb($r, $g, $b)"
                    val lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0

                    TonalSectionCard {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = swatch,
                            modifier = Modifier.fillMaxWidth().height(124.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$hex  •  $rgbStr",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                    fontWeight = FontWeight.Bold,
                                    color = if (lum > 0.55) Color.Black else Color.White
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text("Red: $r", style = MaterialTheme.typography.labelLarge)
                        Slider(value = r.toFloat(), onValueChange = { r = it.toInt() }, valueRange = 0f..255f)
                        Text("Green: $g", style = MaterialTheme.typography.labelLarge)
                        Slider(value = g.toFloat(), onValueChange = { g = it.toInt() }, valueRange = 0f..255f)
                        Text("Blue: $b", style = MaterialTheme.typography.labelLarge)
                        Slider(value = b.toFloat(), onValueChange = { b = it.toInt() }, valueRange = 0f..255f)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { copyToClipboard(context, "HEX", hex) }, shape = CircleShape, modifier = Modifier.weight(1f).height(48.dp)) {
                                Text("Copy HEX")
                            }
                            OutlinedButton(onClick = { copyToClipboard(context, "RGB", rgbStr) }, shape = CircleShape, modifier = Modifier.weight(1f).height(48.dp)) {
                                Text("Copy RGB")
                            }
                        }
                    }
                }

                1 -> item {
                    val units = UnitConverterEngine.unitsByCategory[UnitCategory.STORAGE].orEmpty()
                    var inputStr by remember { mutableStateOf("1024") }
                    var fromId by remember { mutableStateOf("mib") }
                    val valNum = inputStr.toDoubleOrNull() ?: 0.0

                    TonalSectionCard {
                        NumField(inputStr, { inputStr = it }, "Size Value", Modifier.fillMaxWidth())
                        Spacer(Modifier.height(10.dp))
                        OemSegmentedTabs(
                            options = units.map { it.symbol },
                            selectedIndex = units.indexOfFirst { it.id == fromId }.coerceAtLeast(0),
                            onSelect = { idx -> fromId = units[idx].id }
                        )
                        Spacer(Modifier.height(12.dp))
                        units.forEach { target ->
                            val out = UnitConverterEngine.convert(UnitCategory.STORAGE, valNum, fromId, target.id)
                            KeyValueRow(target.name, "${ExpressionEvaluator.formatNumber(out)} ${target.symbol}")
                        }
                    }
                }

                else -> {
                    item {
                        var query by remember { mutableStateOf("") }
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                label = { Text("Search country, ISO, or +code…") },
                                singleLine = true,
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth()
                            )
                            val matches = ReferenceData.countryCallingCodes.filter {
                                query.isBlank() || it.country.contains(query, true) || it.dialCode.contains(query, true) || it.isoCode.contains(query, true)
                            }
                            OemGroupedCard {
                                matches.forEachIndexed { idx, c ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { copyToClipboard(context, c.country, c.dialCode) }
                                            .padding(horizontal = 18.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${c.flag}  ${c.country} (${c.isoCode})", style = MaterialTheme.typography.bodyMedium)
                                        Text(c.dialCode, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                    if (idx < matches.lastIndex) OemGroupDivider()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------- 6. INTERNET SPEED TEST ----------
@Composable
fun SpeedTestScreen(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isTesting by remember { mutableStateOf(false) }
    var stageLabel by remember { mutableStateOf("Ready to test") }
    var pingMs by remember { mutableStateOf<Double?>(null) }
    var downloadMbps by remember { mutableStateOf<Double?>(null) }
    var uploadMbps by remember { mutableStateOf<Double?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun runTest() {
        if (!isOnline()) {
            errorMsg = "No internet connection. Your phone is offline or has no usable data link \u2014 connect to Wi-Fi or turn on mobile data, then try again."
            stageLabel = "Offline"
            return
        }
        isTesting = true
        errorMsg = null
        pingMs = null
        downloadMbps = null
        uploadMbps = null

        scope.launch {
            try {
                val client = OkHttpClient.Builder()
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(15, TimeUnit.SECONDS)
                    .writeTimeout(15, TimeUnit.SECONDS)
                    .build()

                stageLabel = "Measuring latency (ping)…"
                val latencies = mutableListOf<Double>()
                withContext(Dispatchers.IO) {
                    repeat(3) {
                        val t0 = System.nanoTime()
                        val req = Request.Builder().url("https://speed.cloudflare.com/__down?bytes=0").build()
                        client.newCall(req).execute().use { resp ->
                            resp.requireSuccessfulSpeedResponse()
                        }
                        latencies.add((System.nanoTime() - t0) / 1_000_000.0)
                    }
                }
                pingMs = latencies.minOrNull()

                stageLabel = "Testing download speed (5 MB)…"
                val dlMbps = withContext(Dispatchers.IO) {
                    val t0 = System.nanoTime()
                    var totalBytes = 0L
                    val req = Request.Builder().url("https://speed.cloudflare.com/__down?bytes=5000000").build()
                    client.newCall(req).execute().use { resp ->
                        resp.requireSuccessfulSpeedResponse()
                        val stream = resp.body?.byteStream()
                        val buf = ByteArray(32 * 1024)
                        if (stream != null) {
                            while (true) {
                                val read = stream.read(buf)
                                if (read <= 0) break
                                totalBytes += read
                            }
                        }
                    }
                    val secs = ((System.nanoTime() - t0) / 1_000_000_000.0).coerceAtLeast(0.01)
                    (totalBytes * 8.0) / (secs * 1_000_000.0)
                }
                downloadMbps = dlMbps

                stageLabel = "Testing upload speed (1.5 MB)…"
                val ulMbps = withContext(Dispatchers.IO) {
                    val payloadSize = 1_500_000
                    val bytes = ByteArray(payloadSize)
                    val body = bytes.toRequestBody("application/octet-stream".toMediaType())
                    val t0 = System.nanoTime()
                    val req = Request.Builder().url("https://speed.cloudflare.com/__up").post(body).build()
                    client.newCall(req).execute().use { it.requireSuccessfulSpeedResponse() }
                    val secs = ((System.nanoTime() - t0) / 1_000_000_000.0).coerceAtLeast(0.01)
                    (payloadSize * 8.0) / (secs * 1_000_000.0)
                }
                uploadMbps = ulMbps
                stageLabel = "Test complete"
            } catch (e: Exception) {
                errorMsg = "Speed test failed: ${e.message ?: "Network timeout"}"
                stageLabel = "Failed"
            } finally {
                isTesting = false
            }
        }
    }

    AppletScaffold(
        title = "Internet Speed Test",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        Column(modifier = mod.padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            OemHeroCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(stageLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                if (isTesting) {
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(CircleShape))
                }
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    StatBadge("Ping", pingMs?.let { "${it.toInt()} ms" } ?: "—")
                    StatBadge("Download", downloadMbps?.let { "${String.format(Locale.US, "%.1f", it)} Mbps" } ?: "—")
                    StatBadge("Upload", uploadMbps?.let { "${String.format(Locale.US, "%.1f", it)} Mbps" } ?: "—")
                }
            }

            if (errorMsg != null) {
                TonalSectionCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }

            Button(
                onClick = { runTest() },
                enabled = !isTesting,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text(if (isTesting) "Running Speed Test…" else "Start Speed Test")
            }

            TonalSectionCard {
                Text(
                    "Note: This applet uses your active Internet connection to transfer a ~6.5 MB test payload and measure latency, download, and upload speeds.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ToggleLine(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}

@Composable
private fun StatBadge(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono), fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun formatStopwatchMs(ms: Long): String {
    val totalSec = ms / 1000
    val min = totalSec / 60
    val sec = totalSec % 60
    val cs = (ms % 1000) / 10
    return String.format(Locale.US, "%02d:%02d.%02d", min, sec, cs)
}


private fun okhttp3.Response.requireSuccessfulSpeedResponse() {
    if (!isSuccessful) throw java.io.IOException("Test server returned HTTP $code")
}


private fun secondsUntil(deadlineMs: Long, now: Long): Int =
    ((deadlineMs - now).coerceAtLeast(0L).plus(999L) / 1000L).toInt()
