package com.example.ui.camera

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.EditRecipe
import com.example.data.FilmLook
import com.example.data.FlashModeOption
import com.example.data.GridMode
import com.example.data.PhotoRecord
import com.example.processing.ImageProcessor
import com.example.ui.components.AnalogFxOverlay
import com.example.ui.components.CompositionGridOverlay
import com.example.ui.components.PoseGuideCanvas
import com.example.ui.components.PosePickerSheet
import com.example.ui.components.TargetFrameOverlay
import com.example.ui.theme.AlignedGreen
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberGold
import com.example.ui.theme.Charcoal
import com.example.ui.theme.Graphite
import com.example.ui.theme.Hairline
import com.example.ui.theme.HalationRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.Obsidian
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.SilverMist
import com.example.ui.theme.WarmIvory
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale
import kotlin.math.abs

@Composable
fun CameraScreen(
    viewModel: CameraViewModel,
    onOpenLibrary: () -> Unit,
    onOpenPhoto: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val latestPhoto by viewModel.latestPhoto.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraAvailable by remember { mutableStateOf(true) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    var flashOverlayAlpha by remember { mutableFloatStateOf(0f) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    DisposableEffect(Unit) {
        viewModel.startSensors()
        onDispose { viewModel.stopSensors() }
    }

    LaunchedEffect(state.captureFlashTick) {
        if (state.captureFlashTick > 0) {
            flashOverlayAlpha = 0.85f
            delay(110)
            flashOverlayAlpha = 0f
        }
    }

    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner != null) {
            delay(2600)
            viewModel.clearStatusBanner()
        }
    }

    // Apply zoom / flash / EV to live CameraX instance
    LaunchedEffect(state.settings.zoomRatio, boundCamera) {
        boundCamera?.cameraControl?.setZoomRatio(state.settings.zoomRatio)
    }
    LaunchedEffect(state.settings.evCompensation, boundCamera) {
        val cam = boundCamera ?: return@LaunchedEffect
        val exposureState = cam.cameraInfo.exposureState
        if (exposureState.isExposureCompensationSupported) {
            val step = exposureState.exposureCompensationStep.toFloat()
            if (step > 0f) {
                val index = (state.settings.evCompensation / step).toInt()
                    .coerceIn(
                        exposureState.exposureCompensationRange.lower,
                        exposureState.exposureCompensationRange.upper
                    )
                cam.cameraControl.setExposureCompensationIndex(index)
            }
        }
    }
    LaunchedEffect(state.settings.flashMode) {
        imageCapture.flashMode = when (state.settings.flashMode) {
            FlashModeOption.OFF -> ImageCapture.FLASH_MODE_OFF
            FlashModeOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
            FlashModeOption.ON -> ImageCapture.FLASH_MODE_ON
        }
    }

    // Bind CameraX whenever lens changes and permission is granted
    LaunchedEffect(hasCameraPermission, state.settings.isFrontCamera, previewViewRef) {
        val pv = previewViewRef ?: return@LaunchedEffect
        if (!hasCameraPermission) return@LaunchedEffect
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            runCatching {
                val provider = providerFuture.get()
                val selector = if (state.settings.isFrontCamera &&
                    provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
                ) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else if (provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                    CameraSelector.DEFAULT_BACK_CAMERA
                } else {
                    cameraAvailable = false
                    return@addListener
                }
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = pv.surfaceProvider
                }
                provider.unbindAll()
                boundCamera = provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                cameraAvailable = true
            }.onFailure {
                cameraAvailable = false
            }
        }, ContextCompat.getMainExecutor(context))
    }

    val liveFilmRecipe = remember(state.settings.filmLook) {
        EditRecipe(filmLook = state.settings.filmLook)
    }
    val liveMatrix = remember(liveFilmRecipe) {
        ColorMatrix(ImageProcessor.buildComposeColorMatrixValues(liveFilmRecipe))
    }

    val performCapture: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (hasCameraPermission && cameraAvailable && boundCamera != null) {
            imageCapture.takePicture(
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        val bmp = imageProxyToBitmap(image, state.settings.isFrontCamera)
                        image.close()
                        if (bmp != null) {
                            viewModel.saveCapturedBitmap(bmp, "Frame Capture")
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        viewModel.captureStudioScene()
                    }
                }
            )
        } else {
            viewModel.captureStudioScene()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Obsidian)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ── TOP MINIMAL TELEMETRY BAR ──────────────────────────────
            TopTelemetryBar(
                state = state,
                onCycleAspect = viewModel::cycleAspectRatio,
                onCycleFlash = viewModel::cycleFlashMode,
                onCycleGrid = viewModel::cycleGridMode,
                onToggleRaw = viewModel::toggleRaw,
                onFlipCamera = viewModel::toggleFrontCamera
            )

            // ── MAIN VIEWFINDER STAGE ──────────────────────────────────
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(state.settings.aspectRatio.ratio)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Charcoal)
                        .border(1.dp, Hairline.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                ) {
                    if (hasCameraPermission && cameraAvailable) {
                        AndroidView(
                            factory = { ctx ->
                                PreviewView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    scaleType = PreviewView.ScaleType.FILL_CENTER
                                    previewViewRef = this
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        // Subtle live analog mood tint overlay on top of CameraX preview
                        if (state.settings.filmLook != FilmLook.ORIGINAL) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Color(state.settings.filmLook.accentHex).copy(alpha = 0.08f)
                                    )
                            )
                        }
                    } else {
                        // Graceful Studio Preview Mode when permission denied or emulator has no camera
                        val previewPainter = if (LocalInspectionMode.current) {
                            painterResource(state.studioScene.resId)
                        } else null
                        AsyncImage(
                            model = state.studioScene.resId,
                            contentDescription = "Studio viewfinder preview",
                            placeholder = previewPainter,
                            error = previewPainter,
                            colorFilter = ColorFilter.colorMatrix(liveMatrix),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .scale(state.settings.zoomRatio.coerceIn(1.0f, 2.2f))
                        )
                    }

                    // Analog FX preview layer (grain/halation/vignette)
                    AnalogFxOverlay(
                        recipe = liveFilmRecipe,
                        seed = 99L,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Composition grid + Real Accelerometer Horizon Level
                    CompositionGridOverlay(
                        gridMode = state.settings.gridMode,
                        horizonRollDegrees = state.horizonRollDegrees,
                        showHorizonLevel = state.settings.showHorizonLevel
                    )

                    // Pose Guide Vector Silhouette Overlay
                    state.activePose?.let { pose ->
                        PoseGuideCanvas(
                            poseId = pose.id,
                            color = WarmIvory,
                            opacity = state.poseOpacity,
                            mirrored = state.poseMirrored,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp)
                        )
                    }

                    // Custom Frame Draw / AI Auto Frame Corner Brackets
                    TargetFrameOverlay(
                        targetFrame = state.targetFrame,
                        alignmentScore = state.alignmentScore,
                        isDrawMode = state.isDrawFrameMode,
                        onFrameDrawn = viewModel::setCustomFrame
                    )

                    // AI Scanning Shimmer Overlay
                    if (state.autoFrameState is AutoFrameUiState.Scanning) {
                        AutoFrameScanningOverlay(modifier = Modifier.fillMaxSize())
                    }

                    // Top floating badge row inside viewfinder
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!hasCameraPermission || !cameraAvailable) {
                            Surface(
                                onClick = {
                                    if (!hasCameraPermission) {
                                        permissionLauncher.launch(Manifest.permission.CAMERA)
                                    } else {
                                        viewModel.cycleStudioScene()
                                    }
                                },
                                color = Obsidian.copy(alpha = 0.68f),
                                shape = CircleShape,
                                modifier = Modifier
                                    .border(1.dp, Hairline, CircleShape)
                                    .testTag("studio_preview_chip")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(AmberGold)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (!hasCameraPermission) {
                                            "TAP FOR CAMERA"
                                        } else {
                                            "STUDIO · ${state.studioScene.label.uppercase(Locale.US)}"
                                        },
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 9.5.sp,
                                        letterSpacing = 0.8.sp,
                                        color = WarmIvory
                                    )
                                }
                            }
                        } else {
                            Surface(
                                color = Obsidian.copy(alpha = 0.52f),
                                shape = CircleShape
                            ) {
                                Text(
                                    text = "${state.settings.filmLook.stockCode}  ·  ${String.format(Locale.US, "%.1f×", state.settings.zoomRatio)}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = AmberGold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        if (state.targetFrame != null || state.isDrawFrameMode) {
                            Surface(
                                onClick = viewModel::clearTargetFrame,
                                color = Obsidian.copy(alpha = 0.72f),
                                shape = CircleShape,
                                modifier = Modifier.testTag("clear_frame_chip")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Clear frame",
                                        tint = WarmIvory,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (state.isDrawFrameMode) "Drawing" else "${(state.alignmentScore * 100).toInt()}%",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        color = if (state.isShutterAligned) AlignedGreen else AmberGold
                                    )
                                }
                            }
                        }
                    }

                    // Bottom floating guidance card (Auto Frame result / Error / Status / Level readout)
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when (val af = state.autoFrameState) {
                            is AutoFrameUiState.Ready -> {
                                AutoFrameResultCard(
                                    result = af.result,
                                    isAligned = state.isShutterAligned,
                                    onApply = viewModel::applyAutoFrameRecommendations,
                                    onDismiss = viewModel::dismissAutoFrame
                                )
                            }
                            is AutoFrameUiState.Error -> {
                                Surface(
                                    color = Charcoal.copy(alpha = 0.94f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, HalationRed.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = af.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = WarmIvory,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        IconButton(onClick = viewModel::dismissAutoFrame) {
                                            Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = SilverMist)
                                        }
                                    }
                                }
                            }
                            else -> {
                                if (state.statusBanner != null) {
                                    Surface(
                                        color = Obsidian.copy(alpha = 0.80f),
                                        shape = CircleShape,
                                        modifier = Modifier.border(1.dp, AmberGold.copy(alpha = 0.5f), CircleShape)
                                    ) {
                                        Text(
                                            text = state.statusBanner!!,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = AmberGold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }
                                } else if (state.activePose != null) {
                                    Surface(
                                        color = Obsidian.copy(alpha = 0.72f),
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = "${state.activePose!!.name} · ${state.activePose!!.tip}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarmIvory,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Compact zoom pills
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Obsidian.copy(alpha = 0.58f))
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            listOf(1.0f to "1×", 1.4f to "35mm", 2.0f to "2×").forEach { (z, label) ->
                                val selected = abs(state.settings.zoomRatio - z) < 0.18f
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp, 32.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) AmberGold else Color.Transparent)
                                        .clickable { viewModel.setZoom(z) }
                                ) {
                                    Text(
                                        text = label,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) Obsidian else WarmIvory
                                    )
                                }
                            }
                        }
                    }

                    // Shutter capture flash animation
                    if (flashOverlayAlpha > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(WarmIvory.copy(alpha = flashOverlayAlpha))
                        )
                    }
                }
            }

            // ── COLLAPSIBLE QUICK TRAYS (LOOKS / PRO CONTROLS) ─────────
            AnimatedVisibility(
                visible = state.showLooksTray,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                QuickLooksTray(
                    selectedLook = state.settings.filmLook,
                    onSelectLook = viewModel::setFilmLook
                )
            }

            AnimatedVisibility(
                visible = state.showProTray,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                ProManualControlsTray(
                    state = state,
                    onEvChange = viewModel::setEv,
                    onIsoChange = viewModel::setIso,
                    onShutterChange = viewModel::setShutter,
                    onWbChange = viewModel::setWhiteBalance,
                    onCycleDateStamp = viewModel::cycleDateStamp
                )
            }

            // ── SECONDARY FRAMING STRIP ────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickToolPill(
                    icon = Icons.Filled.AutoAwesome,
                    label = stringResource(R.string.label_auto_frame),
                    active = state.autoFrameState is AutoFrameUiState.Ready || state.autoFrameState is AutoFrameUiState.Scanning,
                    testTag = "auto_frame_button",
                    onClick = {
                        val snap = previewViewRef?.bitmap
                        viewModel.runAutoFrameScan(snap)
                    }
                )
                QuickToolPill(
                    icon = Icons.Filled.CropFree,
                    label = stringResource(R.string.label_draw_frame),
                    active = state.isDrawFrameMode || (state.targetFrame?.isAiGenerated == false),
                    testTag = "draw_frame_button",
                    onClick = viewModel::toggleDrawFrameMode
                )
                QuickToolPill(
                    icon = Icons.Filled.PersonOutline,
                    label = stringResource(R.string.label_poses),
                    active = state.activePose != null || state.showPoseSheet,
                    testTag = "poses_button",
                    onClick = { viewModel.setShowPoseSheet(true) }
                )
                QuickToolPill(
                    icon = Icons.Filled.FilterVintage,
                    label = state.settings.filmLook.stockCode,
                    active = state.showLooksTray,
                    testTag = "looks_button",
                    onClick = viewModel::toggleLooksTray
                )
            }

            // ── PRIMARY SHUTTER DECK ───────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Library thumbnail button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Graphite)
                        .border(1.dp, Hairline, RoundedCornerShape(14.dp))
                        .clickable { onOpenLibrary() }
                        .testTag("open_library_button")
                ) {
                    if (latestPhoto != null) {
                        val thumbModel: Any? = latestPhoto!!.filePath?.let { File(it) } ?: latestPhoto!!.sampleResId
                        AsyncImage(
                            model = thumbModel,
                            contentDescription = stringResource(R.string.cd_open_library),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = stringResource(R.string.cd_open_library),
                            tint = WarmIvory,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Signature Framed Shutter Button (illuminates Amber Gold when aligned!)
                FramedShutterButton(
                    isAligned = state.isShutterAligned,
                    alignmentProgress = state.alignmentScore,
                    hasTargetFrame = state.targetFrame != null,
                    onClick = performCapture
                )

                // Pro Manual Controls toggle
                Surface(
                    onClick = viewModel::toggleProTray,
                    shape = CircleShape,
                    color = if (state.showProTray) AmberGold else Graphite,
                    modifier = Modifier
                        .size(54.dp)
                        .border(1.dp, if (state.showProTray) AmberGold else Hairline, CircleShape)
                        .testTag("pro_controls_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = stringResource(R.string.cd_pro_controls),
                            tint = if (state.showProTray) Obsidian else WarmIvory,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // ── POSE GUIDES BOTTOM SHEET OVERLAY ───────────────────────────
        AnimatedVisibility(
            visible = state.showPoseSheet,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        ) {
            PosePickerSheet(
                selectedPose = state.activePose,
                opacity = state.poseOpacity,
                mirrored = state.poseMirrored,
                onSelectPose = viewModel::selectPose,
                onOpacityChange = viewModel::setPoseOpacity,
                onToggleMirror = viewModel::togglePoseMirror,
                onDismiss = { viewModel.setShowPoseSheet(false) }
            )
        }
    }
}

@Composable
private fun TopTelemetryBar(
    state: CameraUiState,
    onCycleAspect: () -> Unit,
    onCycleFlash: () -> Unit,
    onCycleGrid: () -> Unit,
    onToggleRaw: () -> Unit,
    onFlipCamera: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Framed",
                fontFamily = PlayfairDisplayFontFamily,
                fontSize = 22.sp,
                color = WarmIvory,
                modifier = Modifier.padding(start = 6.dp, end = 10.dp)
            )
            Surface(
                onClick = onToggleRaw,
                shape = RoundedCornerShape(6.dp),
                color = if (state.settings.rawEnabled) HalationRed else Graphite,
                modifier = Modifier.testTag("raw_toggle_button")
            ) {
                Text(
                    text = if (state.settings.rawEnabled) "RAW" else "JPG",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmIvory,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                onClick = onCycleAspect,
                shape = CircleShape,
                color = Graphite,
                modifier = Modifier.testTag("aspect_ratio_button")
            ) {
                Text(
                    text = state.settings.aspectRatio.label,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = AmberGold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                )
            }
            IconButton(
                onClick = onCycleFlash,
                modifier = Modifier.testTag("flash_toggle_button")
            ) {
                Icon(
                    imageVector = when (state.settings.flashMode) {
                        FlashModeOption.OFF -> Icons.Filled.FlashOff
                        FlashModeOption.AUTO -> Icons.Filled.FlashAuto
                        FlashModeOption.ON -> Icons.Filled.FlashOn
                    },
                    contentDescription = stringResource(R.string.cd_flash_toggle),
                    tint = if (state.settings.flashMode == FlashModeOption.ON) AmberGold else WarmIvory,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onCycleGrid,
                modifier = Modifier.testTag("grid_toggle_button")
            ) {
                Icon(
                    imageVector = if (state.settings.gridMode == GridMode.OFF) Icons.Filled.GridOff else Icons.Filled.GridOn,
                    contentDescription = stringResource(R.string.cd_grid_toggle),
                    tint = if (state.settings.gridMode != GridMode.OFF) AmberGold else SilverMist,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onFlipCamera,
                modifier = Modifier.testTag("flip_camera_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Cameraswitch,
                    contentDescription = stringResource(R.string.cd_flip_camera),
                    tint = WarmIvory,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun FramedShutterButton(
    isAligned: Boolean,
    alignmentProgress: Float,
    hasTargetFrame: Boolean,
    onClick: () -> Unit
) {
    val ringColor by animateColorAsState(
        targetValue = if (isAligned) AmberGold else WarmIvory,
        label = "shutter_ring_color"
    )
    val coreScale by animateFloatAsState(
        targetValue = if (isAligned) 0.94f else 0.88f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 400f),
        label = "shutter_core_scale"
    )

    val shutterDesc = stringResource(R.string.cd_shutter_button)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(80.dp)
            .clip(CircleShape)
            .semantics { contentDescription = shutterDesc }
            .clickable(onClick = onClick)
            .testTag("shutter_button")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = ringColor.copy(alpha = if (isAligned) 1f else 0.85f),
                style = Stroke(width = 3.5.dp.toPx())
            )
            if (hasTargetFrame) {
                drawArc(
                    color = if (isAligned) AlignedGreen else AmberGold,
                    startAngle = -90f,
                    sweepAngle = 360f * alignmentProgress,
                    useCenter = false,
                    style = Stroke(width = 4.dp.toPx())
                )
            }
        }
        Box(
            modifier = Modifier
                .size(64.dp)
                .scale(coreScale)
                .clip(CircleShape)
                .background(if (isAligned) AmberGold else WarmIvory)
        )
    }
}

@Composable
private fun QuickToolPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) AmberGold.copy(alpha = 0.16f) else Color.Transparent,
        modifier = Modifier
            .border(
                width = 1.dp,
                color = if (active) AmberGold else Hairline.copy(alpha = 0.6f),
                shape = CircleShape
            )
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) AmberGold else SilverMist,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) AmberGold else WarmIvory,
                fontSize = 11.5.sp
            )
        }
    }
}

