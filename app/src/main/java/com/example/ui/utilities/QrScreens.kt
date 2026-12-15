package com.example.ui.utilities

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.EverydayApp
import com.example.data.local.ScanHistoryEntity
import com.example.ui.components.AppletScaffold
import com.example.ui.components.OemGroupDivider
import com.example.ui.components.OemGroupedCard
import com.example.ui.components.OemHeroCard
import com.example.ui.components.OemSegmentedTabs
import com.example.ui.components.SectionLabel
import com.example.ui.components.TonalSectionCard
import com.example.ui.components.copyToClipboard
import com.example.ui.theme.JetBrainsMono
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

// ---------- 1. QR & BARCODE SCANNER ----------
@OptIn(ExperimentalGetImage::class)
@Composable
fun QrScannerScreen(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as EverydayApp
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val history by app.database.scanHistoryDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasCameraPerm = it
    }

    var latestValue by remember { mutableStateOf<String?>(null) }
    var latestFormat by remember { mutableStateOf("") }
    var scanError by remember { mutableStateOf<String?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    val scanner = remember {
        val opts = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
            .build()
        BarcodeScanning.getClient(opts)
    }
    val executor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            executor.shutdown()
            scanner.close()
        }
    }

    fun recordScan(raw: String, formatInt: Int) {
        val fmtLabel = when (formatInt) {
            Barcode.FORMAT_QR_CODE -> "QR Code"
            Barcode.FORMAT_EAN_13 -> "EAN-13"
            Barcode.FORMAT_EAN_8 -> "EAN-8"
            Barcode.FORMAT_UPC_A -> "UPC-A"
            Barcode.FORMAT_CODE_128 -> "Code 128"
            else -> "Barcode"
        }
        val typeLabel = when {
            raw.startsWith("http://") || raw.startsWith("https://") -> "URL"
            raw.startsWith("WIFI:") -> "Wi-Fi"
            else -> "Text"
        }
        scanError = null
        if (raw != latestValue) {
            latestValue = raw
            latestFormat = fmtLabel
            scope.launch {
                if (typeLabel != "Wi-Fi") app.database.scanHistoryDao().insert(
                    ScanHistoryEntity(rawValue = raw, formatLabel = fmtLabel, typeLabel = typeLabel)
                )
            }
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val img = InputImage.fromFilePath(context, uri)
                scanner.process(img).addOnSuccessListener { barcodes ->
                    val first = barcodes.firstOrNull()
                    val raw = first?.rawValue
                    if (!raw.isNullOrBlank()) {
                        recordScan(raw, first.format)
                    } else {
                        scanError = "No QR or barcode detected in the selected image."
                    }
                }.addOnFailureListener { scanError = "The selected image could not be scanned." }
            }.onFailure { scanError = "The selected image could not be opened." }
        }
    }

    AppletScaffold(
        title = "QR & Barcode Scanner",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        LazyColumn(modifier = mod, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (!hasCameraPerm) {
                item {
                    TonalSectionCard {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Camera Permission Needed", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Camera access is used only on-device to scan QR codes and product barcodes. You can also scan an image from your gallery without Camera permission.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { permLauncher.launch(Manifest.permission.CAMERA) }, shape = CircleShape) {
                                Text("Enable Camera")
                            }
                            OutlinedButton(
                                onClick = { galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                shape = CircleShape
                            ) {
                                Text("Scan Photo")
                            }
                        }
                    }
                }
            } else {
                item {
                    val primaryAccent = MaterialTheme.colorScheme.primary
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(Color.Black)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx)
                                val providerFuture = ProcessCameraProvider.getInstance(ctx)
                                providerFuture.addListener({
                                    val provider = providerFuture.get()
                                    val preview = Preview.Builder().build().apply {
                                        surfaceProvider = previewView.surfaceProvider
                                    }
                                    val analysis = ImageAnalysis.Builder()
                                        .setTargetResolution(Size(1280, 720))
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()
                                    analysis.setAnalyzer(executor) { imageProxy ->
                                        val mediaImage = imageProxy.image
                                        if (mediaImage != null) {
                                            val input = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                                            scanner.process(input)
                                                .addOnSuccessListener { list ->
                                                    val first = list.firstOrNull()
                                                    val raw = first?.rawValue
                                                    if (!raw.isNullOrBlank()) {
                                                        recordScan(raw, first.format)
                                                    }
                                                }
                                                .addOnCompleteListener { imageProxy.close() }
                                        } else {
                                            imageProxy.close()
                                        }
                                    }
                                    runCatching {
                                        provider.unbindAll()
                                        boundCamera = provider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            analysis
                                        )
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        // Viewfinder corner brackets
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val boxSize = size.minDimension * 0.56f
                            val left = (size.width - boxSize) / 2f
                            val top = (size.height - boxSize) / 2f - 10.dp.toPx()
                            val right = left + boxSize
                            val bottom = top + boxSize
                            val arm = 24.dp.toPx()
                            val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            val path = Path().apply {
                                // Top-left
                                moveTo(left, top + arm); lineTo(left, top); lineTo(left + arm, top)
                                // Top-right
                                moveTo(right - arm, top); lineTo(right, top); lineTo(right, top + arm)
                                // Bottom-right
                                moveTo(right, bottom - arm); lineTo(right, bottom); lineTo(right - arm, bottom)
                                // Bottom-left
                                moveTo(left + arm, bottom); lineTo(left, bottom); lineTo(left, bottom - arm)
                            }
                            drawPath(path, color = primaryAccent.copy(alpha = 0.9f), style = stroke)
                            drawLine(
                                color = Color.White.copy(alpha = 0.35f),
                                start = Offset(left + 12.dp.toPx(), (top + bottom) / 2f),
                                end = Offset(right - 12.dp.toPx(), (top + bottom) / 2f),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.6f)
                            ) {
                                IconButton(onClick = {
                                    torchOn = !torchOn
                                    boundCamera?.cameraControl?.enableTorch(torchOn)
                                }) {
                                    Icon(
                                        if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                                        contentDescription = "Toggle flash",
                                        tint = Color.White
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.6f)
                            ) {
                                TextButton(onClick = {
                                    galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = Color.White)
                                    Spacer(Modifier.width(6.dp))
                                    Text("From Photo", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            scanError?.let { error ->
                item { TonalSectionCard { Text(error, color = MaterialTheme.colorScheme.error) } }
            }
            latestValue?.let { value ->
                item {
                    OemHeroCard {
                        Text("SCANNED ($latestFormat)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Text(value, style = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono), fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { copyToClipboard(context, "Scanned Code", value, sensitive = value.startsWith("WIFI:", true)) }, shape = CircleShape) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy")
                            }
                            if (value.startsWith("http://") || value.startsWith("https://")) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(value)))
                                        }
                                    },
                                    shape = CircleShape
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Open Link")
                                }
                            }
                        }
                    }
                }
            }

            if (history.isNotEmpty()) {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        SectionLabel("Recent Scans")
                        TextButton(onClick = { scope.launch { app.database.scanHistoryDao().deleteAll() } }) {
                            Text("Clear")
                        }
                    }
                }
                item {
                    OemGroupedCard {
                        history.forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(item.rawValue, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text("${item.formatLabel} • ${item.typeLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { copyToClipboard(context, "Code", item.rawValue) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { scope.launch { app.database.scanHistoryDao().delete(item) } }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (idx < history.lastIndex) OemGroupDivider()
                        }
                    }
                }
            }
        }
    }
}

