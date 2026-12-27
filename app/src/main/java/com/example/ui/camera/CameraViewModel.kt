package com.example.ui.camera

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.ai.AutoFrameAnalyzer
import com.example.data.AspectRatioOption
import com.example.data.AutoFrameResult
import com.example.data.CameraSettings
import com.example.data.DateStampStyle
import com.example.data.FilmLook
import com.example.data.FlashModeOption
import com.example.data.GridMode
import com.example.data.PhotoRecord
import com.example.data.PhotoRepository
import com.example.data.PoseGuide
import com.example.data.TargetFrameRect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

sealed interface AutoFrameUiState {
    data object Idle : AutoFrameUiState
    data object Scanning : AutoFrameUiState
    data class Ready(val result: AutoFrameResult) : AutoFrameUiState
    data class Error(val message: String) : AutoFrameUiState
}

enum class StudioScene(val label: String, val resId: Int) {
    CAFE("Cafe", R.drawable.img_sample_cafe_1798400667469),
    ARCH("Arches", R.drawable.img_sample_architecture_1798400668520),
    COAST("Coast", R.drawable.img_sample_coast_1798400668560),
    NIGHT("Night", R.drawable.img_sample_night_1798400667520)
}

data class CameraUiState(
    val settings: CameraSettings = CameraSettings(),
    val targetFrame: TargetFrameRect? = null,
    val autoFrameState: AutoFrameUiState = AutoFrameUiState.Idle,
    val isDrawFrameMode: Boolean = false,
    val activePose: PoseGuide? = null,
    val poseOpacity: Float = 0.72f,
    val poseMirrored: Boolean = false,
    val showPoseSheet: Boolean = false,
    val showLooksTray: Boolean = false,
    val showProTray: Boolean = false,
    val horizonRollDegrees: Float = 0f,
    val studioScene: StudioScene = StudioScene.CAFE,
    val lastCapturedId: Long? = null,
    val captureFlashTick: Int = 0,
    val statusBanner: String? = null
) {
    val alignmentScore: Float
        get() {
            val frame = targetFrame ?: return 0f
            val levelScore = (1f - (abs(horizonRollDegrees) / 14f)).coerceIn(0f, 1f)
            val targetZoom = (autoFrameState as? AutoFrameUiState.Ready)?.result?.recommendedZoom ?: settings.zoomRatio
            val zoomScore = (1f - abs(settings.zoomRatio - targetZoom) / 1.2f).coerceIn(0.25f, 1f)
            val targetEv = (autoFrameState as? AutoFrameUiState.Ready)?.result?.recommendedEv ?: settings.evCompensation
            val evScore = (1f - abs(settings.evCompensation - targetEv) / 1.6f).coerceIn(0.35f, 1f)
            val base = if (frame.isAiGenerated) 0.35f * levelScore + 0.35f * zoomScore + 0.30f * evScore else 0.55f * levelScore + 0.45f
            return base.coerceIn(0f, 1f)
        }

    val isShutterAligned: Boolean
        get() = targetFrame != null && alignmentScore >= 0.82f
}

