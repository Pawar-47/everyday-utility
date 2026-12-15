package com.example.ui.navigation

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.EverydayApp
import com.example.domain.IslamicCalculations
import com.example.domain.PrayerCalcMethod
import com.example.domain.ReferenceData
import com.example.ui.calculators.KeyValueRow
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
import com.example.ui.theme.SuccessGreenLight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.tan

// ---------- 1. DIGITAL COMPASS ----------
@Composable
fun CompassScreen(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val sensorManager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val hasRotVec = remember { sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null }
    val hasMag = remember { sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null }
    val hasAccel = remember { sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null }
    val supported = hasRotVec || (hasMag && hasAccel)

    var azimuthDeg by remember { mutableFloatStateOf(0f) }
    var magneticUt by remember { mutableFloatStateOf(45f) }
    var accuracyLevel by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_HIGH) }

    DisposableEffect(supported) {
        if (!supported) return@DisposableEffect onDispose {}
        val rotMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        val accelVals = FloatArray(3)
        val magVals = FloatArray(3)
        var hasA = false
        var hasM = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                        SensorManager.getOrientation(rotMatrix, orientation)
                        val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                        azimuthDeg = smoothAngle(azimuthDeg, deg, 0.18f)
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, accelVals, 0, 3)
                        hasA = true
                        if (hasM && !hasRotVec) {
                            if (SensorManager.getRotationMatrix(rotMatrix, null, accelVals, magVals)) {
                                SensorManager.getOrientation(rotMatrix, orientation)
                                val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                                azimuthDeg = smoothAngle(azimuthDeg, deg, 0.18f)
                            }
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, magVals, 0, 3)
                        hasM = true
                        magneticUt = hypot(
                            hypot(event.values[0].toDouble(), event.values[1].toDouble()),
                            event.values[2].toDouble()
                        ).toFloat()
                        accuracyLevel = event.accuracy
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    accuracyLevel = accuracy
                }
            }
        }

        if (hasRotVec) {
            sensorManager.registerListener(listener, sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR), SensorManager.SENSOR_DELAY_UI)
        } else {
            sensorManager.registerListener(listener, sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER), SensorManager.SENSOR_DELAY_UI)
        }
        if (hasMag) {
            sensorManager.registerListener(listener, sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD), SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sensorManager.unregisterListener(listener) }
    }

    AppletScaffold(
        title = "Digital Compass",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        infoTitle = "Compass Calibration",
        infoBody = "Move your phone slowly in a figure-8 motion three times away from metal cases, magnets, or speakers to calibrate the magnetometer. Earth's normal magnetic field is ~25–65 µT."
    ) { mod ->
        if (!supported) {
            EmptyStateView(
                icon = Icons.Rounded.SensorsOff,
                title = "Compass sensor unavailable",
                subtitle = "This device does not include a hardware magnetometer sensor.",
                modifier = mod
            )
        } else {
            val cardinal = remember(azimuthDeg) { cardinalDirection(azimuthDeg) }
            val primaryColor = MaterialTheme.colorScheme.primary
            val tertiaryColor = MaterialTheme.colorScheme.tertiary
            val surfaceColor = MaterialTheme.colorScheme.surface
            val surfaceContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
            val onSurface = MaterialTheme.colorScheme.onSurface
            val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
            val outline = MaterialTheme.colorScheme.outlineVariant

            Column(
                modifier = mod.padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                OemHeroCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "HEADING",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${azimuthDeg.toInt()}° $cardinal",
                                style = MaterialTheme.typography.displayMedium.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                        ) {
                            Text(
                                text = "${String.format(Locale.US, "%.1f", magneticUt)} µT",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.SemiBold,
                                color = primaryColor,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.size(292.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2f - 14.dp.toPx()
                        // Crisp dial face & inner bezel
                        drawCircle(color = surfaceColor, radius = r)
                        drawCircle(color = outline.copy(alpha = 0.7f), radius = r, style = Stroke(width = 1.5.dp.toPx()))
                        drawCircle(color = surfaceContainerColor, radius = r - 24.dp.toPx())
                        drawCircle(color = outline.copy(alpha = 0.35f), radius = r - 24.dp.toPx(), style = Stroke(width = 1.dp.toPx()))

                        // Subtle center crosshair
                        drawLine(color = outline.copy(alpha = 0.45f), start = Offset(center.x - 16.dp.toPx(), center.y), end = Offset(center.x + 16.dp.toPx(), center.y), strokeWidth = 1.dp.toPx())
                        drawLine(color = outline.copy(alpha = 0.45f), start = Offset(center.x, center.y - 16.dp.toPx()), end = Offset(center.x, center.y + 16.dp.toPx()), strokeWidth = 1.dp.toPx())

                        rotate(degrees = -azimuthDeg) {
                            for (deg in 0 until 360 step 5) {
                                val rad = Math.toRadians(deg.toDouble() - 90.0)
                                val isMajor = deg % 90 == 0
                                val isMed = deg % 30 == 0
                                val inner = r - if (isMajor) 20.dp.toPx() else if (isMed) 13.dp.toPx() else 7.dp.toPx()
                                val start = Offset(center.x + (inner * cos(rad)).toFloat(), center.y + (inner * sin(rad)).toFloat())
                                val end = Offset(center.x + (r * cos(rad)).toFloat(), center.y + (r * sin(rad)).toFloat())
                                drawLine(
                                    color = if (deg == 0) tertiaryColor else onSurface.copy(alpha = if (isMajor) 0.85f else if (isMed) 0.55f else 0.25f),
                                    start = start,
                                    end = end,
                                    strokeWidth = if (isMajor) 2.5.dp.toPx() else if (isMed) 1.5.dp.toPx() else 1.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                            // North needle
                            val northPath = Path().apply {
                                moveTo(center.x, center.y - r + 28.dp.toPx())
                                lineTo(center.x - 9.dp.toPx(), center.y)
                                lineTo(center.x + 9.dp.toPx(), center.y)
                                close()
                            }
                            drawPath(northPath, color = tertiaryColor)
                            val southPath = Path().apply {
                                moveTo(center.x, center.y + r - 28.dp.toPx())
                                lineTo(center.x - 9.dp.toPx(), center.y)
                                lineTo(center.x + 9.dp.toPx(), center.y)
                                close()
                            }
                            drawPath(southPath, color = onSurfaceVariant.copy(alpha = 0.28f))
                            drawCircle(color = surfaceColor, radius = 6.dp.toPx())
                            drawCircle(color = primaryColor, radius = 3.5.dp.toPx())
                        }
                        // Fixed top lubber mark
                        drawLine(
                            color = primaryColor,
                            start = Offset(center.x, 2.dp.toPx()),
                            end = Offset(center.x, 14.dp.toPx()),
                            strokeWidth = 3.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = tertiaryColor.copy(alpha = 0.14f),
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 38.dp)
                    ) {
                        Text(
                            text = "N",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = tertiaryColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                val lowAcc = accuracyLevel <= SensorManager.SENSOR_STATUS_ACCURACY_LOW || magneticUt > 75f || magneticUt < 20f
                TonalSectionCard(
                    containerColor = if (lowAcc) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surface
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = if (lowAcc) MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.12f) else SuccessGreenLight.copy(alpha = 0.14f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (lowAcc) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = if (lowAcc) MaterialTheme.colorScheme.onTertiaryContainer else SuccessGreenLight,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = if (lowAcc) {
                                "Magnetic interference detected. Wave device slowly in a figure-8 to calibrate."
                            } else {
                                "Magnetometer calibrated. Hold device flat away from metal for accurate heading."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (lowAcc) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// ---------- 2. SPIRIT LEVEL & INCLINOMETER ----------
@Composable
fun SpiritLevelScreen(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val sensorManager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val accel = remember { sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }

    var pitchDeg by remember { mutableFloatStateOf(0f) }
    var rollDeg by remember { mutableFloatStateOf(0f) }
    var zeroPitch by remember { mutableFloatStateOf(0f) }
    var zeroRoll by remember { mutableFloatStateOf(0f) }

    DisposableEffect(accel) {
        if (accel == null) return@DisposableEffect onDispose {}
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val ax = e.values[0]
                val ay = e.values[1]
                val az = e.values[2]
                val rawRoll = Math.toDegrees(atan2(ax.toDouble(), hypot(ay.toDouble(), az.toDouble()))).toFloat()
                val rawPitch = Math.toDegrees(atan2(ay.toDouble(), hypot(ax.toDouble(), az.toDouble()))).toFloat()
                rollDeg = rollDeg * 0.8f + rawRoll * 0.2f
                pitchDeg = pitchDeg * 0.8f + rawPitch * 0.2f
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
        onDispose { sensorManager.unregisterListener(listener) }
    }

    val relPitch = pitchDeg - zeroPitch
    val relRoll = rollDeg - zeroRoll
    val isLevel = abs(relPitch) < 0.6f && abs(relRoll) < 0.6f
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
    val outline = MaterialTheme.colorScheme.outlineVariant

    AppletScaffold(
        title = "Level & Inclinometer",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        if (accel == null) {
            EmptyStateView(
                icon = Icons.Rounded.SensorsOff,
                title = "Accelerometer unavailable",
                subtitle = "This device lacks an accelerometer sensor for tilt measurement.",
                modifier = mod
            )
        } else {
            Column(
                modifier = mod.padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                OemHeroCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("X ROLL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                String.format(Locale.US, "%+.1f°", relRoll),
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Slope ${String.format(Locale.US, "%.1f", abs(tan(Math.toRadians(relRoll.toDouble()))) * 100)}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Y PITCH", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                String.format(Locale.US, "%+.1f°", relPitch),
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Slope ${String.format(Locale.US, "%.1f", abs(tan(Math.toRadians(relPitch.toDouble()))) * 100)}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (isLevel) {
                        Spacer(Modifier.height(10.dp))
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Surface(
                                shape = CircleShape,
                                color = SuccessGreenLight.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    "LEVEL (±0.5°)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SuccessGreenLight,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Dual-axis Bullseye Bubble Level
                Box(modifier = Modifier.size(256.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2f - 8.dp.toPx()
                        drawCircle(color = surfaceColor, radius = r)
                        drawCircle(
                            color = if (isLevel) SuccessGreenLight else outline,
                            radius = r,
                            style = Stroke(width = if (isLevel) 3.dp.toPx() else 1.5.dp.toPx())
                        )
                        drawCircle(color = surfaceContainerColor, radius = r * 0.58f)
                        drawCircle(color = outline.copy(alpha = 0.55f), radius = r * 0.58f, style = Stroke(width = 1.dp.toPx()))
                        drawCircle(
                            color = (if (isLevel) SuccessGreenLight else primaryColor).copy(alpha = 0.45f),
                            radius = 25.dp.toPx(),
                            style = Stroke(width = 2.dp.toPx())
                        )
                        drawLine(color = outline.copy(alpha = 0.6f), start = Offset(center.x - r, center.y), end = Offset(center.x + r, center.y))
                        drawLine(color = outline.copy(alpha = 0.6f), start = Offset(center.x, center.y - r), end = Offset(center.x, center.y + r))

                        val maxOffset = r - 22.dp.toPx()
                        val dx = (-relRoll / 45f).coerceIn(-1f, 1f) * maxOffset
                        val dy = (relPitch / 45f).coerceIn(-1f, 1f) * maxOffset
                        val bubbleCenter = Offset(center.x + dx, center.y + dy)
                        val bubbleColor = if (isLevel) SuccessGreenLight else primaryColor
                        drawCircle(color = bubbleColor.copy(alpha = 0.2f), radius = 23.dp.toPx(), center = bubbleCenter)
                        drawCircle(color = bubbleColor, radius = 17.dp.toPx(), center = bubbleCenter)
                        drawCircle(color = Color.White.copy(alpha = 0.35f), radius = 5.dp.toPx(), center = Offset(bubbleCenter.x - 5.dp.toPx(), bubbleCenter.y - 5.dp.toPx()))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { zeroPitch = pitchDeg; zeroRoll = rollDeg },
                        shape = CircleShape,
                        modifier = Modifier.weight(1.4f).height(48.dp)
                    ) {
                        Text("Zero Surface")
                    }
                    OutlinedButton(
                        onClick = { zeroPitch = 0f; zeroRoll = 0f },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Reset")
                    }
                }
            }
        }
    }
}

// ---------- 3. DIGITAL RULER (CALIBRATED) ----------
@Composable
fun RulerScreen(
    scaleFactor: Float,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as EverydayApp
    val scope = rememberCoroutineScope()
    val metrics = context.resources.displayMetrics
    val pxPerMm = (metrics.ydpi / 25.4f) * scaleFactor

    var marker1Px by remember { mutableFloatStateOf(pxPerMm * 10f) }
    var marker2Px by remember { mutableFloatStateOf(pxPerMm * 60f) }
    var showCalibrate by remember { mutableStateOf(false) }
    var tempScale by remember(scaleFactor) { mutableFloatStateOf(scaleFactor) }

    val measuredMm = abs(marker2Px - marker1Px) / pxPerMm
    val measuredIn = measuredMm / 25.4f
    val primaryColor = MaterialTheme.colorScheme.primary

    if (showCalibrate) {
        val cardWidthPx = (metrics.ydpi / 25.4f) * tempScale * 85.60f
        AlertDialog(
            onDismissRequest = { showCalibrate = false },
            title = { Text("Calibrate Ruler Scale") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Place a standard bank/ID card (85.60 mm) against the bar below and adjust the slider until it matches exactly.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(color = primaryColor, size = androidx.compose.ui.geometry.Size(cardWidthPx.coerceAtMost(size.width), size.height))
                        }
                    }
                    Slider(value = tempScale, onValueChange = { tempScale = it }, valueRange = 0.7f..1.3f)
                    Text("Scale factor: ${String.format(Locale.US, "%.3f", tempScale)}×", style = MaterialTheme.typography.labelMedium)
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch { app.preferences.setRulerScaleFactor(tempScale) }
                    showCalibrate = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { tempScale = 1f }) { Text("Reset 1.0") } }
        )
    }

    AppletScaffold(
        title = "Digital Ruler",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        actions = {
            TextButton(onClick = { showCalibrate = true }) { Text("Calibrate") }
        }
    ) { mod ->
        val onSurface = MaterialTheme.colorScheme.onSurface
        val primary = MaterialTheme.colorScheme.primary
        val tertiary = MaterialTheme.colorScheme.tertiary

        Row(modifier = mod.fillMaxSize()) {
            // Left metric ruler scale + drag surface
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(pxPerMm) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val y = change.position.y
                            if (abs(y - marker1Px) <= abs(y - marker2Px)) {
                                marker1Px = (marker1Px + dragAmount.y).coerceIn(0f, size.height.toFloat())
                            } else {
                                marker2Px = (marker2Px + dragAmount.y).coerceIn(0f, size.height.toFloat())
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val totalMm = (size.height / pxPerMm).toInt()
                    for (mm in 0..totalMm) {
                        val y = mm * pxPerMm
                        val len = when {
                            mm % 10 == 0 -> 44.dp.toPx()
                            mm % 5 == 0 -> 28.dp.toPx()
                            else -> 16.dp.toPx()
                        }
                        drawLine(
                            color = onSurface.copy(alpha = if (mm % 10 == 0) 0.9f else 0.45f),
                            start = Offset(0f, y),
                            end = Offset(len, y),
                            strokeWidth = if (mm % 10 == 0) 2.dp.toPx() else 1.dp.toPx()
                        )
                    }
                    // Inch ticks on right side of ruler strip
                    val pxPerEighth = (pxPerMm * 25.4f) / 8f
                    val totalEighths = (size.height / pxPerEighth).toInt()
                    for (e in 0..totalEighths) {
                        val y = e * pxPerEighth
                        val len = when {
                            e % 8 == 0 -> 40.dp.toPx()
                            e % 4 == 0 -> 28.dp.toPx()
                            e % 2 == 0 -> 18.dp.toPx()
                            else -> 10.dp.toPx()
                        }
                        drawLine(
                            color = primary.copy(alpha = 0.75f),
                            start = Offset(size.width - len, y),
                            end = Offset(size.width, y),
                            strokeWidth = if (e % 8 == 0) 2.dp.toPx() else 1.dp.toPx()
                        )
                    }

                    // Caliper zone & lines
                    val topY = minOf(marker1Px, marker2Px)
                    val botY = maxOf(marker1Px, marker2Px)
                    drawRect(
                        color = primary.copy(alpha = 0.12f),
                        topLeft = Offset(0f, topY),
                        size = androidx.compose.ui.geometry.Size(size.width, botY - topY)
                    )
                    drawLine(color = tertiary, start = Offset(0f, marker1Px), end = Offset(size.width, marker1Px), strokeWidth = 2.5.dp.toPx())
                    drawLine(color = primary, start = Offset(0f, marker2Px), end = Offset(size.width, marker2Px), strokeWidth = 2.5.dp.toPx())
                }
            }

            // Readout column
            Column(
                modifier = Modifier
                    .width(164.dp)
                    .fillMaxHeight()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.End
            ) {
                OemHeroCard {
                    Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth()) {
                        Text("SPAN", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f mm", measuredMm),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = String.format(Locale.US, "%.2f cm", measuredMm / 10f),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = String.format(Locale.US, "%.2f in", measuredIn),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "Drag anywhere on the ruler strip to adjust caliper lines.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

// ---------- 4. PROTRACTOR ----------
@Composable
fun ProtractorScreen(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    var angle1 by remember { mutableFloatStateOf(0f) }
    var angle2 by remember { mutableFloatStateOf(45f) }
    val diff = ((angle2 - angle1) + 360f) % 360f
    val acuteOrObtuse = if (diff > 180f) 360f - diff else diff

    AppletScaffold(
        title = "Protractor",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        val primary = MaterialTheme.colorScheme.primary
        val tertiary = MaterialTheme.colorScheme.tertiary
        val surfaceColor = MaterialTheme.colorScheme.surface
        val onSurface = MaterialTheme.colorScheme.onSurface
        val outline = MaterialTheme.colorScheme.outlineVariant

        Column(
            modifier = mod.padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            OemHeroCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("MEASURED ANGLE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            String.format(Locale.US, "%.1f°", acuteOrObtuse),
                            style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold,
                            color = primary
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("REFLEX", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            String.format(Locale.US, "%.1f°", 360f - acuteOrObtuse),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(300.dp)
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val touched = ((Math.toDegrees(atan2((change.position.y - cy).toDouble(), (change.position.x - cx).toDouble())) + 360.0) % 360.0).toFloat()
                            val d1 = minAngleDiff(touched, angle1)
                            val d2 = minAngleDiff(touched, angle2)
                            if (d1 < d2) angle1 = touched else angle2 = touched
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f - 16.dp.toPx()
                    drawCircle(color = surfaceColor, radius = r)
                    drawCircle(color = outline.copy(alpha = 0.65f), radius = r, style = Stroke(width = 1.5.dp.toPx()))
                    for (deg in 0 until 360 step 5) {
                        val rad = Math.toRadians(deg.toDouble())
                        val inner = r - if (deg % 30 == 0) 18.dp.toPx() else if (deg % 10 == 0) 11.dp.toPx() else 6.dp.toPx()
                        drawLine(
                            color = onSurface.copy(alpha = if (deg % 30 == 0) 0.7f else 0.28f),
                            start = Offset(center.x + (inner * cos(rad)).toFloat(), center.y + (inner * sin(rad)).toFloat()),
                            end = Offset(center.x + (r * cos(rad)).toFloat(), center.y + (r * sin(rad)).toFloat()),
                            strokeWidth = if (deg % 30 == 0) 2.dp.toPx() else 1.dp.toPx()
                        )
                    }
                    // Arc fill
                    val sweep = if (diff <= 180f) diff else -(360f - diff)
                    drawArc(
                        color = primary.copy(alpha = 0.18f),
                        startAngle = angle1,
                        sweepAngle = sweep,
                        useCenter = true,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f)
                    )
                    // Arm 1
                    val r1 = Math.toRadians(angle1.toDouble())
                    val p1 = Offset(center.x + (r * cos(r1)).toFloat(), center.y + (r * sin(r1)).toFloat())
                    drawLine(color = tertiary, start = center, end = p1, strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(color = tertiary, radius = 11.dp.toPx(), center = p1)
                    drawCircle(color = surfaceColor, radius = 4.dp.toPx(), center = p1)
                    // Arm 2
                    val r2 = Math.toRadians(angle2.toDouble())
                    val p2 = Offset(center.x + (r * cos(r2)).toFloat(), center.y + (r * sin(r2)).toFloat())
                    drawLine(color = primary, start = center, end = p2, strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(color = primary, radius = 11.dp.toPx(), center = p2)
                    drawCircle(color = surfaceColor, radius = 4.dp.toPx(), center = p2)
                    // Pivot
                    drawCircle(color = onSurface, radius = 5.dp.toPx(), center = center)
                }
            }

            TonalSectionCard {
                Text(
                    "Drag either colored handle around the dial to measure angles.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// ---------- 5. GPS, SPEEDOMETER & ALTITUDE ----------
@SuppressLint("MissingPermission")
@Composable
fun GpsSpeedScreen(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var hasLocPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { map ->
        hasLocPerm = map[Manifest.permission.ACCESS_FINE_LOCATION] == true || map[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    var latestLoc by remember { mutableStateOf<Location?>(null) }
    var maxSpeedKmh by remember { mutableFloatStateOf(0f) }

    DisposableEffect(hasLocPerm) {
        if (!hasLocPerm) return@DisposableEffect onDispose {}
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val listener = LocationListener { loc ->
            latestLoc = loc
            val kmh = if (loc.hasSpeed()) loc.speed * 3.6f else 0f
            if (kmh > maxSpeedKmh) maxSpeedKmh = kmh
        }
        runCatching {
            val lastGps = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            val lastNet = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            latestLoc = lastGps ?: lastNet
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, listener)
            }
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 3000L, 0f, listener)
            }
        }
        onDispose { runCatching { lm.removeUpdates(listener) } }
    }

    AppletScaffold(
        title = "GPS, Speed & Altitude",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        LazyColumn(modifier = mod, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (!hasLocPerm) {
                item {
                    TonalSectionCard {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Location Permission Required", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "GPS Coordinates, Speedometer, and Altitude read hardware GNSS signals strictly on-device without transmitting your location.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = {
                                launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                            },
                            shape = CircleShape,
                            modifier = Modifier.height(48.dp)
                        ) { Text("Grant Location Access") }
                    }
                }
            } else {
                val loc = latestLoc
                val speedKmh = if (loc != null && loc.hasSpeed()) loc.speed * 3.6f else 0f
                val speedMph = speedKmh * 0.621371f
                val altM = if (loc != null && loc.hasAltitude()) loc.altitude else null

                item {
                    OemHeroCard {
                        Text("LIVE SPEEDOMETER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${String.format(Locale.US, "%.1f", speedKmh)} km/h",
                            style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)) {
                                Text(
                                    "${String.format(Locale.US, "%.1f", speedMph)} mph",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)) {
                                Text(
                                    "Peak ${String.format(Locale.US, "%.1f", maxSpeedKmh)} km/h",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                item {
                    TonalSectionCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("GPS Coordinates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            if (loc != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.size(40.dp).clip(CircleShape).clickable {
                                        copyToClipboard(context, "Coordinates", "${loc.latitude}, ${loc.longitude}")
                                    }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy coordinates", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        if (loc == null) {
                            Text("Waiting for GNSS / location fix… Step near a window for faster GPS lock.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            KeyValueRow("Latitude", String.format(Locale.US, "%.6f°", loc.latitude))
                            KeyValueRow("Longitude", String.format(Locale.US, "%.6f°", loc.longitude))
                            KeyValueRow("DMS Format", "${toDms(loc.latitude, true)}  ${toDms(loc.longitude, false)}")
                            KeyValueRow("Accuracy", "±${loc.accuracy.toInt()} m")
                            KeyValueRow("Altitude", if (altM != null) "${String.format(Locale.US, "%.1f", altM)} m (${String.format(Locale.US, "%.0f", altM * 3.28084)} ft)" else "Unavailable")
                        }
                    }
                }
            }
        }
    }
}

// ---------- 6. SUN TIMES, WORLD CLOCK & TIME-ZONE CONVERTER ----------
@Composable
fun SunWorldClockScreen(
    worldClockZones: List<String>,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as EverydayApp
    val scope = rememberCoroutineScope()

    var tab by remember { mutableIntStateOf(0) } // 0=World Clock, 1=Sun Times, 2=TZ Converter
    var nowInstant by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowInstant = Instant.now()
        }
    }

    var showAddCity by remember { mutableStateOf(false) }
    var citySearch by remember { mutableStateOf("") }

    if (showAddCity) {
        val matching = ReferenceData.cities.filter {
            citySearch.isBlank() || it.name.contains(citySearch, true) || it.country.contains(citySearch, true)
        }
        AlertDialog(
            onDismissRequest = { showAddCity = false },
            title = { Text("Add World Clock City") },
            text = {
                Column(modifier = Modifier.height(340.dp)) {
                    OutlinedTextField(
                        value = citySearch,
                        onValueChange = { citySearch = it },
                        label = { Text("Search city…") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn {
                        items(matching) { city ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val next = (worldClockZones + city.timeZoneId).distinct()
                                        scope.launch { app.preferences.setWorldClockZones(next) }
                                        showAddCity = false
                                    }
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${city.name}, ${city.country}", style = MaterialTheme.typography.bodyMedium)
                                Text(city.timeZoneId, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAddCity = false }) { Text("Close") } }
        )
    }

    AppletScaffold(
        title = "Sun Times & World Clock",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        LazyColumn(modifier = mod, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                OemSegmentedTabs(
                    options = listOf("World Clock", "Sun Times", "TZ Converter"),
                    selectedIndex = tab,
                    onSelect = { tab = it }
                )
            }

            when (tab) {
                0 -> {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            SectionLabel("Saved Time Zones")
                            OutlinedButton(onClick = { showAddCity = true }, shape = CircleShape) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add City")
                            }
                        }
                    }
                    item {
                        OemGroupedCard {
                            worldClockZones.forEachIndexed { idx, tzId ->
                                val zone = runCatching { ZoneId.of(tzId) }.getOrElse { ZoneId.systemDefault() }
                                val zdt = nowInstant.atZone(zone)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tzId.substringAfter("/").replace("_", " "), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Text(zdt.format(DateTimeFormatter.ofPattern("EEE, MMM d • O")), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        zdt.format(DateTimeFormatter.ofPattern("hh:mm a")),
                                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(onClick = {
                                        scope.launch { app.preferences.setWorldClockZones(worldClockZones.filter { it != tzId }) }
                                    }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove timezone", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (idx < worldClockZones.lastIndex) OemGroupDivider()
                            }
                        }
                    }
                }
                1 -> item {
                    var selectedCity by remember { mutableStateOf(ReferenceData.cities.first()) }
                    var query by remember { mutableStateOf("") }
                    val sun = remember(selectedCity) {
                        IslamicCalculations.calculatePrayerTimes(
                            LocalDate.now(),
                            selectedCity.latitude,
                            selectedCity.longitude,
                            selectedCity.timeZoneId,
                            PrayerCalcMethod.MWL
                        )
                    }
                    val fmt = DateTimeFormatter.ofPattern("h:mm a")
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OemHeroCard {
                            Text("SOLAR SCHEDULE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${selectedCity.name}, ${selectedCity.country}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(10.dp))
                            KeyValueRow("Sunrise", sun.sunrise.format(fmt))
                            KeyValueRow("Solar Noon", sun.solarNoon.format(fmt))
                            KeyValueRow("Sunset", sun.sunsetOrMaghrib())
                            KeyValueRow("Daylight Length", "${sun.dayLengthMinutes / 60}h ${sun.dayLengthMinutes % 60}m")
                        }
                        TonalSectionCard {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                label = { Text("Change city…") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            ReferenceData.cities.filter { query.isBlank() || it.name.contains(query, true) }.take(8).forEachIndexed { idx, c ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedCity = c }
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${c.name}, ${c.country}", style = MaterialTheme.typography.bodyMedium, fontWeight = if (c == selectedCity) FontWeight.SemiBold else FontWeight.Normal)
                                    if (c == selectedCity) Text("Selected", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                }
                                if (idx < 7) OemGroupDivider()
                            }
                        }
                    }
                }
                else -> item {
                    val zoneChoices = remember {
                        listOf("UTC", "America/New_York", "America/Los_Angeles", "Europe/London", "Europe/Paris", "Asia/Dubai", "Asia/Riyadh", "Asia/Karachi", "Asia/Kolkata", "Asia/Singapore", "Asia/Tokyo", "Australia/Sydney")
                    }
                    var fromZone by remember { mutableStateOf(ZoneId.systemDefault().id) }
                    var toZone by remember { mutableStateOf("Europe/London") }
                    var hourSlider by remember { mutableFloatStateOf(LocalTime.now().hour.toFloat()) }

                    val fromZdt = ZonedDateTime.of(LocalDate.now(), LocalTime.of(hourSlider.toInt().coerceIn(0, 23), 0), runCatching { ZoneId.of(fromZone) }.getOrElse { ZoneId.systemDefault() })
                    val toZdt = fromZdt.withZoneSameInstant(runCatching { ZoneId.of(toZone) }.getOrElse { ZoneId.of("UTC") })
                    val fmt = DateTimeFormatter.ofPattern("EEE • h:mm a")

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OemHeroCard {
                            KeyValueRow("Source ($fromZone)", fromZdt.format(fmt))
                            KeyValueRow("Target ($toZone)", toZdt.format(fmt))
                        }
                        TonalSectionCard {
                            Text("Select Hour (${hourSlider.toInt()}:00)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Slider(value = hourSlider, onValueChange = { hourSlider = it }, valueRange = 0f..23f, steps = 22)
                            Spacer(Modifier.height(10.dp))
                            SectionLabel("From Time Zone")
                            Spacer(Modifier.height(4.dp))
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                zoneChoices.forEach { z ->
                                    ZonePill(label = z.substringAfter("/").replace("_", " "), selected = fromZone == z) { fromZone = z }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            SectionLabel("To Time Zone")
                            Spacer(Modifier.height(4.dp))
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                zoneChoices.forEach { z ->
                                    ZonePill(label = z.substringAfter("/").replace("_", " "), selected = toZone == z) { toZone = z }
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
private fun ZonePill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.clip(CircleShape).clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

private fun com.example.domain.DailyPrayerSchedule.sunsetOrMaghrib(): String =
    maghrib.format(DateTimeFormatter.ofPattern("h:mm a"))

fun smoothAngle(current: Float, target: Float, alpha: Float): Float {
    var diff = ((target - current + 540f) % 360f) - 180f
    return ((current + alpha * diff) + 360f) % 360f
}

private fun minAngleDiff(a: Float, b: Float): Float {
    val d = abs(a - b) % 360f
    return if (d > 180f) 360f - d else d
}

fun cardinalDirection(deg: Float): String {
    val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val idx = (((deg + 22.5f) % 360f) / 45f).toInt()
    return dirs[idx.coerceIn(0, 7)]
}

private fun toDms(coord: Double, isLat: Boolean): String {
    val dir = if (isLat) (if (coord >= 0) "N" else "S") else (if (coord >= 0) "E" else "W")
    val a = abs(coord)
    val d = a.toInt()
    val mFloat = (a - d) * 60.0
    val m = mFloat.toInt()
    val s = (mFloat - m) * 60.0
    return String.format(Locale.US, "%d°%02d'%.1f\"%s", d, m, s, dir)
}