// ---------- 2. QR & WI-FI QR GENERATOR ----------
@Composable
fun QrGeneratorScreen(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableIntStateOf(0) } // 0=Text/URL, 1=Wi-Fi, 2=Contact/Phone
    var textPayload by remember { mutableStateOf("https://example.com") }

    var ssid by remember { mutableStateOf("") }
    var wifiPass by remember { mutableStateOf("") }
    var wifiSec by remember { mutableStateOf("WPA") }
    var wifiHidden by remember { mutableStateOf(false) }

    var phone by remember { mutableStateOf("") }

    val finalPayload = remember(mode, textPayload, ssid, wifiPass, wifiSec, wifiHidden, phone) {
        when (mode) {
            1 -> {
                buildWifiPayload(ssid, wifiPass, wifiSec, wifiHidden)
            }
            2 -> if (phone.isBlank()) "" else "tel:${phone.trim()}"
            else -> textPayload
        }
    }

    val qrBitmap: Bitmap? = remember(finalPayload) {
        if (finalPayload.isBlank()) null
        else runCatching {
            val size = 512
            val hints = mapOf(EncodeHintType.MARGIN to 4, EncodeHintType.CHARACTER_SET to "UTF-8")
            val matrix = QRCodeWriter().encode(finalPayload, BarcodeFormat.QR_CODE, size, size, hints)
            val pixels = IntArray(size * size) { index ->
                if (matrix[index % size, index / size]) AndroidColor.BLACK else AndroidColor.WHITE
            }
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
            bitmap
        }.getOrNull()
    }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri != null && qrBitmap != null) {
            scope.launch {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        qrBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                }
            }
        }
    }

    AppletScaffold(
        title = "QR & Wi-Fi QR Studio",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        LazyColumn(modifier = mod, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                OemSegmentedTabs(
                    options = listOf("Text / URL", "Wi-Fi QR", "Phone Call"),
                    selectedIndex = mode,
                    onSelect = { mode = it }
                )
            }
            item {
                TonalSectionCard {
                    when (mode) {
                        0 -> {
                            OutlinedTextField(
                                value = textPayload,
                                onValueChange = { textPayload = it },
                                label = { Text("Text or Website URL") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        1 -> {
                            OutlinedTextField(
                                value = ssid,
                                onValueChange = { ssid = it },
                                label = { Text("Wi-Fi Network Name (SSID)") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            if (wifiSec != "nopass") {
                                OutlinedTextField(
                                    value = wifiPass,
                                    onValueChange = { wifiPass = it },
                                    label = { Text("Wi-Fi Password") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(10.dp))
                            }
                            val secKeys = listOf("WPA", "WEP", "nopass")
                            OemSegmentedTabs(
                                options = listOf("WPA/WPA2", "WEP", "Open"),
                                selectedIndex = secKeys.indexOf(wifiSec).coerceAtLeast(0),
                                onSelect = { wifiSec = secKeys[it] }
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Hidden network", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = wifiHidden, onCheckedChange = { wifiHidden = it })
                            }
                        }
                        else -> {
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("Phone Number (e.g., +15551234567)") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            if (qrBitmap != null) {
                item {
                    TonalSectionCard {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = Color.White,
                                modifier = Modifier.size(228.dp)
                            ) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "Generated QR code",
                                    modifier = Modifier.fillMaxSize().padding(12.dp)
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = { saveLauncher.launch("everyday-qr.png") }, shape = CircleShape) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save PNG")
                                }
                                OutlinedButton(onClick = { copyToClipboard(context, "QR Payload", finalPayload) }, shape = CircleShape) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy Data")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


internal fun buildWifiPayload(ssid: String, password: String, security: String, hidden: Boolean): String {
    if (ssid.isEmpty() || (security != "nopass" && password.isEmpty())) return ""
    fun escape(text: String) = buildString {
        text.forEach { character ->
            if (character in "\\;:,") append('\\')
            append(character)
        }
    }
    return buildString {
        append("WIFI:T:").append(security).append(";S:").append(escape(ssid)).append(';')
        if (security != "nopass") append("P:").append(escape(password)).append(';')
        if (hidden) append("H:true;")
        append(';')
    }
}
