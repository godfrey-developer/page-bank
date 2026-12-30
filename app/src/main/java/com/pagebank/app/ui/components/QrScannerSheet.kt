package com.pagebank.app.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.pagebank.app.data.util.QrCodeGenerator
import com.pagebank.app.data.util.UrlExtractor
import com.pagebank.app.ui.PendingIncomingLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

enum class ScanMode {
    QR,
    TEXT_LINK
}

@OptIn(ExperimentalMaterial3Api::class)
@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
fun QrScannerSheet(
    initialMode: ScanMode = ScanMode.QR,
    onDismiss: () -> Unit,
    onLinkScanned: (PendingIncomingLink) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    val currentMode by rememberUpdatedState(mode)

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    var scanHandled by remember { mutableStateOf(false) }
    var isOcrPaused by remember { mutableStateOf(false) }
    val currentOcrPaused by rememberUpdatedState(isOcrPaused)
    var detectedLinks by remember { mutableStateOf<List<String>>(emptyList()) }
    val currentDetectedLinks by rememberUpdatedState(detectedLinks)
    var lastOcrMs by remember { mutableLongStateOf(0L) }
    val ocrBusy = remember { AtomicBoolean(false) }

    var statusMessage by remember(initialMode) {
        mutableStateOf(
            if (initialMode == ScanMode.QR) {
                "Point your camera at a Pages Bank or link QR code"
            } else {
                "Point your camera at a printed or on-screen web link"
            }
        )
    }

    val textRecognizer = remember {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            statusMessage = "Camera permission declined. You can still scan an image from Gallery."
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            statusMessage = if (mode == ScanMode.QR) {
                "Reading QR code from image…"
            } else {
                "Reading text links from image…"
            }
            val bitmap = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }.getOrNull()
            }
            if (bitmap == null) {
                statusMessage = "Could not open that image."
                onError("Could not open selected image")
                return@launch
            }

            if (mode == ScanMode.QR) {
                val decoded = withContext(Dispatchers.IO) {
                    QrCodeGenerator.decodeQrFromBitmap(bitmap)
                }
                if (decoded.isNullOrBlank()) {
                    statusMessage = "No QR code found in that image. Switch to Text Link or try a clearer photo."
                    onError("No QR code found in selected image")
                } else {
                    val parsed = QrCodeGenerator.parseScannedPayload(decoded)
                    if (parsed != null) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLinkScanned(parsed)
                    } else {
                        statusMessage = "QR code does not contain a web link."
                    }
                }
            } else {
                val inputImage = InputImage.fromBitmap(bitmap, 0)
                textRecognizer.process(inputImage)
                    .addOnSuccessListener { visionText ->
                        val urls = UrlExtractor.extractUrlsFromOcrText(visionText.text)
                        if (urls.isEmpty()) {
                            statusMessage = "No web link found in that image. Try cropping closer to the URL."
                            onError("No text link found in selected image")
                        } else if (urls.size == 1) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLinkScanned(PendingIncomingLink(url = urls.first()))
                        } else {
                            detectedLinks = (urls + detectedLinks).distinct()
                            isOcrPaused = true
                            statusMessage = "Found ${urls.size} links — tap one below to save"
                        }
                    }
                    .addOnFailureListener {
                        statusMessage = "Could not read text from that image."
                        onError("Text scan failed")
                    }
            }
        }
    }

    LaunchedEffect(mode) {
        isOcrPaused = false
        statusMessage = if (mode == ScanMode.QR) {
            "Point your camera at a Pages Bank or link QR code"
        } else {
            "Point your camera at a printed or on-screen web link"
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose {
            analyzerExecutor.shutdown()
            runCatching { textRecognizer.close() }
            runCatching { activeCamera?.cameraControl?.enableTorch(false) }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (mode == ScanMode.QR) Icons.Rounded.QrCodeScanner else Icons.Rounded.DocumentScanner,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (mode == ScanMode.QR) "Scan QR Code" else "Scan Text Link",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = if (mode == ScanMode.QR) {
                            "Instant barcode & QR link capture"
                        } else {
                            "Read URLs from screens, posters, or paper"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (hasCameraPermission && activeCamera?.cameraInfo?.hasFlashUnit() == true) {
                    IconButton(
                        onClick = {
                            val next = !torchEnabled
                            torchEnabled = next
                            activeCamera?.cameraControl?.enableTorch(next)
                        }
                    ) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = "Toggle flashlight"
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mode switcher: QR Code | Text Link
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = mode == ScanMode.QR,
                    onClick = { mode = ScanMode.QR },
                    leadingIcon = {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("QR Code", maxLines = 1) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = mode == ScanMode.TEXT_LINK,
                    onClick = { mode = ScanMode.TEXT_LINK },
                    leadingIcon = {
                        Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Text Link", maxLines = 1) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (mode == ScanMode.QR) 1f else 1.25f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF101320)),
                contentAlignment = Alignment.Center
            ) {
                if (hasCameraPermission) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            val previewView = PreviewView(ctx).apply {
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                            }
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                            cameraProviderFuture.addListener({
                                val cameraProvider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val analysis = ImageAnalysis.Builder()
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                    .also { imageAnalysis ->
                                        imageAnalysis.setAnalyzer(analyzerExecutor) { imageProxy ->
                                            when (currentMode) {
                                                ScanMode.QR -> {
                                                    try {
                                                        if (!scanHandled) {
                                                            val yPlane = imageProxy.planes.firstOrNull()
                                                            if (yPlane != null) {
                                                                val buffer = yPlane.buffer
                                                                val bytes = ByteArray(buffer.remaining())
                                                                buffer.get(bytes)
                                                                val raw = QrCodeGenerator.decodeQrFromYPlane(
                                                                    yBytes = bytes,
                                                                    width = imageProxy.width,
                                                                    height = imageProxy.height
                                                                )
                                                                if (!raw.isNullOrBlank()) {
                                                                    val parsed = QrCodeGenerator.parseScannedPayload(raw)
                                                                    if (parsed != null) {
                                                                        scanHandled = true
                                                                        ContextCompat.getMainExecutor(ctx).execute {
                                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                            onLinkScanned(parsed)
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    } finally {
                                                        imageProxy.close()
                                                    }
                                                }

                                                ScanMode.TEXT_LINK -> {
                                                    val now = System.currentTimeMillis()
                                                    val mediaImage = imageProxy.image
                                                    if (currentOcrPaused || mediaImage == null || now - lastOcrMs < 450L || !ocrBusy.compareAndSet(false, true)) {
                                                        imageProxy.close()
                                                    } else {
                                                        lastOcrMs = now
                                                        val inputImage = InputImage.fromMediaImage(
                                                            mediaImage,
                                                            imageProxy.imageInfo.rotationDegrees
                                                        )
                                                        textRecognizer.process(inputImage)
                                                            .addOnSuccessListener { visionText ->
                                                                val urls = UrlExtractor.extractUrlsFromOcrText(visionText.text)
                                                                if (urls.isNotEmpty()) {
                                                                    ContextCompat.getMainExecutor(ctx).execute {
                                                                        val existing = currentDetectedLinks
                                                                        val merged = (urls + existing).distinct().take(6)
                                                                        if (merged.size > existing.size) {
                                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                        }
                                                                        detectedLinks = merged
                                                                        statusMessage = "Tap a detected link below to save"
                                                                    }
                                                                }
                                                            }
                                                            .addOnCompleteListener {
                                                                ocrBusy.set(false)
                                                                imageProxy.close()
                                                            }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                runCatching {
                                    cameraProvider.unbindAll()
                                    activeCamera = cameraProvider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        analysis
                                    )
                                }.onFailure {
                                    statusMessage = "Camera unavailable. Try scanning an image from Gallery."
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        }
                    )

                    // Adaptive viewfinder: square for QR, wide horizontal strip for text URLs
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    ) {
                        drawRect(color = Color.Black.copy(alpha = 0.46f))
                        val boxWidth = if (mode == ScanMode.QR) size.minDimension * 0.66f else size.width * 0.86f
                        val boxHeight = if (mode == ScanMode.QR) boxWidth else size.height * 0.34f
                        val left = (size.width - boxWidth) / 2f
                        val top = (size.height - boxHeight) / 2f
                        drawRoundRect(
                            topLeft = Offset(left, top),
                            size = Size(boxWidth, boxHeight),
                            cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                            color = Color.Transparent,
                            blendMode = BlendMode.Clear
                        )
                        drawRoundRect(
                            topLeft = Offset(left, top),
                            size = Size(boxWidth, boxHeight),
                            cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                            color = if (mode == ScanMode.TEXT_LINK && detectedLinks.isNotEmpty()) {
                                Color(0xFF4ADE80)
                            } else {
                                Color.White
                            },
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }

                    if (mode == ScanMode.TEXT_LINK) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.58f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp)
                                .clickable { isOcrPaused = !isOcrPaused }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isOcrPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isOcrPaused) "Resume scanning" else "Pause to pick",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                        ) {
                            Icon(
                                imageVector = if (mode == ScanMode.QR) Icons.Rounded.QrCodeScanner else Icons.Rounded.DocumentScanner,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier
                                    .padding(16.dp)
                                    .size(44.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Camera access is needed to scan links live.",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Allow Camera")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            // Detected URLs list (Text Link OCR mode)
            if (mode == ScanMode.TEXT_LINK && detectedLinks.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Detected link${if (detectedLinks.size == 1) "" else "s"} (${detectedLinks.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(
                        onClick = {
                            detectedLinks = emptyList()
                            isOcrPaused = false
                            statusMessage = "Point your camera at a printed or on-screen web link"
                        }
                    ) {
                        Text("Clear")
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 210.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    detectedLinks.forEach { url ->
                        val platform = UrlExtractor.detectPlatform(url)
                        val sourceLabel = UrlExtractor.formatSourceDisplayName(UrlExtractor.extractSourceKey(url))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLinkScanned(PendingIncomingLink(url = url))
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = platformIcon(platform),
                                    contentDescription = null,
                                    tint = platformBadgeColor(platform),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sourceLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = url,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.AddLink,
                                    contentDescription = "Use link",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { galleryLauncher.launch("image/*") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Scan from Gallery", maxLines = 1)
                }
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.55f)
                        .height(48.dp)
                ) {
                    Text("Close", maxLines = 1)
                }
            }
        }
    }
}