@Composable
private fun AutoFrameScanningOverlay(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "scan")
    val progress by transition.animateFloat(
        initialValue = 0.1f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_line"
    )
    Box(
        modifier = modifier.background(Obsidian.copy(alpha = 0.36f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val y = size.height * progress
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, AmberGold, Color.Transparent)
                ),
                start = androidx.compose.ui.geometry.Offset(0f, y),
                end = androidx.compose.ui.geometry.Offset(size.width, y),
                strokeWidth = 2.5.dp.toPx()
            )
        }
        Surface(
            color = Obsidian.copy(alpha = 0.85f),
            shape = CircleShape,
            modifier = Modifier.border(1.dp, AmberGold.copy(alpha = 0.65f), CircleShape)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                CircularProgressIndicator(
                    color = AmberGold,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Scanning light & subject…",
                    style = MaterialTheme.typography.labelLarge,
                    color = WarmIvory
                )
            }
        }
    }
}

@Composable
private fun AutoFrameResultCard(
    result: com.example.data.AutoFrameResult,
    isAligned: Boolean,
    onApply: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        color = Charcoal.copy(alpha = 0.94f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (isAligned) AlignedGreen else AmberGold.copy(alpha = 0.7f),
                shape = RoundedCornerShape(18.dp)
            )
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = if (isAligned) AlignedGreen else AmberGold,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = result.headline,
                        style = MaterialTheme.typography.titleSmall,
                        color = WarmIvory
                    )
                }
                Text(
                    text = "${result.confidenceScore}%",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = if (isAligned) AlignedGreen else AmberGold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${result.directionTip} · ${result.lightingNote}",
                style = MaterialTheme.typography.bodyMedium,
                color = SilverMist,
                maxLines = 2
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${result.recommendedAspect.label} · ${String.format(Locale.US, "%.1f×", result.recommendedZoom)} · ${String.format(Locale.US, "%+.1f EV", result.recommendedEv)} · ${result.recommendedLook.stockCode}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.5.sp,
                    color = AmberGlow
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = onDismiss,
                        color = Graphite,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "Hide",
                            style = MaterialTheme.typography.labelSmall,
                            color = SilverMist,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                    Surface(
                        onClick = onApply,
                        color = AmberGold,
                        shape = CircleShape,
                        modifier = Modifier.testTag("apply_auto_frame_button")
                    ) {
                        Text(
                            text = "Apply",
                            style = MaterialTheme.typography.labelLarge,
                            color = Obsidian,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickLooksTray(
    selectedLook: FilmLook,
    onSelectLook: (FilmLook) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilmLook.entries.forEach { look ->
            val selected = look == selectedLook
            Surface(
                onClick = { onSelectLook(look) },
                color = if (selected) AmberGold.copy(alpha = 0.2f) else Charcoal,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) AmberGold else Hairline,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .testTag("camera_look_${look.name.lowercase()}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(look.accentHex))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = look.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 12.sp,
                        color = if (selected) AmberGold else WarmIvory
                    )
                }
            }
        }
    }
}

