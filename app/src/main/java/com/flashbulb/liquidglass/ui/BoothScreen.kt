package com.flashbulb.liquidglass.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.flashbulb.liquidglass.data.AspectPreset
import com.flashbulb.liquidglass.data.BoothMode
import com.flashbulb.liquidglass.data.BoothPhase
import com.flashbulb.liquidglass.data.FilterPresets
import com.flashbulb.liquidglass.data.FlashOption
import com.flashbulb.liquidglass.data.FrameStyle
import com.flashbulb.liquidglass.data.PrintItem
import com.flashbulb.liquidglass.data.PrintStore
import com.flashbulb.liquidglass.engine.ImageProcessor
import com.flashbulb.liquidglass.engine.SoundFeedback
import com.flashbulb.liquidglass.ui.components.FilterSwatchDot
import com.flashbulb.liquidglass.ui.components.GalleryDialog
import com.flashbulb.liquidglass.ui.components.GlassChip
import com.flashbulb.liquidglass.ui.components.GlassIconButton
import com.flashbulb.liquidglass.ui.components.GlassShutterButton
import com.flashbulb.liquidglass.ui.components.GlassSurface
import com.flashbulb.liquidglass.ui.components.PrintViewerDialog
import com.flashbulb.liquidglass.ui.components.rememberPrintThumbnail
import com.flashbulb.liquidglass.ui.theme.GlassPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.roundToInt

private val TIMER_OPTIONS = listOf(0, 3, 5, 10)