class CameraViewModel(
    application: Application,
    private val repository: PhotoRepository,
    private val analyzer: AutoFrameAnalyzer = AutoFrameAnalyzer()
) : AndroidViewModel(application), SensorEventListener {

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    val latestPhoto: StateFlow<PhotoRecord?> = repository.photos
        .map { it.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val sensorManager: SensorManager? =
        application.getSystemService(SensorManager::class.java)
    private val displayManager: DisplayManager? =
        application.getSystemService(DisplayManager::class.java)
    private val accelerometer: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var smoothedRoll = 0f

    fun startSensors() {
        accelerometer?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun stopSensors() {
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val magnitude = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
        if (magnitude < 1f) return

        // Use DisplayManager exclusively for rotation remapping (API 24-37+ safe)
        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        val (rx, ry) = when (rotation) {
            Surface.ROTATION_90 -> Pair(-y, x)
            Surface.ROTATION_180 -> Pair(-x, -y)
            Surface.ROTATION_270 -> Pair(y, -x)
            else -> Pair(x, y)
        }

        // Compute horizon roll when phone is held upright
        val rawRoll = if (abs(ry) > 2.2f) {
            Math.toDegrees(atan2(rx.toDouble(), ry.toDouble())).toFloat()
        } else {
            0f
        }
        smoothedRoll = smoothedRoll * 0.78f + rawRoll * 0.22f
        _uiState.update { it.copy(horizonRollDegrees = smoothedRoll) }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onCleared() {
        stopSensors()
        super.onCleared()
    }

    fun cycleAspectRatio() {
        val all = AspectRatioOption.entries
        _uiState.update { state ->
            val next = all[(all.indexOf(state.settings.aspectRatio) + 1) % all.size]
            state.copy(settings = state.settings.copy(aspectRatio = next))
        }
    }

    fun setAspectRatio(ratio: AspectRatioOption) {
        _uiState.update { it.copy(settings = it.settings.copy(aspectRatio = ratio)) }
    }

    fun cycleGridMode() {
        val all = GridMode.entries
        _uiState.update { state ->
            val next = all[(all.indexOf(state.settings.gridMode) + 1) % all.size]
            state.copy(settings = state.settings.copy(gridMode = next))
        }
    }

    fun cycleFlashMode() {
        val all = FlashModeOption.entries
        _uiState.update { state ->
            val next = all[(all.indexOf(state.settings.flashMode) + 1) % all.size]
            state.copy(settings = state.settings.copy(flashMode = next))
        }
    }

    fun toggleFrontCamera() {
        _uiState.update {
            it.copy(settings = it.settings.copy(isFrontCamera = !it.settings.isFrontCamera))
        }
    }

    fun toggleRaw() {
        _uiState.update {
            it.copy(settings = it.settings.copy(rawEnabled = !it.settings.rawEnabled))
        }
    }

    fun setFilmLook(look: FilmLook) {
        _uiState.update { it.copy(settings = it.settings.copy(filmLook = look)) }
    }

    fun setEv(ev: Float) {
        _uiState.update { it.copy(settings = it.settings.copy(evCompensation = ev.coerceIn(-2f, 2f))) }
    }

    fun setIso(iso: Int) {
        _uiState.update { it.copy(settings = it.settings.copy(isoValue = iso)) }
    }

    fun setShutter(label: String) {
        _uiState.update { it.copy(settings = it.settings.copy(shutterLabel = label)) }
    }

    fun setWhiteBalance(kelvin: Int) {
        _uiState.update { it.copy(settings = it.settings.copy(whiteBalanceKelvin = kelvin)) }
    }

    fun setZoom(zoom: Float) {
        _uiState.update { it.copy(settings = it.settings.copy(zoomRatio = zoom.coerceIn(1.0f, 3.0f))) }
    }

    fun cycleDateStamp() {
        val all = DateStampStyle.entries
        _uiState.update { state ->
            val next = all[(all.indexOf(state.settings.dateStampOnCapture) + 1) % all.size]
            state.copy(settings = state.settings.copy(dateStampOnCapture = next))
        }
    }

    fun toggleHorizonLevel() {
        _uiState.update {
            it.copy(settings = it.settings.copy(showHorizonLevel = !it.settings.showHorizonLevel))
        }
    }

    fun toggleLooksTray() {
        _uiState.update {
            it.copy(showLooksTray = !it.showLooksTray, showProTray = false, showPoseSheet = false)
        }
    }

    fun toggleProTray() {
        _uiState.update {
            it.copy(showProTray = !it.showProTray, showLooksTray = false, showPoseSheet = false)
        }
    }

    fun setShowPoseSheet(show: Boolean) {
        _uiState.update {
            it.copy(showPoseSheet = show, showLooksTray = false, showProTray = false)
        }
    }

    fun selectPose(pose: PoseGuide?) {
        _uiState.update { it.copy(activePose = pose) }
    }

    fun setPoseOpacity(opacity: Float) {
        _uiState.update { it.copy(poseOpacity = opacity) }
    }

    fun togglePoseMirror() {
        _uiState.update { it.copy(poseMirrored = !it.poseMirrored) }
    }

    fun toggleDrawFrameMode() {
        _uiState.update {
            val next = !it.isDrawFrameMode
            it.copy(
                isDrawFrameMode = next,
                showLooksTray = false,
                showProTray = false,
                statusBanner = if (next) "Drag on viewfinder to draw your frame" else null
            )
        }
    }

    fun setCustomFrame(rect: TargetFrameRect) {
        _uiState.update {
            it.copy(
                targetFrame = rect,
                isDrawFrameMode = false,
                autoFrameState = AutoFrameUiState.Idle,
                statusBanner = "Frame locked · level & shoot"
            )
        }
    }

    fun clearTargetFrame() {
        _uiState.update {
            it.copy(
                targetFrame = null,
                isDrawFrameMode = false,
                autoFrameState = AutoFrameUiState.Idle,
                statusBanner = null
            )
        }
    }

    fun cycleStudioScene() {
        val all = StudioScene.entries
        _uiState.update { state ->
            val next = all[(all.indexOf(state.studioScene) + 1) % all.size]
            state.copy(
                studioScene = next,
                targetFrame = null,
                autoFrameState = AutoFrameUiState.Idle
            )
        }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun runAutoFrameScan(previewBitmap: Bitmap?) {
        if (_uiState.value.autoFrameState is AutoFrameUiState.Scanning) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    autoFrameState = AutoFrameUiState.Scanning,
                    isDrawFrameMode = false,
                    showLooksTray = false,
                    showProTray = false,
                    statusBanner = null
                )
            }
            val bitmapToAnalyze = previewBitmap ?: withContext(Dispatchers.IO) {
                BitmapFactory.decodeResource(
                    getApplication<Application>().resources,
                    _uiState.value.studioScene.resId
                )
            }
            if (bitmapToAnalyze == null) {
                _uiState.update {
                    it.copy(autoFrameState = AutoFrameUiState.Error("Could not capture frame to scan."))
                }
                return@launch
            }
            val result = analyzer.analyzeScene(bitmapToAnalyze)
            result.fold(
                onSuccess = { analysis ->
                    _uiState.update {
                        it.copy(
                            autoFrameState = AutoFrameUiState.Ready(analysis),
                            targetFrame = TargetFrameRect(
                                left = analysis.boxLeft,
                                top = analysis.boxTop,
                                right = analysis.boxRight,
                                bottom = analysis.boxBottom,
                                isAiGenerated = true,
                                label = analysis.headline
                            )
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            autoFrameState = AutoFrameUiState.Error(
                                err.localizedMessage ?: "Auto Frame scan failed. Please try again."
                            )
                        )
                    }
                }
            )
        }
    }

    fun applyAutoFrameRecommendations() {
        val ready = _uiState.value.autoFrameState as? AutoFrameUiState.Ready ?: return
        val rec = ready.result
        _uiState.update {
            it.copy(
                settings = it.settings.copy(
                    aspectRatio = rec.recommendedAspect,
                    zoomRatio = rec.recommendedZoom,
                    evCompensation = rec.recommendedEv,
                    filmLook = rec.recommendedLook
                ),
                statusBanner = "Applied ${rec.recommendedLook.displayName} · ${rec.recommendedAspect.label}"
            )
        }
    }

    fun dismissAutoFrame() {
        _uiState.update {
            it.copy(
                autoFrameState = AutoFrameUiState.Idle,
                targetFrame = null
            )
        }
    }

    fun saveCapturedBitmap(bitmap: Bitmap, title: String = "Frame Capture") {
        viewModelScope.launch {
            val id = repository.saveBitmapAsCapture(bitmap, _uiState.value.settings, title)
            _uiState.update {
                it.copy(
                    lastCapturedId = id,
                    captureFlashTick = it.captureFlashTick + 1,
                    statusBanner = "Saved to Library"
                )
            }
        }
    }

    fun captureStudioScene() {
        viewModelScope.launch {
            val scene = _uiState.value.studioScene
            val bitmap = withContext(Dispatchers.IO) {
                BitmapFactory.decodeResource(getApplication<Application>().resources, scene.resId)
            }
            if (bitmap != null) {
                val id = repository.saveBitmapAsCapture(
                    bitmap,
                    _uiState.value.settings,
                    "${scene.label} Frame"
                )
                _uiState.update {
                    it.copy(
                        lastCapturedId = id,
                        captureFlashTick = it.captureFlashTick + 1,
                        statusBanner = "Captured to Library"
                    )
                }
            }
        }
    }
}