@Composable
private fun ProManualControlsTray(
    state: CameraUiState,
    onEvChange: (Float) -> Unit,
    onIsoChange: (Int) -> Unit,
    onShutterChange: (String) -> Unit,
    onWbChange: (Int) -> Unit,
    onCycleDateStamp: () -> Unit
) {
    Surface(
        color = Charcoal,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .border(1.dp, Hairline, RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("EV", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = SilverMist, modifier = Modifier.width(28.dp))
                Slider(
                    value = state.settings.evCompensation,
                    onValueChange = onEvChange,
                    valueRange = -2.0f..2.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = AmberGold,
                        activeTrackColor = AmberGold,
                        inactiveTrackColor = Hairline
                    ),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    String.format(Locale.US, "%+.1f", state.settings.evCompensation),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = AmberGold,
                    modifier = Modifier.width(40.dp)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(50, 100, 200, 400, 800, 1600).forEach { iso ->
                    val sel = state.settings.isoValue == iso
                    Surface(
                        onClick = { onIsoChange(iso) },
                        color = if (sel) AmberGold else Graphite,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "ISO $iso",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = if (sel) Obsidian else WarmIvory,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("1/1000s", "1/500s", "1/250s", "1/125s", "1/60s", "1/30s").forEach { sh ->
                    val sel = state.settings.shutterLabel == sh
                    Surface(
                        onClick = { onShutterChange(sh) },
                        color = if (sel) WarmIvory else Graphite,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = sh,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = if (sel) Obsidian else WarmIvory,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
                Surface(
                    onClick = onCycleDateStamp,
                    color = if (state.settings.dateStampOnCapture.name != "OFF") AmberGold.copy(alpha = 0.2f) else Graphite,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "DATE: ${state.settings.dateStampOnCapture.label}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = if (state.settings.dateStampOnCapture.name != "OFF") AmberGold else SilverMist,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

private fun imageProxyToBitmap(image: ImageProxy, mirrorFront: Boolean): Bitmap? {
    return runCatching {
        val buffer = image.planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val matrix = Matrix().apply {
            postRotate(image.imageInfo.rotationDegrees.toFloat())
            if (mirrorFront) {
                postScale(-1f, 1f)
            }
        }
        Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
    }.getOrNull()
}
