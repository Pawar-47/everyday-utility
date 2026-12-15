package com.example.ui.islamic

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.LocationManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.EverydayApp
import com.example.data.preferences.UserPreferencesState
import com.example.domain.HighLatRule
import com.example.domain.IslamicCalculations
import com.example.domain.PrayerCalcMethod
import com.example.domain.ReferenceData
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
import com.example.ui.navigation.smoothAngle
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SuccessGreenLight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// ---------- 1. PRAYER TIMES, RAMADAN TIMETABLE & AZAN SETTINGS ----------
@SuppressLint("MissingPermission")
@Composable
fun PrayerTimesScreen(
    prefs: UserPreferencesState,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as EverydayApp
    val scope = rememberCoroutineScope()

    var tab by remember { mutableIntStateOf(0) } // 0=Today, 1=Monthly, 2=Ramadan, 3=Settings
    var now by remember { mutableStateOf(java.time.Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = java.time.Instant.now()
            delay(1000L)
        }
    }

    val zone = remember(prefs.prayerTimeZoneId) {
        runCatching { ZoneId.of(prefs.prayerTimeZoneId) }.getOrElse { ZoneId.systemDefault() }
    }
    val today = LocalDate.now(zone)
    val method = PrayerCalcMethod.entries.firstOrNull { it.id == prefs.prayerMethodId } ?: PrayerCalcMethod.MWL
    val highLat = HighLatRule.entries.firstOrNull { it.id == prefs.prayerHighLatRule } ?: HighLatRule.ANGLE_BASED
    val offsets = remember(prefs) {
        intArrayOf(prefs.prayerFajrOffset, prefs.prayerDhuhrOffset, prefs.prayerAsrOffset, prefs.prayerMaghribOffset, prefs.prayerIshaOffset)
    }

    val todaySchedule = remember(today, prefs) {
        IslamicCalculations.calculatePrayerTimes(
            today, prefs.prayerLatitude, prefs.prayerLongitude, zone.id, method, prefs.prayerAsrHanafi, highLat, offsets
        )
    }
    val hijriToday = remember(today) { IslamicCalculations.gregorianToHijri(today) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        scope.launch {
            app.preferences.updatePrayerSettings(
                prefs.prayerCityName, prefs.prayerLatitude, prefs.prayerLongitude,
                prefs.prayerTimeZoneId, prefs.prayerMethodId, prefs.prayerAsrHanafi,
                prefs.prayerHighLatRule, offsets, granted
            )
        }
    }

    val locLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { map ->
        if (map[Manifest.permission.ACCESS_FINE_LOCATION] == true || map[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val loc = runCatching { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
            if (loc != null) {
                scope.launch {
                    app.preferences.updatePrayerSettings(
                        "Current GPS (${String.format(Locale.US, "%.2f, %.2f", loc.latitude, loc.longitude)})",
                        loc.latitude, loc.longitude, ZoneId.systemDefault().id,
                        prefs.prayerMethodId, prefs.prayerAsrHanafi, prefs.prayerHighLatRule,
                        offsets, prefs.prayerNotificationsEnabled
                    )
                }
            }
        }
    }

    AppletScaffold(
        title = "Prayer Times & Ramadan",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        infoTitle = "Prayer Calculation Notes",
        infoBody = "${method.displayName}: ${method.note}. Local mosque timetables can differ by 1–3 minutes due to horizon visibility or precautionary adjustments; use manual offsets in Settings to match your local masjid."
    ) { mod ->
        LazyColumn(modifier = mod, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                OemSegmentedTabs(
                    options = listOf("Today", "Timetable", "Ramadan", "Settings"),
                    selectedIndex = tab,
                    onSelect = { tab = it }
                )
            }

            when (tab) {
                0 -> {
                    val list = listOf(
                        "Fajr" to todaySchedule.fajr,
                        "Sunrise" to todaySchedule.sunrise,
                        "Dhuhr" to todaySchedule.dhuhr,
                        "Asr" to todaySchedule.asr,
                        "Maghrib" to todaySchedule.maghrib,
                        "Isha" to todaySchedule.isha
                    )
                    val minute = now.epochSecond / 60
                    val upcoming = remember(prefs, minute) { IslamicCalculations.nextPrayerOccurrences(prefs, now).firstOrNull() }
                    val upcomingLabel = upcoming?.let {
                        if (it.time.toLocalDate().isAfter(today)) "${it.name} (Tomorrow)" else it.name
                    } ?: "Unavailable"
                    val dur = upcoming?.let { Duration.between(now, it.time.toInstant()).coerceAtLeast(Duration.ZERO) } ?: Duration.ZERO
                    val hrs = dur.toHours()
                    val mins = dur.toMinutes() % 60
                    val secs = dur.seconds % 60

                    item {
                        OemHeroCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(prefs.prayerCityName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)) {
                                    Text(
                                        hijriToday.formatted,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text("Next: $upcomingLabel", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            if (upcoming != null) Text(
                                text = String.format(Locale.US, "in %02d:%02d:%02d", hrs, mins, secs),
                                style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Azan / Prayer Notifications", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = prefs.prayerNotificationsEnabled,
                                    onCheckedChange = { enable ->
                                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                        ) {
                                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            scope.launch {
                                                app.preferences.updatePrayerSettings(
                                                    prefs.prayerCityName, prefs.prayerLatitude, prefs.prayerLongitude,
                                                    prefs.prayerTimeZoneId, prefs.prayerMethodId, prefs.prayerAsrHanafi,
                                                    prefs.prayerHighLatRule, offsets, enable
                                                )
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    val fmt = DateTimeFormatter.ofPattern("h:mm a")
                    item {
                        OemGroupedCard {
                            list.forEachIndexed { idx, (name, time) ->
                                val isNext = name == upcoming?.name && upcoming?.scheduleDate == today
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isNext) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else Color.Transparent)
                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (isNext) {
                                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                                                Text(
                                                    "NEXT",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        time?.format(fmt) ?: "Unavailable",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (idx < list.lastIndex) OemGroupDivider()
                            }
                        }
                    }

                    item {
                        TonalSectionCard {
                            Text(
                                "Method: ${method.displayName} • Asr: ${if (prefs.prayerAsrHanafi) "Hanafi" else "Standard"}. Tap info (i) for calculation notes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                1 -> {
                    item { SectionLabel("14-Day Prayer Timetable (${prefs.prayerCityName})") }
                    val fmt = DateTimeFormatter.ofPattern("HH:mm")
                    item {
                        OemGroupedCard {
                            (0L..13L).forEach { offset ->
                                val d = today.plusDays(offset)
                                val s = IslamicCalculations.calculatePrayerTimes(d, prefs.prayerLatitude, prefs.prayerLongitude, zone.id, method, prefs.prayerAsrHanafi, highLat, offsets)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(d.format(DateTimeFormatter.ofPattern("MMM d")), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    Text("F ${s.fajr.formatOrUnavailable(fmt)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono))
                                    Text("D ${s.dhuhr.format(fmt)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono))
                                    Text("A ${s.asr.formatOrUnavailable(fmt)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono))
                                    Text("M ${s.maghrib.formatOrUnavailable(fmt)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono))
                                    Text("I ${s.isha.formatOrUnavailable(fmt)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono))
                                }
                                if (offset < 13L) OemGroupDivider()
                            }
                        }
                    }
                }

                2 -> {
                    val ramadanYear = if (hijriToday.month <= 9) hijriToday.year else hijriToday.year + 1
                    val daysInRamadan = IslamicCalculations.hijriMonthLength(ramadanYear, 9)
                    val fmt = DateTimeFormatter.ofPattern("h:mm a")
                    item {
                        OemHeroCard {
                            Text("RAMADAN $ramadanYear AH", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(prefs.prayerCityName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Today's Sehri Ends (Fajr): ${todaySchedule.fajr.formatOrUnavailable(fmt)} • Imsak: ${todaySchedule.imsak.formatOrUnavailable(fmt)}\nToday's Iftar (Maghrib): ${todaySchedule.maghrib.formatOrUnavailable(fmt)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    item {
                        OemGroupedCard {
                            (1..daysInRamadan).forEach { rDay ->
                                val gDate = IslamicCalculations.hijriToGregorian(ramadanYear, 9, rDay)
                                val s = IslamicCalculations.calculatePrayerTimes(gDate, prefs.prayerLatitude, prefs.prayerLongitude, zone.id, method, prefs.prayerAsrHanafi, highLat, offsets)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Ramadan $rDay (${gDate.format(DateTimeFormatter.ofPattern("MMM d"))})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                    Text("Sehri ${s.fajr.formatOrUnavailable(fmt)} • Iftar ${s.maghrib.formatOrUnavailable(fmt)}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono))
                                }
                                if (rDay < daysInRamadan) OemGroupDivider()
                            }
                        }
                    }
                }

                else -> {
                    item {
                        var cityQuery by remember { mutableStateOf("") }
                        TonalSectionCard {
                            Text("Location", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    locLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                                },
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Use Current GPS Location")
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = cityQuery,
                                onValueChange = { cityQuery = it },
                                label = { Text("Or select city offline…") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(6.dp))
                            ReferenceData.cities.filter { cityQuery.isBlank() || it.name.contains(cityQuery, true) }.take(6).forEach { city ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                        scope.launch {
                                            app.preferences.updatePrayerSettings(
                                                "${city.name}, ${city.country}", city.latitude, city.longitude,
                                                city.timeZoneId, prefs.prayerMethodId, prefs.prayerAsrHanafi,
                                                prefs.prayerHighLatRule, offsets, prefs.prayerNotificationsEnabled
                                            )
                                        }
                                    }.padding(horizontal = 6.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${city.name}, ${city.country}", style = MaterialTheme.typography.bodyMedium)
                                    Text(city.timeZoneId, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    item {
                        TonalSectionCard {
                            Text("Calculation Method", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            PrayerCalcMethod.entries.forEach { m ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                        scope.launch {
                                            app.preferences.updatePrayerSettings(
                                                prefs.prayerCityName, prefs.prayerLatitude, prefs.prayerLongitude,
                                                prefs.prayerTimeZoneId, m.id, prefs.prayerAsrHanafi,
                                                prefs.prayerHighLatRule, offsets, prefs.prayerNotificationsEnabled
                                            )
                                        }
                                    }.padding(horizontal = 6.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(m.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = if (m == method) FontWeight.Bold else FontWeight.Normal)
                                        Text(m.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (m == method) {
                                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                                            Text(
                                                "Active",
                                                color = MaterialTheme.colorScheme.primary,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Asr Juristic: Hanafi (later Asr)", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = prefs.prayerAsrHanafi, onCheckedChange = { hanafi ->
                                    scope.launch {
                                        app.preferences.updatePrayerSettings(
                                            prefs.prayerCityName, prefs.prayerLatitude, prefs.prayerLongitude,
                                            prefs.prayerTimeZoneId, prefs.prayerMethodId, hanafi,
                                            prefs.prayerHighLatRule, offsets, prefs.prayerNotificationsEnabled
                                        )
                                    }
                                })
                            }
                            Spacer(Modifier.height(10.dp))
                            Text("Manual Adjustments (Minutes)", style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.height(8.dp))
                            val labels = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
                            labels.forEachIndexed { idx, lbl ->
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(lbl, style = MaterialTheme.typography.bodyMedium)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                val next = offsets.copyOf().also { it[idx] = (it[idx] - 1).coerceIn(-30, 30) }
                                                scope.launch {
                                                    app.preferences.updatePrayerSettings(
                                                        prefs.prayerCityName, prefs.prayerLatitude, prefs.prayerLongitude,
                                                        prefs.prayerTimeZoneId, prefs.prayerMethodId, prefs.prayerAsrHanafi,
                                                        prefs.prayerHighLatRule, next, prefs.prayerNotificationsEnabled
                                                    )
                                                }
                                            },
                                            shape = CircleShape,
                                            contentPadding = PaddingValues(0.dp),
                                            modifier = Modifier.size(38.dp)
                                        ) { Text("−") }
                                        Text(
                                            "${offsets[idx]}m",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                                            modifier = Modifier.width(38.dp),
                                            textAlign = TextAlign.Center
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                val next = offsets.copyOf().also { it[idx] = (it[idx] + 1).coerceIn(-30, 30) }
                                                scope.launch {
                                                    app.preferences.updatePrayerSettings(
                                                        prefs.prayerCityName, prefs.prayerLatitude, prefs.prayerLongitude,
                                                        prefs.prayerTimeZoneId, prefs.prayerMethodId, prefs.prayerAsrHanafi,
                                                        prefs.prayerHighLatRule, next, prefs.prayerNotificationsEnabled
                                                    )
                                                }
                                            },
                                            shape = CircleShape,
                                            contentPadding = PaddingValues(0.dp),
                                            modifier = Modifier.size(38.dp)
                                        ) { Text("+") }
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

// ---------- 2. QIBLA FINDER ----------
@Composable
fun QiblaScreen(
    prefs: UserPreferencesState,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val sensorManager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val hasSensor = remember {
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null ||
            (sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null && sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null)
    }

    val declination = remember(prefs.prayerLatitude, prefs.prayerLongitude, LocalDate.now()) {
        GeomagneticField(prefs.prayerLatitude.toFloat(), prefs.prayerLongitude.toFloat(), 0f, System.currentTimeMillis()).declination
    }
    var azimuth by remember { mutableFloatStateOf(0f) }
    var headingReady by remember { mutableStateOf(false) }
    DisposableEffect(hasSensor) {
        if (!hasSensor) return@DisposableEffect onDispose {}
        val rotM = FloatArray(9)
        val ori = FloatArray(3)
        val acc = FloatArray(3)
        val mag = FloatArray(3)
        var hasA = false
        var hasM = false
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                when (e.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotM, e.values)
                        SensorManager.getOrientation(rotM, ori)
                        val deg = ((Math.toDegrees(ori[0].toDouble()) + 360.0) % 360.0).toFloat()
                        azimuth = if (headingReady) smoothAngle(azimuth, deg, 0.2f) else deg
                        headingReady = true
                    }
                    Sensor.TYPE_ACCELEROMETER -> { System.arraycopy(e.values, 0, acc, 0, 3); hasA = true }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(e.values, 0, mag, 0, 3); hasM = true
                        if (hasA && sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) == null) {
                            if (SensorManager.getRotationMatrix(rotM, null, acc, mag)) {
                                SensorManager.getOrientation(rotM, ori)
                                val deg = ((Math.toDegrees(ori[0].toDouble()) + 360.0) % 360.0).toFloat()
                                azimuth = if (headingReady) smoothAngle(azimuth, deg, 0.2f) else deg
                        headingReady = true
                            }
                        }
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)?.let {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
        } ?: run {
            sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
            sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        }
        onDispose { sensorManager.unregisterListener(listener) }
    }

    val qiblaBearing = remember(prefs.prayerLatitude, prefs.prayerLongitude) {
        IslamicCalculations.calculateQiblaBearing(prefs.prayerLatitude, prefs.prayerLongitude).toFloat()
    }
    val distanceKm = remember(prefs.prayerLatitude, prefs.prayerLongitude) {
        IslamicCalculations.calculateDistanceToKaabaKm(prefs.prayerLatitude, prefs.prayerLongitude)
    }
    val trueHeading = (azimuth + declination + 360f) % 360f
    val relAngle = ((qiblaBearing - trueHeading) + 360f) % 360f
    val turnDelta = if (relAngle > 180f) relAngle - 360f else relAngle
    val aligned = headingReady && abs(turnDelta) <= 4f

    AppletScaffold(
        title = "Qibla Finder",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        infoTitle = "Qibla & Calibration",
        infoBody = "Calculated using the Great Circle formula from ${prefs.prayerCityName} to the Kaaba (21.4225° N, 39.8262° E). Hold the phone flat and move in a figure-8 if magnetic interference affects the compass."
    ) { mod ->
        val primary = MaterialTheme.colorScheme.primary
        val tertiary = MaterialTheme.colorScheme.tertiary
        val surfaceColor = MaterialTheme.colorScheme.surface
        val surfaceContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
        val onSurface = MaterialTheme.colorScheme.onSurface
        val outline = MaterialTheme.colorScheme.outlineVariant

        Column(
            modifier = mod.padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            OemHeroCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(prefs.prayerCityName, style = MaterialTheme.typography.labelLarge, color = primary)
                        Text(
                            "${String.format(Locale.US, "%.1f°", qiblaBearing)} from North",
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)) {
                        Text(
                            "${String.format(Locale.US, "%,.0f", distanceKm)} km",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Box(modifier = Modifier.size(286.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f - 14.dp.toPx()
                    if (aligned && hasSensor) {
                        drawCircle(color = SuccessGreenLight.copy(alpha = 0.14f), radius = r + 10.dp.toPx())
                    }
                    drawCircle(color = surfaceColor, radius = r)
                    drawCircle(
                        color = if (aligned && hasSensor) SuccessGreenLight else outline,
                        radius = r,
                        style = Stroke(width = if (aligned && hasSensor) 4.dp.toPx() else 1.5.dp.toPx())
                    )
                    drawCircle(color = surfaceContainerColor, radius = r - 22.dp.toPx())

                    rotate(degrees = if (headingReady) -trueHeading else 0f) {
                        for (deg in 0 until 360 step 15) {
                            val rad = Math.toRadians(deg.toDouble() - 90.0)
                            val inner = r - if (deg % 90 == 0) 16.dp.toPx() else 9.dp.toPx()
                            drawLine(
                                color = if (deg == 0) tertiary else onSurface.copy(alpha = 0.35f),
                                start = Offset(center.x + (inner * cos(rad)).toFloat(), center.y + (inner * sin(rad)).toFloat()),
                                end = Offset(center.x + (r * cos(rad)).toFloat(), center.y + (r * sin(rad)).toFloat()),
                                strokeWidth = if (deg == 0) 3.dp.toPx() else 1.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                        rotate(degrees = qiblaBearing) {
                            val arrow = Path().apply {
                                moveTo(center.x, center.y - r + 24.dp.toPx())
                                lineTo(center.x - 13.dp.toPx(), center.y + 12.dp.toPx())
                                lineTo(center.x, center.y + 2.dp.toPx())
                                lineTo(center.x + 13.dp.toPx(), center.y + 12.dp.toPx())
                                close()
                            }
                            drawPath(arrow, color = if (aligned && hasSensor) SuccessGreenLight else primary)
                        }
                    }
                    drawCircle(color = surfaceColor, radius = 22.dp.toPx())
                }
                Icon(
                    Icons.Rounded.Mosque,
                    contentDescription = "Kaaba Qibla indicator",
                    tint = if (aligned && hasSensor) SuccessGreenLight else primary,
                    modifier = Modifier.size(24.dp)
                )
            }

            TonalSectionCard(
                containerColor = if (aligned && hasSensor) SuccessGreenLight.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface
            ) {
                Text(
                    text = when {
                        !hasSensor -> "Magnetometer unavailable on this device. Face ${String.format(Locale.US, "%.0f°", qiblaBearing)} clockwise from true North."
                        !headingReady -> "Waiting for a compass reading… Hold your phone flat."
                        aligned -> "Aligned with Qibla"
                        turnDelta > 0 -> "Rotate ${turnDelta.toInt()}° clockwise (right)"
                        else -> "Rotate ${(-turnDelta).toInt()}° counter-clockwise (left)"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (aligned && hasSensor) SuccessGreenLight else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// ---------- 3. HIJRI CALENDAR & CONVERTER ----------
@Composable
fun HijriCalendarScreen(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val today = LocalDate.now()
    val todayHijri = remember(today) { IslamicCalculations.gregorianToHijri(today) }
    var viewYear by remember { mutableIntStateOf(todayHijri.year) }
    var viewMonth by remember { mutableIntStateOf(todayHijri.month) }

    var convYear by remember { mutableStateOf(today.year.toString()) }
    var convMonth by remember { mutableStateOf(today.monthValue.toString()) }
    var convDay by remember { mutableStateOf(today.dayOfMonth.toString()) }

    val convertedHijri = remember(convYear, convMonth, convDay) {
        runCatching {
            val ld = LocalDate.of(convYear.toInt(), convMonth.toInt(), convDay.toInt())
            IslamicCalculations.gregorianToHijri(ld)
        }.getOrNull()
    }

    AppletScaffold(
        title = "Hijri Calendar & Converter",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        LazyColumn(modifier = mod, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                OemHeroCard {
                    Text("TODAY'S HIJRI DATE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(4.dp))
                    Text(todayHijri.formatted, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy")),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                val monthLen = IslamicCalculations.hijriMonthLength(viewYear, viewMonth)
                val firstGreg = IslamicCalculations.hijriToGregorian(viewYear, viewMonth, 1)
                val leading = firstGreg.dayOfWeek.value - 1
                val cells = buildList<Int?> {
                    repeat(leading) { add(null) }
                    for (d in 1..monthLen) add(d)
                    while (size % 7 != 0) add(null)
                }
                TonalSectionCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.size(38.dp).clip(CircleShape).clickable {
                                if (viewMonth == 1) { viewMonth = 12; viewYear-- } else viewMonth--
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                            }
                        }
                        Text(
                            "${com.example.domain.HijriDate.HIJRI_MONTHS[viewMonth - 1]} $viewYear AH",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.size(38.dp).clip(CircleShape).clickable {
                                if (viewMonth == 12) { viewMonth = 1; viewYear++ } else viewMonth++
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth()) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach {
                            Text(it, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    cells.chunked(7).forEach { wk ->
                        Row(Modifier.fillMaxWidth()) {
                            wk.forEach { d ->
                                if (d == null) {
                                    Spacer(Modifier.weight(1f).aspectRatio(1f))
                                } else {
                                    val isToday = viewYear == todayHijri.year && viewMonth == todayHijri.month && d == todayHijri.day
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .padding(2.dp)
                                            .clip(CircleShape)
                                            .background(if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = d.toString(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                TonalSectionCard {
                    Text("Gregorian to Hijri Converter", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField(convYear, { convYear = it }, "Year", Modifier.weight(1.2f))
                        NumField(convMonth, { convMonth = it }, "Month", Modifier.weight(1f))
                        NumField(convDay, { convDay = it }, "Day", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    ResultBanner("Hijri Equivalent", convertedHijri?.formatted ?: "Enter valid date")
                }
            }
        }
    }
}

// ---------- 4. DIGITAL TASBEEH ----------
@Composable
fun TasbeehScreen(
    prefs: UserPreferencesState,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as EverydayApp
    val scope = rememberCoroutineScope()
    val presets = listOf("SubhanAllah", "Alhamdulillah", "Allahu Akbar", "Astaghfirullah", "La ilaha illallah")
    val targets = listOf(33, 99, 100, 0)

    fun vibrateTap(strong: Boolean) {
        if (!prefs.tasbeehHaptic) return
        runCatching {
            val ms = if (strong) 120L else 28L
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
                    ?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Vibrator::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(ms)
                }
            }
        }
    }

    AppletScaffold(
        title = "Digital Tasbeeh",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        actions = {
            IconButton(onClick = {
                scope.launch {
                    app.preferences.updateTasbeeh(0, prefs.tasbeehTarget, prefs.tasbeehLifetime, prefs.tasbeehPhrase, prefs.tasbeehHaptic)
                }
            }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reset counter")
            }
        }
    ) { mod ->
        Column(
            modifier = mod.padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OemSegmentedTabs(
                    options = presets,
                    selectedIndex = presets.indexOf(prefs.tasbeehPhrase).coerceAtLeast(0),
                    onSelect = { idx ->
                        scope.launch {
                            app.preferences.updateTasbeeh(0, prefs.tasbeehTarget, prefs.tasbeehLifetime, presets[idx], prefs.tasbeehHaptic)
                        }
                    }
                )
                OemSegmentedTabs(
                    options = targets.map { if (it == 0) "Free" else "$it" },
                    selectedIndex = targets.indexOf(prefs.tasbeehTarget).coerceAtLeast(0),
                    onSelect = { idx ->
                        scope.launch {
                            app.preferences.updateTasbeeh(prefs.tasbeehCount, targets[idx], prefs.tasbeehLifetime, prefs.tasbeehPhrase, prefs.tasbeehHaptic)
                        }
                    }
                )
            }

            // Distraction-free large tap surface with concentric glow halo
            val progress = if (prefs.tasbeehTarget > 0) (prefs.tasbeehCount % prefs.tasbeehTarget).let { if (it == 0 && prefs.tasbeehCount > 0) 1f else it.toFloat() / prefs.tasbeehTarget } else 0f
            val primary = MaterialTheme.colorScheme.primary
            val track = MaterialTheme.colorScheme.surfaceContainerHighest

            Box(modifier = Modifier.size(276.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(color = primary.copy(alpha = 0.08f), radius = size.minDimension / 2f)
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .size(252.dp)
                        .clip(CircleShape)
                        .clickable {
                            scope.launch { vibrateTap(app.preferences.incrementTasbeeh()) }
                        }
                        .testTag("tasbeeh_tap_circle")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (prefs.tasbeehTarget > 0) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                                val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                                drawArc(color = track, startAngle = -90f, sweepAngle = 360f, useCenter = false, style = stroke)
                                drawArc(color = primary, startAngle = -90f, sweepAngle = 360f * progress, useCenter = false, style = stroke)
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(prefs.tasbeehPhrase, style = MaterialTheme.typography.titleSmall, color = primary, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = prefs.tasbeehCount.toString(),
                                style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold
                            )
                            if (prefs.tasbeehTarget > 0) {
                                Text(
                                    "Cycle ${prefs.tasbeehCount / prefs.tasbeehTarget} • Target ${prefs.tasbeehTarget}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            TonalSectionCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("LIFETIME TOTAL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${prefs.tasbeehLifetime}",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Haptic", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.width(8.dp))
                        Switch(checked = prefs.tasbeehHaptic, onCheckedChange = { h ->
                            scope.launch {
                                app.preferences.updateTasbeeh(prefs.tasbeehCount, prefs.tasbeehTarget, prefs.tasbeehLifetime, prefs.tasbeehPhrase, h)
                            }
                        })
                    }
                }
            }
        }
    }
}

// ---------- 5. DUAS & 99 NAMES OF ALLAH ----------
@Composable
fun DuaNamesScreen(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0=Duas, 1=99 Names
    var query by remember { mutableStateOf("") }

    AppletScaffold(
        title = "Duas & 99 Names",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        Column(modifier = mod.padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(6.dp))
            OemSegmentedTabs(
                options = listOf("Daily Duas", "99 Names of Allah"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(if (tab == 0) "Search duas…" else "Search 99 names…") },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))

            if (tab == 0) {
                val filtered = remember(query) {
                    ReferenceData.duas.filter {
                        query.isBlank() || it.title.contains(query, true) || it.translation.contains(query, true) || it.category.contains(query, true)
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(filtered, key = { it.id }) { dua ->
                        TonalSectionCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(dua.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)) {
                                    Text(
                                        dua.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = dua.arabic,
                                style = MaterialTheme.typography.headlineSmall.copy(lineHeight = 34.sp),
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(dua.transliteration, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(4.dp))
                            Text(dua.translation, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(6.dp))
                            Text("Source: ${dua.reference}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                val filtered = remember(query) {
                    ReferenceData.allahNames.filter {
                        query.isBlank() || it.transliteration.contains(query, true) || it.meaning.contains(query, true) || it.number.toString() == query.trim()
                    }
                }
                LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    item {
                        OemGroupedCard {
                            filtered.forEachIndexed { idx, item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Box(
                                            modifier = Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("${item.number}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(item.transliteration, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                            Text(item.meaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Text(item.arabic, style = MaterialTheme.typography.headlineSmall)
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

// ---------- 6. ZAKAT CALCULATOR ----------
@Composable
fun ZakatScreen(
    currencySymbol: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    var useSilverNisab by remember { mutableStateOf(true) }
    var goldPricePerGram by remember { mutableStateOf("85.0") }
    var silverPricePerGram by remember { mutableStateOf("1.05") }

    var cashText by remember { mutableStateOf("5000") }
    var goldGramsText by remember { mutableStateOf("0") }
    var silverGramsText by remember { mutableStateOf("0") }
    var investmentsText by remember { mutableStateOf("2000") }
    var inventoryText by remember { mutableStateOf("0") }
    var liabilitiesText by remember { mutableStateOf("500") }

    val goldPerG = (goldPricePerGram.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val silverPerG = (silverPricePerGram.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val nisab = if (useSilverNisab) 612.36 * silverPerG else 87.48 * goldPerG

    val result = IslamicCalculations.calculateZakat(
        cashAndBank = cashText.toDoubleOrNull() ?: 0.0,
        goldValue = (goldGramsText.toDoubleOrNull() ?: 0.0) * goldPerG,
        silverValue = (silverGramsText.toDoubleOrNull() ?: 0.0) * silverPerG,
        investmentsAndShares = investmentsText.toDoubleOrNull() ?: 0.0,
        businessInventory = inventoryText.toDoubleOrNull() ?: 0.0,
        shortTermLiabilities = liabilitiesText.toDoubleOrNull() ?: 0.0,
        nisabThreshold = nisab
    )

    AppletScaffold(
        title = "Zakat Calculator",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        infoTitle = "Nisab Standards",
        infoBody = "Gold Nisab = 87.48 grams (7.5 tola). Silver Nisab = 612.36 grams (52.5 tola). Update the local per-gram price to match your current market rate. Zakat is 2.5% of net zakatable wealth held for one lunar year."
    ) { mod ->
        LazyColumn(modifier = mod, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                OemHeroCard {
                    ResultBanner(
                        "Zakat Due (2.5%)",
                        "$currencySymbol${String.format(Locale.US, "%,.2f", result.zakatDue)}"
                    )
                    Spacer(Modifier.height(10.dp))
                    KeyValueRow("Total Gross Assets", "$currencySymbol${String.format(Locale.US, "%,.2f", result.totalAssets)}")
                    KeyValueRow("Net Zakatable Wealth", "$currencySymbol${String.format(Locale.US, "%,.2f", result.netZakatableWealth)}")
                    KeyValueRow("Nisab Threshold", "$currencySymbol${String.format(Locale.US, "%,.2f", result.nisabThreshold)}")
                        Text(if (nisab > 0 && nisab.isFinite()) {
                            if (result.isEligible) "At or above Nisab — Zakat applicable" else "Below Nisab"
                        } else "Enter a positive market price for the selected metal")
                }
            }

            item {
                TonalSectionCard {
                    Text("Nisab Standard & Metal Rates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    OemSegmentedTabs(
                        options = listOf("Silver (612.36g)", "Gold (87.48g)"),
                        selectedIndex = if (useSilverNisab) 0 else 1,
                        onSelect = { useSilverNisab = it == 0 }
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField(goldPricePerGram, { goldPricePerGram = it }, "Gold / g ($currencySymbol)", Modifier.weight(1f))
                        NumField(silverPricePerGram, { silverPricePerGram = it }, "Silver / g ($currencySymbol)", Modifier.weight(1f))
                    }
                }
            }

            item {
                TonalSectionCard {
                    Text("Zakatable Assets & Liabilities", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    NumField(cashText, { cashText = it }, "Cash & Bank Balances ($currencySymbol)", Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField(goldGramsText, { goldGramsText = it }, "Gold Held (grams)", Modifier.weight(1f))
                        NumField(silverGramsText, { silverGramsText = it }, "Silver Held (grams)", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField(investmentsText, { investmentsText = it }, "Investments ($currencySymbol)", Modifier.weight(1f))
                        NumField(inventoryText, { inventoryText = it }, "Business Stock ($currencySymbol)", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    NumField(liabilitiesText, { liabilitiesText = it }, "Short-Term Debts / Bills Due ($currencySymbol)", Modifier.fillMaxWidth())
                }
            }
        }
    }
}


private fun LocalTime?.formatOrUnavailable(formatter: DateTimeFormatter): String = this?.format(formatter) ?: "—"
