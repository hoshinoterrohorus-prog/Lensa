package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.LocationInfo
import com.example.getStoredAppCheckDebugToken
import com.example.ui.ScanMode
import com.example.ui.ScanUiState
import com.example.ui.components.RangefinderFrame
import com.example.ui.theme.BonePaper
import com.example.ui.theme.CarbonInk
import com.example.ui.theme.MatteShutterBlack
import com.example.ui.theme.MatteShutterHairline
import com.example.ui.theme.MatteShutterSurface
import com.example.ui.theme.SignalVermilion

private const val TAG = "ScannerScreen"

@Composable
fun ScannerScreen(
    scanState: ScanUiState,
    scanMode: ScanMode,
    currentLocation: LocationInfo,
    isDetectingLocation: Boolean,
    contentPadding: PaddingValues,
    onSelectScanMode: (ScanMode) -> Unit,
    onOpenLocationSheet: () -> Unit,
    onCaptureBitmap: (android.graphics.Bitmap, Int) -> Unit,
    onPickGalleryUri: (android.net.Uri) -> Unit,
    onRetryScan: () -> Unit,
    onDismissError: () -> Unit,
    onAutoDetectLocation: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraUnavailable by remember { mutableStateOf(false) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var flashEnabled by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) onAutoDetectLocation()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onPickGalleryUri(uri)
    }

    LaunchedEffect(Unit) {
        val hasLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (hasLoc) {
            onAutoDetectLocation()
        } else if (!hasCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                )
            )
        }
    }

    LaunchedEffect(flashEnabled, boundCamera) {
        boundCamera?.cameraControl?.enableTorch(flashEnabled)
    }

    val isAnalyzing = scanState is ScanUiState.Analyzing
    val analyzingBitmap = (scanState as? ScanUiState.Analyzing)?.previewBitmap

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteShutterBlack)
            .padding(bottom = contentPadding.calculateBottomPadding()),
    ) {
        // 1. Matte Hardware Top Plate (Rangefinder Spec Strip)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MatteShutterBlack)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isAnalyzing) SignalVermilion else Color.White.copy(alpha = 0.8f)),
                )
                Text(
                    text = "LENSAHARGA",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                )
            }

            // Sharp Rectangular Location Tag
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MatteShutterSurface)
                    .border(1.dp, MatteShutterHairline, RoundedCornerShape(3.dp))
                    .clickable { onOpenLocationSheet() }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("location_pill"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(SignalVermilion),
                )
                Text(
                    text = if (isDetectingLocation) {
                        "MENCARI GPS…"
                    } else {
                        "${currentLocation.city.ifBlank { currentLocation.displayLabel }.uppercase()} / ${currentLocation.currencyCode}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MatteShutterHairline),
        )

        // 2. Viewfinder Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(MatteShutterBlack),
        ) {
            when {
                analyzingBitmap != null && !analyzingBitmap.isRecycled -> {
                    Image(
                        bitmap = analyzingBitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.scanner_analyzing_title),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.55f)),
                    )
                }

                hasCameraPermission && !cameraUnavailable -> {
                    CameraPreviewView(
                        useFrontCamera = useFrontCamera,
                        onCameraBound = { camera, capture ->
                            boundCamera = camera
                            imageCapture = capture
                        },
                        onCameraError = { cameraUnavailable = true },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                else -> {
                    CameraFallbackPanel(
                        cameraUnavailable = cameraUnavailable,
                        onRequestPermission = {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        onOpenGallery = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    )
                }
            }

            // Rangefinder corner frame
            if ((hasCameraPermission && !cameraUnavailable) || isAnalyzing) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val frameW = minOf(maxWidth, 320.dp)
                    val frameH = minOf(maxHeight, 360.dp)
                    RangefinderFrame(
                        isAnalyzing = isAnalyzing,
                        modifier = Modifier.size(width = frameW, height = frameH),
                    )
                }
            }

            // Minimal Analyzing Readout Strip (two-stage label for AI Enhance -> Catalog)
            val analyzingState = scanState as? ScanUiState.Analyzing
            androidx.compose.animation.AnimatedVisibility(
                visible = isAnalyzing,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MatteShutterBlack.copy(alpha = 0.92f))
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = analyzingState?.statusLabel ?: "MENGKATALOGKAN OBJEK…",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
                        Text(
                            text = if (scanMode == ScanMode.AI_ENHANCE) "ENHANCE" else currentLocation.currencyCode,
                            style = MaterialTheme.typography.labelMedium,
                            color = SignalVermilion,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        color = SignalVermilion,
                        trackColor = MatteShutterHairline,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = analyzingState?.detailLabel
                            ?: "Menghitung harga pasaran ${currentLocation.city.ifBlank { currentLocation.displayLabel }}, kelangkaan & tingkat bahaya",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                }
            }

            // Crisp Error Strip
            androidx.compose.animation.AnimatedVisibility(
                visible = scanState is ScanUiState.Error,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(14.dp),
            ) {
                val errorMsg = (scanState as? ScanUiState.Error)?.message.orEmpty()
                val isAppCheckError = errorMsg.contains("App Check", ignoreCase = true) ||
                    errorMsg.contains("403")
                val debugToken = remember(errorMsg) {
                    if (isAppCheckError) getStoredAppCheckDebugToken(context) else null
                }
                val clipboard = LocalClipboardManager.current
                var tokenCopied by remember(debugToken) { mutableStateOf(false) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BonePaper)
                        .border(1.5.dp, SignalVermilion)
                        .padding(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GAGAL MEMINDAI",
                                style = MaterialTheme.typography.labelSmall,
                                color = SignalVermilion,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = CarbonInk,
                            )
                        }
                        IconButton(
                            onClick = onDismissError,
                            modifier = Modifier.testTag("dismiss_error_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.error_dismiss),
                                tint = CarbonInk,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    if (!debugToken.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "DEBUG TOKEN (daftarkan di Firebase App Check):",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = debugToken,
                            style = MaterialTheme.typography.labelSmall,
                            color = CarbonInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(com.example.ui.theme.SandLedger)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = onRetryScan,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("retry_scan_button"),
                            shape = RoundedCornerShape(3.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CarbonInk,
                                contentColor = BonePaper,
                            ),
                        ) {
                            Text(
                                text = "COBA LAGI",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        if (!debugToken.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(debugToken))
                                    tokenCopied = true
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("copy_debug_token_button"),
                                shape = RoundedCornerShape(3.dp),
                                border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                                    brush = SolidColor(CarbonInk),
                                ),
                            ) {
                                Text(
                                    text = if (tokenCopied) "TERSALIN" else "SALIN TOKEN",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CarbonInk,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Matte Hardware Control Deck (Mechanical Shutter Plate)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MatteShutterHairline),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MatteShutterBlack)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Rangefinder Mode Selector: DEFAULT vs AI ENHANCE
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                Row(
                    modifier = Modifier
                        .border(1.dp, MatteShutterHairline, RoundedCornerShape(3.dp))
                        .background(MatteShutterSurface),
                ) {
                    val isDefault = scanMode == ScanMode.DEFAULT
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .background(if (isDefault) BonePaper else Color.Transparent)
                            .clickable(enabled = !isAnalyzing) { onSelectScanMode(ScanMode.DEFAULT) }
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                            .testTag("mode_default_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "DEFAULT",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDefault) CarbonInk else Color.White.copy(alpha = 0.65f),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(48.dp)
                            .background(MatteShutterHairline),
                    )
                    val isEnhance = scanMode == ScanMode.AI_ENHANCE
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .background(if (isEnhance) SignalVermilion else Color.Transparent)
                            .clickable(enabled = !isAnalyzing) { onSelectScanMode(ScanMode.AI_ENHANCE) }
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                            .testTag("mode_enhance_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (!isEnhance) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(SignalVermilion),
                            )
                        }
                        Text(
                            text = "AI ENHANCE",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isEnhance) Color.White else Color.White.copy(alpha = 0.85f),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Gallery button
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(enabled = !isAnalyzing) {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("gallery_picker_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = stringResource(R.string.action_pick_gallery),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "GALERI",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                }

                // Classic Mechanical Shutter Release with Signal Vermilion Center Dot
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .border(2.dp, Color.White.copy(alpha = if (isAnalyzing) 0.3f else 0.9f), CircleShape)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(if (isAnalyzing) MatteShutterSurface else Color.White)
                        .clickable(enabled = !isAnalyzing && hasCameraPermission && !cameraUnavailable) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            capturePhoto(
                                context = context,
                                imageCapture = imageCapture,
                                onCaptured = onCaptureBitmap,
                                onFailed = { Log.e(TAG, it) },
                            )
                        }
                        .testTag("shutter_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (isAnalyzing) SignalVermilion.copy(alpha = 0.4f) else SignalVermilion),
                    )
                }

                // Flash + Camera Flip cluster
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(enabled = !isAnalyzing && hasCameraPermission && !cameraUnavailable) {
                                flashEnabled = !flashEnabled
                            }
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                            .testTag("flash_toggle_button"),
                    ) {
                        Icon(
                            imageVector = if (flashEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = stringResource(R.string.action_toggle_flash),
                            tint = if (flashEnabled) SignalVermilion else Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (flashEnabled) "ON" else "FLASH",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (flashEnabled) SignalVermilion else Color.White.copy(alpha = 0.7f),
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(enabled = !isAnalyzing && hasCameraPermission && !cameraUnavailable) {
                                useFrontCamera = !useFrontCamera
                                flashEnabled = false
                            }
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                            .testTag("switch_camera_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cameraswitch,
                            contentDescription = stringResource(R.string.action_switch_camera),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "BALIK",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.7f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraPreviewView(
    useFrontCamera: Boolean,
    onCameraBound: (Camera, ImageCapture) -> Unit,
    onCameraError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(useFrontCamera, lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var provider: ProcessCameraProvider? = null

        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                provider = cameraProvider
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                val selector = if (useFrontCamera && cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    preview,
                    imageCapture,
                )
                onCameraBound(camera, imageCapture)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to bind CameraX preview", e)
                onCameraError()
            }
        }, executor)

        onDispose {
            runCatching { provider?.unbindAll() }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier,
    )
}

@Composable
private fun CameraFallbackPanel(
    cameraUnavailable: Boolean,
    onRequestPermission: () -> Unit,
    onOpenGallery: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteShutterBlack)
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .border(1.dp, MatteShutterHairline, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (cameraUnavailable) Icons.Default.PhotoLibrary else Icons.Default.PhotoCamera,
                    contentDescription = null,
                    tint = SignalVermilion,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = if (cameraUnavailable) "Kamera Tidak Tersedia" else stringResource(R.string.camera_permission_title),
                style = MaterialTheme.typography.headlineMedium,
                color = BonePaper,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (cameraUnavailable) {
                    stringResource(R.string.camera_unavailable_desc)
                } else {
                    stringResource(R.string.camera_permission_desc)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            if (!cameraUnavailable) {
                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("grant_camera_permission_button"),
                    shape = RoundedCornerShape(3.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SignalVermilion,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.camera_permission_grant).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            OutlinedButton(
                onClick = onOpenGallery,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("fallback_gallery_button"),
                shape = RoundedCornerShape(3.dp),
                border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                    brush = SolidColor(BonePaper.copy(alpha = 0.55f)),
                ),
            ) {
                Text(
                    text = stringResource(R.string.camera_permission_gallery).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = BonePaper,
                )
            }
        }
    }
}

private fun capturePhoto(
    context: Context,
    imageCapture: ImageCapture?,
    onCaptured: (android.graphics.Bitmap, Int) -> Unit,
    onFailed: (String) -> Unit,
) {
    val capture = imageCapture ?: run {
        onFailed("ImageCapture not ready")
        return
    }
    val executor = ContextCompat.getMainExecutor(context)
    capture.takePicture(
        executor,
        object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                try {
                    val rotation = image.imageInfo.rotationDegrees
                    val buffer = image.planes[0].buffer
                    val bytes = ByteArray(buffer.remaining())
                    buffer.get(bytes)
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (bitmap != null) {
                        onCaptured(bitmap, rotation)
                    } else {
                        onFailed("Decoded bitmap is null")
                    }
                } catch (e: Exception) {
                    onFailed("Error converting image proxy: ${e.message}")
                } finally {
                    image.close()
                }
            }

            override fun onError(exception: ImageCaptureException) {
                onFailed("CameraX capture failed: ${exception.message}")
            }
        },
    )
}