@Composable
fun BoothScreen(store: PrintStore) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val sound = remember { SoundFeedback() }

    DisposableEffect(Unit) {
        onDispose { sound.release() }
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    // Core camera & studio state
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_FRONT) }
    var mirrorFront by remember { mutableStateOf(true) }
    var flashOption by remember { mutableStateOf(FlashOption.SCREEN) }
    var showGrid by remember { mutableStateOf(true) }
    var soundEnabled by remember { mutableStateOf(true) }
    var selectedFilterId by remember { mutableStateOf(FilterPresets.ALL.first().id) }
    var filterIntensity by remember { mutableFloatStateOf(0.92f) }
    var selectedMode by remember { mutableStateOf(BoothMode.SINGLE) }
    var selectedFrame by remember { mutableStateOf(FrameStyle.GLASS) }
    var selectedAspect by remember { mutableStateOf(AspectPreset.PORTRAIT_3_4) }
    var timerSeconds by remember { mutableIntStateOf(3) }
    var dateStamp by remember { mutableStateOf(true) }
    var addGrain by remember { mutableStateOf(false) }
    var addVignette by remember { mutableStateOf(true) }
    var zoomRatio by remember { mutableFloatStateOf(1f) }

    // Panel / modal state
    var showStudioDrawer by remember { mutableStateOf(false) }
    var showGallery by remember { mutableStateOf(false) }
    var selectedPrint by remember { mutableStateOf<PrintItem?>(null) }
    var freshPrint by remember { mutableStateOf<PrintItem?>(null) }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    // Capture session state
    var phase by remember { mutableStateOf(BoothPhase.READY) }
    var countdownTick by remember { mutableIntStateOf(0) }
    var currentShotIndex by remember { mutableIntStateOf(0) }
    var totalShotsInSession by remember { mutableIntStateOf(1) }
    var captureJob by remember { mutableStateOf<Job?>(null) }
    var showFlashOverlay by remember { mutableStateOf(false) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }

    // Gallery prints
    var prints by remember { mutableStateOf<List<PrintItem>>(emptyList()) }

    // CameraX handles
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    val selectedFilter = remember(selectedFilterId) { FilterPresets.byId(selectedFilterId) }
    val flashAlpha by animateFloatAsState(
        targetValue = if (showFlashOverlay) 0.96f else 0f,
        animationSpec = tween(durationMillis = if (showFlashOverlay) 65 else 260),
        label = "flash_overlay"
    )

    // Initial load of saved prints
    LaunchedEffect(Unit) {
        prints = store.loadPrints()
    }

    // Auto-dismiss toast
    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2600)
            toastMessage = null
        }
    }

    // Auto-dismiss fresh print card
    LaunchedEffect(freshPrint?.id) {
        if (freshPrint != null) {
            delay(5000)
            freshPrint = null
        }
    }

    // Clear focus ring
    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            delay(900)
            focusPoint = null
        }
    }

    // Bind CameraX whenever permission, lens, or flash changes
    LaunchedEffect(hasCameraPermission, lensFacing, flashOption) {
        if (!hasCameraPermission) return@LaunchedEffect
        val provider = ProcessCameraProvider.getInstance(context).get()
        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }
        val captureModeFlash = when (flashOption) {
            FlashOption.ON -> ImageCapture.FLASH_MODE_ON
            FlashOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
            else -> ImageCapture.FLASH_MODE_OFF
        }
        val capture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setFlashMode(captureModeFlash)
            .build()

        val selector = CameraSelector.Builder()
            .requireLensFacing(lensFacing)
            .build()

        runCatching {
            provider.unbindAll()
            val bound = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
            camera = bound
            imageCapture = capture
            zoomRatio = 1f
            bound.cameraControl.setZoomRatio(1f)
        }.onFailure {
            toastMessage = "Could not start camera preview"
        }
    }

    fun startOrCancelCapture() {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
            return
        }
        if (phase == BoothPhase.COUNTDOWN) {
            captureJob?.cancel()
            captureJob = null
            phase = BoothPhase.READY
            countdownTick = 0
            showFlashOverlay = false
            return
        }
        if (phase != BoothPhase.READY) return

        val capture = imageCapture ?: run {
            toastMessage = "Camera is warming up..."
            return
        }

        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        totalShotsInSession = selectedMode.shotCount
        val capturedBitmaps = mutableListOf<Bitmap>()

        captureJob = scope.launch {
            try {
                for (shotIdx in 1..selectedMode.shotCount) {
                    currentShotIndex = shotIdx
                    val delaySec = if (shotIdx == 1) timerSeconds else maxOf(2, minOf(timerSeconds, 3))

                    if (delaySec > 0) {
                        phase = BoothPhase.COUNTDOWN
                        for (t in delaySec downTo 1) {
                            countdownTick = t
                            sound.playCountdownTick(soundEnabled)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            delay(950)
                        }
                    }

                    // Screen flash for front camera
                    val useScreenFlash = (flashOption == FlashOption.SCREEN) &&
                        (lensFacing == CameraSelector.LENS_FACING_FRONT)
                    phase = BoothPhase.FLASH
                    showFlashOverlay = true
                    sound.playShutter(soundEnabled)
                    if (useScreenFlash) {
                        delay(110)
                    }

                    val rawResult = captureRawBitmap(context, capture)
                    showFlashOverlay = false

                    if (rawResult == null) {
                        toastMessage = "Shot failed — try again"
                        break
                    }

                    val processed = withContext(Dispatchers.Default) {
                        ImageProcessor.processSingleShot(
                            source = rawResult.first,
                            rotationDegrees = rawResult.second,
                            mirror = mirrorFront && lensFacing == CameraSelector.LENS_FACING_FRONT,
                            aspect = selectedAspect,
                            filter = selectedFilter,
                            filterIntensity = filterIntensity,
                            addGrain = addGrain,
                            addVignette = addVignette
                        )
                    }
                    rawResult.first.recycle()
                    capturedBitmaps.add(processed)

                    if (shotIdx < selectedMode.shotCount) {
                        delay(260)
                    }
                }

                if (capturedBitmaps.isNotEmpty()) {
                    phase = BoothPhase.PROCESSING
                    val composed = withContext(Dispatchers.Default) {
                        ImageProcessor.composePrint(
                            shots = capturedBitmaps,
                            mode = selectedMode,
                            frame = selectedFrame,
                            filterName = selectedFilter.name,
                            dateStamp = dateStamp
                        )
                    }
                    capturedBitmaps.forEach { it.recycle() }

                    val saved = store.saveBitmap(
                        bitmap = composed,
                        filterId = selectedFilter.id,
                        mode = selectedMode,
                        frame = selectedFrame
                    )
                    composed.recycle()

                    prints = listOf(saved) + prints
                    freshPrint = saved
                    toastMessage = "${selectedMode.label} saved!"
                }
            } finally {
                showFlashOverlay = false
                phase = BoothPhase.READY
                countdownTick = 0
                currentShotIndex = 0
                captureJob = null
            }
        }
    }

    // Main Obsidian + Aurora Liquid Glass canvas
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GlassPalette.Obsidian)
    ) {
        // Ambient aurora refraction glow behind glass UI
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GlassPalette.AccentCyan.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.08f),
                    radius = size.width * 0.72f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GlassPalette.AccentViolet.copy(alpha = 0.20f), Color.Transparent),
                    center = Offset(size.width * 0.92f, size.height * 0.78f),
                    radius = size.width * 0.75f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GlassPalette.AccentGold.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.95f),
                    radius = size.width * 0.65f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Liquid Glass Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassSurface(
                    shape = CircleShape,
                    tintTop = Color(0x30FFFFFF),
                    tintBottom = Color(0x14FFFFFF)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (hasCameraPermission) GlassPalette.AccentMint else GlassPalette.AccentGold)
                        )
                        Text(
                            text = "Flashbulb",
                            color = GlassPalette.TextPrimary,
                            fontSize = 18.sp,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassIconButton(
                        icon = when (flashOption) {
                            FlashOption.OFF -> Icons.Rounded.FlashOff
                            FlashOption.AUTO -> Icons.Rounded.FlashAuto
                            else -> Icons.Rounded.FlashOn
                        },
                        contentDescription = "Flash mode: ${flashOption.label}",
                        active = flashOption != FlashOption.OFF,
                        onClick = {
                            val values = FlashOption.values()
                            flashOption = values[(flashOption.ordinal + 1) % values.size]
                            toastMessage = "Flash: ${flashOption.label}"
                        }
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.GridOn,
                        contentDescription = "Toggle grid",
                        active = showGrid,
                        onClick = { showGrid = !showGrid }
                    )
                    GlassIconButton(
                        icon = if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        contentDescription = "Toggle sound",
                        active = soundEnabled,
                        onClick = { soundEnabled = !soundEnabled }
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Tune,
                        contentDescription = "Studio controls",
                        active = showStudioDrawer,
                        onClick = { showStudioDrawer = !showStudioDrawer }
                    )
                }
            }

            // Live Liquid Glass Viewfinder
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color(0xFF0A0D16))
                    .border(
                        width = 1.2.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color(0x88FFFFFF), Color(0x1EFFFFFF))
                        ),
                        shape = RoundedCornerShape(30.dp)
                    )
            ) {
                if (hasCameraPermission) {
                    AndroidView(
                        factory = { previewView },
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    focusPoint = offset
                                    val factory = previewView.meteringPointFactory
                                    val point = factory.createPoint(offset.x, offset.y)
                                    val action = FocusMeteringAction.Builder(point)
                                        .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                        .build()
                                    camera?.cameraControl?.startFocusAndMetering(action)
                                }
                            }
                            .pointerInput(Unit) {
                                detectTransformGestures { _, _, zoom, _ ->
                                    val cam = camera ?: return@detectTransformGestures
                                    val maxZ = cam.cameraInfo.zoomState.value?.maxZoomRatio ?: 4f
                                    val next = (zoomRatio * zoom).coerceIn(1f, minOf(maxZ, 5f))
                                    zoomRatio = next
                                    cam.cameraControl.setZoomRatio(next)
                                }
                            }
                    )

                    // Live translucent color look preview tint
                    if (selectedFilter.previewTint != Color.Transparent) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    selectedFilter.previewTint.copy(
                                        alpha = selectedFilter.previewTint.alpha * filterIntensity
                                    )
                                )
                        )
                    }

                    // Vignette preview overlay
                    if (addVignette) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color.Transparent, Color.Transparent, Color(0x66050710)),
                                    radius = size.maxDimension * 0.72f
                                )
                            )
                        }
                    }

                    // Rule-of-thirds glass grid
                    if (showGrid) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val lineColor = Color(0x36FFFFFF)
                            drawLine(lineColor, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 1f)
                            drawLine(lineColor, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), 1f)
                            drawLine(lineColor, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 1f)
                            drawLine(lineColor, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), 1f)
                        }
                    }

                    // Tap-to-focus ring
                    focusPoint?.let { pt ->
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = GlassPalette.AccentGold,
                                radius = 34.dp.toPx(),
                                center = pt,
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                    }

                    // Top status pill inside viewfinder
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                            .align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassSurface(
                            shape = CircleShape,
                            tintTop = Color(0x700B0F1B),
                            tintBottom = Color(0x4A0B0F1B),
                            borderTop = Color(0x55FFFFFF)
                        ) {
                            Text(
                                text = "${selectedMode.label}  ·  ${selectedAspect.label}  ·  ${selectedFilter.name}",
                                color = GlassPalette.TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }

                        if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                            GlassIconButton(
                                icon = Icons.Rounded.Flip,
                                contentDescription = "Toggle mirror",
                                active = mirrorFront,
                                size = 38.dp,
                                onClick = {
                                    mirrorFront = !mirrorFront
                                    toastMessage = if (mirrorFront) "Mirror on" else "Mirror off"
                                }
                            )
                        }
                    }

                    // Quick zoom badge
                    GlassSurface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                            .clickable {
                                val next = if (zoomRatio < 1.5f) 2f else 1f
                                zoomRatio = next
                                camera?.cameraControl?.setZoomRatio(next)
                            },
                        shape = CircleShape,
                        tintTop = Color(0x700B0F1B),
                        tintBottom = Color(0x4A0B0F1B)
                    ) {
                        Text(
                            text = String.format("%.1f×", zoomRatio),
                            color = GlassPalette.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    // Fresh captured print floating polaroid preview
                    androidx.compose.animation.AnimatedVisibility(
                        visible = freshPrint != null && phase == BoothPhase.READY,
                        enter = fadeIn() + slideInVertically { it / 2 },
                        exit = fadeOut() + slideOutVertically { it / 2 },
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp)
                    ) {
                        freshPrint?.let { fp ->
                            val fpThumb = rememberPrintThumbnail(fp.filePath, reqSize = 260)
                            GlassSurface(
                                modifier = Modifier
                                    .width(88.dp)
                                    .clickable { selectedPrint = fp },
                                shape = RoundedCornerShape(14.dp),
                                tintTop = Color(0xE8F4EADC),
                                tintBottom = Color(0xD8EFE2CF),
                                borderTop = Color.White
                            ) {
                                Column(modifier = Modifier.padding(5.dp)) {
                                    if (fpThumb != null) {
                                        Image(
                                            bitmap = fpThumb,
                                            contentDescription = "Latest print",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(0.8f)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Saved ✓",
                                        color = GlassPalette.Obsidian,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.align(Alignment.CenterHorizontally)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Camera Permission Liquid Glass Gate
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        GlassSurface(
                            modifier = Modifier.size(68.dp),
                            shape = CircleShape,
                            tintTop = GlassPalette.AccentGold.copy(alpha = 0.25f),
                            tintBottom = GlassPalette.AccentCyan.copy(alpha = 0.12f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = "Camera",
                                tint = GlassPalette.AccentGold,
                                modifier = Modifier
                                    .size(32.dp)
                                    .align(Alignment.Center)
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = "Step into the glass frame",
                            color = GlassPalette.TextPrimary,
                            fontSize = 26.sp,
                            fontFamily = FontFamily.Serif,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Allow camera access for live optical looks, multi-shot booth strips, and local prints.",
                            color = GlassPalette.TextSecondary,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(22.dp))
                        GlassChip(
                            label = "Enable Camera",
                            selected = true,
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                        )
                    }
                }

                // Countdown overlay
                if (phase == BoothPhase.COUNTDOWN && countdownTick > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x5506080F)),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassSurface(
                            modifier = Modifier.size(136.dp),
                            shape = CircleShape,
                            tintTop = Color(0x45FFFFFF),
                            tintBottom = Color(0x18FFFFFF),
                            borderTop = Color(0xCCFFFFFF)
                        ) {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "$countdownTick",
                                    color = Color.White,
                                    fontSize = 62.sp,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold
                                )
                                if (totalShotsInSession > 1) {
                                    Text(
                                        text = "Shot $currentShotIndex/$totalShotsInSession",
                                        color = GlassPalette.AccentGold,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Processing indicator
                if (phase == BoothPhase.PROCESSING) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x8806080F)),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassSurface(shape = RoundedCornerShape(22.dp)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = GlassPalette.AccentGold,
                                    strokeWidth = 2.5.dp
                                )
                                Text(
                                    text = "Developing print…",
                                    color = GlassPalette.TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Expandable Studio Drawer (Mode, Frame, Aspect, Grain, Vignette, Date Stamp, Intensity)
            AnimatedVisibility(visible = showStudioDrawer) {
                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    tintTop = Color(0xD9121728),
                    tintBottom = Color(0xD90B0E1A)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = GlassPalette.AccentGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Booth Studio",
                                    color = GlassPalette.TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close studio",
                                tint = GlassPalette.TextSecondary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { showStudioDrawer = false }
                            )
                        }

                        // Modes
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BoothMode.values().forEach { mode ->
                                GlassChip(
                                    label = mode.label,
                                    selected = selectedMode == mode,
                                    enabled = phase == BoothPhase.READY,
                                    onClick = { selectedMode = mode }
                                )
                            }
                        }

                        // Frames
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FrameStyle.values().forEach { frame ->
                                GlassChip(
                                    label = frame.label,
                                    selected = selectedFrame == frame,
                                    enabled = phase == BoothPhase.READY,
                                    onClick = { selectedFrame = frame }
                                )
                            }
                        }

                        // Aspect + toggles
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AspectPreset.values().forEach { aspect ->
                                GlassChip(
                                    label = aspect.label,
                                    selected = selectedAspect == aspect,
                                    enabled = phase == BoothPhase.READY,
                                    onClick = { selectedAspect = aspect }
                                )
                            }
                            GlassChip(
                                label = "Grain",
                                selected = addGrain,
                                onClick = { addGrain = !addGrain }
                            )
                            GlassChip(
                                label = "Vignette",
                                selected = addVignette,
                                onClick = { addVignette = !addVignette }
                            )
                            GlassChip(
                                label = "Date",
                                selected = dateStamp,
                                onClick = { dateStamp = !dateStamp }
                            )
                        }

                        // Look intensity slider
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Look ${(filterIntensity * 100).roundToInt()}%",
                                color = GlassPalette.TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.width(68.dp)
                            )
                            Slider(
                                value = filterIntensity,
                                onValueChange = { filterIntensity = it },
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = GlassPalette.AccentGold,
                                    activeTrackColor = GlassPalette.AccentGold,
                                    inactiveTrackColor = Color(0x33FFFFFF)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Bottom Liquid Glass Control Dock (Looks + Timer + Shutter Row)
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                tintTop = Color(0x2EFFFFFF),
                tintBottom = Color(0x14FFFFFF)
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Horizontal filter swatches
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterPresets.ALL.forEach { preset ->
                            GlassChip(
                                label = preset.name,
                                selected = preset.id == selectedFilterId,
                                enabled = phase == BoothPhase.READY,
                                leading = { FilterSwatchDot(preset) },
                                onClick = { selectedFilterId = preset.id }
                            )
                        }
                    }

                    // Timer pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TIMER_OPTIONS.forEach { sec ->
                                GlassChip(
                                    label = if (sec == 0) "Off" else "${sec}s",
                                    selected = timerSeconds == sec,
                                    enabled = phase == BoothPhase.READY,
                                    onClick = { timerSeconds = sec }
                                )
                            }
                        }

                        Text(
                            text = selectedFrame.label,
                            color = GlassPalette.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showStudioDrawer = !showStudioDrawer }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    // Shutter row: Gallery Thumbnail | Glass Shutter | Lens Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Latest print thumbnail opens gallery
                        val latestThumb = prints.firstOrNull()?.let {
                            rememberPrintThumbnail(it.filePath, reqSize = 200)
                        }
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0x28FFFFFF))
                                .border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(16.dp))
                                .clickable { showGallery = true },
                            contentAlignment = Alignment.Center
                        ) {
                            if (latestThumb != null) {
                                Image(
                                    bitmap = latestThumb,
                                    contentDescription = "Open strip gallery",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = "0",
                                    color = GlassPalette.TextSecondary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        GlassShutterButton(
                            isCancelling = phase == BoothPhase.COUNTDOWN,
                            enabled = phase != BoothPhase.FLASH && phase != BoothPhase.PROCESSING,
                            onClick = { startOrCancelCapture() }
                        )

                        GlassIconButton(
                            icon = Icons.Rounded.Cameraswitch,
                            contentDescription = "Switch camera",
                            enabled = hasCameraPermission && phase == BoothPhase.READY,
                            size = 54.dp,
                            onClick = {
                                lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                                    CameraSelector.LENS_FACING_BACK
                                } else {
                                    CameraSelector.LENS_FACING_FRONT
                                }
                            }
                        )
                    }
                }
            }
        }

        // Floating toast feedback pill
        AnimatedVisibility(
            visible = toastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 66.dp)
        ) {
            GlassSurface(
                shape = CircleShape,
                tintTop = Color(0xE6151B2E),
                tintBottom = Color(0xE60C101E),
                borderTop = GlassPalette.AccentGold.copy(alpha = 0.7f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = GlassPalette.AccentGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = toastMessage.orEmpty(),
                        color = GlassPalette.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Full-screen warm white flash burst
        if (flashAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(flashAlpha)
                    .background(Color(0xFFFFF8EB))
            )
        }
    }

    if (showGallery) {
        GalleryDialog(
            prints = prints,
            onDismiss = { showGallery = false },
            onSelectPrint = { item ->
                selectedPrint = item
            },
            onClearAll = {
                scope.launch {
                    store.clearAll()
                    prints = emptyList()
                    toastMessage = "Strip cleared"
                }
            }
        )
    }

    selectedPrint?.let { current ->
        PrintViewerDialog(
            print = current,
            onDismiss = { selectedPrint = null },
            onToggleFavorite = {
                scope.launch {
                    val updated = store.toggleFavorite(current.id)
                    prints = updated
                    selectedPrint = updated.firstOrNull { it.id == current.id }
                }
            },
            onSaveToGallery = {
                scope.launch {
                    val ok = store.exportToGallery(current)
                    toastMessage = if (ok) "Saved to Pictures/Flashbulb" else "Could not export print"
                }
            },
            onShare = {
                store.sharePrint(current)
            },
            onDelete = {
                scope.launch {
                    val remaining = store.deletePrint(current.id)
                    prints = remaining
                    selectedPrint = null
                    toastMessage = "Print deleted"
                }
            }
        )
    }
}

private suspend fun captureRawBitmap(
    context: android.content.Context,
    imageCapture: ImageCapture
): Pair<Bitmap, Int>? = suspendCancellableCoroutine { cont ->
    val executor = ContextCompat.getMainExecutor(context)
    imageCapture.takePicture(
        executor,
        object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val rotation = image.imageInfo.rotationDegrees
                val bmp = imageProxyToBitmap(image)
                image.close()
                if (cont.isActive) {
                    cont.resume(if (bmp != null) bmp to rotation else null)
                }
            }

            override fun onError(exception: ImageCaptureException) {
                if (cont.isActive) {
                    cont.resume(null)
                }
            }
        }
    )
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
    val buffer: ByteBuffer = image.planes.firstOrNull()?.buffer ?: return null
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
}
