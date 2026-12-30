package com.contentflow.app.platform

import android.Manifest
import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.PlayerSurface
import com.contentflow.app.domain.model.PrompterSettings
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.VideoQualityOption
import com.contentflow.app.domain.model.formatPrompterDuration
import com.contentflow.app.domain.model.teleprompterBodyText
import com.contentflow.app.ui.components.CreatorIcons
import com.contentflow.app.ui.teleprompter.CircleGlassButton
import com.contentflow.app.ui.teleprompter.PrompterSettingsSheet
import com.contentflow.app.ui.teleprompter.RecordingTimerBadge
import com.contentflow.app.ui.teleprompter.ScriptPickerChip
import com.contentflow.app.ui.teleprompter.ScriptSwitcherBottomSheet
import com.contentflow.app.ui.teleprompter.SmallPillButton
import com.contentflow.app.ui.teleprompter.TeleprompterOverlay
import com.contentflow.app.ui.theme.CreatorColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private val AndroidStudioBg = Color(0xFF0A0C12)
private val AndroidStudioSurface = Color(0xFF151822)
private val AndroidStudioSurfaceVariant = Color(0xFF232838)
private val AndroidStudioBorder = Color(0xFF2E3446)
private val AndroidStudioTextPrimary = Color(0xFFF8FAFC)
private val AndroidStudioTextSecondary = Color(0xFF94A3B8)

private data class PrompterCameraState(
    val isFrontCamera: Boolean = true,
    val isTorchEnabled: Boolean = false,
    val hasTorch: Boolean = false,
    val zoomRatio: Float = 1.0f,
    val minZoomRatio: Float = 1.0f,
    val maxZoomRatio: Float = 4.0f,
    val isRecording: Boolean = false,
    val isRecordingPaused: Boolean = false,
    val isScrolling: Boolean = false,
    val countdownRemaining: Int = 0,
    val recordingDurationSec: Int = 0,
    val showScriptOverlay: Boolean = true,
    val cameraError: String? = null,
    val savedVideoUri: Uri? = null,
    val resetScrollTick: Int = 0
)

private class AndroidPrompterController(
    private val scope: CoroutineScope
) {
    private val _cameraState = MutableStateFlow(PrompterCameraState())
    val cameraState: StateFlow<PrompterCameraState> = _cameraState.asStateFlow()

    private val _surfaceRequest = MutableStateFlow<SurfaceRequest?>(null)
    val surfaceRequest: StateFlow<SurfaceRequest?> = _surfaceRequest.asStateFlow()

    private val previewUseCase = Preview.Builder().build().apply {
        setSurfaceProvider { newRequest ->
            _surfaceRequest.value = newRequest
        }
    }

    private var cameraProvider: ProcessCameraProvider? = null
    private var boundCamera: Camera? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var activeRecording: Recording? = null
    private var countdownJob: Job? = null
    @Volatile
    private var isReleased: Boolean = false
    var latestSettings: PrompterSettings = PrompterSettings()

    fun bindCamera(context: Context, lifecycleOwner: LifecycleOwner) {
        if (isReleased) return
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener(
            {
                runCatching {
                    val provider = future.get()
                    if (isReleased) return@runCatching
                    cameraProvider = provider

                    val selectedQuality = when (latestSettings.videoQuality) {
                        VideoQualityOption.HD -> Quality.HD
                        VideoQualityOption.FHD -> Quality.FHD
                    }
                    val qualitySelector = QualitySelector.from(
                        selectedQuality,
                        FallbackStrategy.lowerQualityOrHigherThan(Quality.HD)
                    )
                    val recorder = Recorder.Builder()
                        .setQualitySelector(qualitySelector)
                        .build()

                    val newVideoCapture = VideoCapture.withOutput(recorder)
                    videoCapture = newVideoCapture

                    val selector = if (_cameraState.value.isFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }

                    provider.unbindAll()
                    val camera = provider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        previewUseCase,
                        newVideoCapture
                    )
                    boundCamera = camera
                    val hasFlash = camera.cameraInfo.hasFlashUnit()
                    val zoomInfo = camera.cameraInfo.zoomState.value
                    val minZ = (zoomInfo?.minZoomRatio ?: 1.0f).coerceAtLeast(0.5f)
                    val maxZ = (zoomInfo?.maxZoomRatio ?: 4.0f).coerceAtLeast(minZ)
                    val initialZ = (zoomInfo?.zoomRatio ?: 1.0f).coerceIn(minZ, maxZ)

                    _cameraState.update {
                        it.copy(
                            hasTorch = hasFlash && !it.isFrontCamera,
                            isTorchEnabled = false,
                            zoomRatio = initialZ,
                            minZoomRatio = minZ,
                            maxZoomRatio = maxZ,
                            cameraError = null
                        )
                    }
                }.onFailure { error ->
                    _cameraState.update {
                        it.copy(cameraError = error.localizedMessage ?: "Unable to start camera.")
                    }
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun switchCamera(context: Context, lifecycleOwner: LifecycleOwner) {
        if (_cameraState.value.isRecording || _cameraState.value.countdownRemaining > 0) return
        _cameraState.update { it.copy(isFrontCamera = !it.isFrontCamera, isTorchEnabled = false, zoomRatio = 1.0f) }
        bindCamera(context, lifecycleOwner)
    }

    fun setZoomRatio(ratio: Float) {
        val camera = boundCamera ?: return
        val currentState = _cameraState.value
        val clamped = ratio.coerceIn(currentState.minZoomRatio, currentState.maxZoomRatio)
        runCatching {
            camera.cameraControl.setZoomRatio(clamped)
        }
        _cameraState.update { it.copy(zoomRatio = clamped) }
    }

    fun zoomIn() {
        val current = _cameraState.value.zoomRatio
        val step = if (current < 2.0f) 0.25f else 0.5f
        setZoomRatio(current + step)
    }

    fun zoomOut() {
        val current = _cameraState.value.zoomRatio
        val step = if (current <= 2.0f) 0.25f else 0.5f
        setZoomRatio(current - step)
    }

    fun resetZoom() {
        val currentState = _cameraState.value
        setZoomRatio(1.0f.coerceIn(currentState.minZoomRatio, currentState.maxZoomRatio))
    }

    fun toggleTorch() {
        val camera = boundCamera ?: return
        if (!_cameraState.value.hasTorch) return
        val next = !_cameraState.value.isTorchEnabled
        camera.cameraControl.enableTorch(next)
        _cameraState.update { it.copy(isTorchEnabled = next) }
    }

    fun toggleScrolling() {
        _cameraState.update { it.copy(isScrolling = !it.isScrolling) }
    }

    fun onScriptReachedEnd() {
        _cameraState.update { it.copy(isScrolling = false) }
    }

    fun resetScriptScroll() {
        _cameraState.update {
            it.copy(
                isScrolling = false,
                resetScrollTick = it.resetScrollTick + 1
            )
        }
    }

    fun toggleScriptOverlay() {
        _cameraState.update { it.copy(showScriptOverlay = !it.showScriptOverlay) }
    }

    fun onRecordButtonTapped(context: Context, scriptTitle: String = "") {
        val state = _cameraState.value
        when {
            state.countdownRemaining > 0 -> cancelCountdown()
            state.isRecording -> stopRecording()
            else -> startWithOptionalCountdown(context, scriptTitle)
        }
    }

    private fun startWithOptionalCountdown(context: Context, scriptTitle: String) {
        val countdown = latestSettings.countdownSeconds
        if (countdown <= 0) {
            startRecordingInternal(context, scriptTitle)
            return
        }

        countdownJob?.cancel()
        countdownJob = scope.launch {
            for (sec in countdown downTo 1) {
                _cameraState.update { it.copy(countdownRemaining = sec) }
                delay(1_000L)
            }
            _cameraState.update { it.copy(countdownRemaining = 0) }
            startRecordingInternal(context, scriptTitle)
        }
    }

    private fun cancelCountdown() {
        countdownJob?.cancel()
        countdownJob = null
        _cameraState.update { it.copy(countdownRemaining = 0) }
    }

    private fun startRecordingInternal(context: Context, scriptTitle: String) {
        val capture = videoCapture ?: return
        if (activeRecording != null) return

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
            .format(System.currentTimeMillis())
        val safeScriptTitle = scriptTitle
            .trim()
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(32)
        val displayName = if (safeScriptTitle.isNotBlank()) {
            "ContentFlow_${safeScriptTitle}_$timestamp"
        } else {
            "ContentFlow_$timestamp"
        }
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.Video.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_MOVIES}/ContentFlow"
                )
            }
        }

        val mediaStoreOptions = MediaStoreOutputOptions.Builder(
            context.contentResolver,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        ).setContentValues(contentValues).build()

        var pending = capture.output.prepareRecording(context, mediaStoreOptions)

        val hasAudioPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (latestSettings.audioEnabled && hasAudioPermission) {
            pending = pending.withAudioEnabled()
        }

        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> {
                    _cameraState.update {
                        it.copy(
                            isRecording = true,
                            isRecordingPaused = false,
                            recordingDurationSec = 0,
                            isScrolling = latestSettings.autoScrollOnRecord || it.isScrolling,
                            cameraError = null
                        )
                    }
                }
                is VideoRecordEvent.Pause -> {
                    _cameraState.update {
                        it.copy(isRecordingPaused = true, isScrolling = false)
                    }
                }
                is VideoRecordEvent.Resume -> {
                    _cameraState.update {
                        it.copy(
                            isRecordingPaused = false,
                            isScrolling = latestSettings.autoScrollOnRecord || it.isScrolling
                        )
                    }
                }
                is VideoRecordEvent.Status -> {
                    val secs = (event.recordingStats.recordedDurationNanos / 1_000_000_000L).toInt()
                    _cameraState.update { it.copy(recordingDurationSec = secs) }
                }
                is VideoRecordEvent.Finalize -> {
                    activeRecording = null
                    if (event.hasError()) {
                        _cameraState.update {
                            it.copy(
                                isRecording = false,
                                isRecordingPaused = false,
                                isScrolling = false,
                                cameraError = "Recording failed (error ${event.error})."
                            )
                        }
                    } else {
                        _cameraState.update {
                            it.copy(
                                isRecording = false,
                                isRecordingPaused = false,
                                isScrolling = false,
                                savedVideoUri = event.outputResults.outputUri
                            )
                        }
                    }
                }
            }
        }
    }

    fun togglePauseRecording() {
        val recording = activeRecording ?: return
        if (_cameraState.value.isRecordingPaused) {
            recording.resume()
        } else {
            recording.pause()
        }
    }

    fun stopRecording() {
        activeRecording?.stop()
        activeRecording = null
        _cameraState.update { it.copy(isScrolling = false) }
    }

    fun consumeSavedVideoUri() {
        _cameraState.update { it.copy(savedVideoUri = null) }
    }

    fun clearError() {
        _cameraState.update { it.copy(cameraError = null) }
    }

    fun release() {
        isReleased = true
        countdownJob?.cancel()
        countdownJob = null
        activeRecording?.stop()
        activeRecording = null
        previewUseCase.setSurfaceProvider(null)
        runCatching { cameraProvider?.unbindAll() }
        boundCamera = null
        videoCapture = null
        cameraProvider = null
        _surfaceRequest.value = null
    }
}

@Composable
actual fun PlatformTeleprompterStudio(
    scripts: List<Script>,
    activeScript: Script,
    settings: PrompterSettings,
    onSelectScript: (String) -> Unit,
    onUpdateSettings: ((PrompterSettings) -> PrompterSettings) -> Unit,
    onBack: () -> Unit,
    onEditScript: (String) -> Unit,
    onCreateNewScript: () -> Unit,
    onVideoSaved: (videoUriString: String, scriptId: String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val controller = remember(scope) { AndroidPrompterController(scope) }

    controller.latestSettings = settings

    DisposableEffect(controller) {
        onDispose { controller.release() }
    }

    val state by controller.cameraState.collectAsStateWithLifecycle()
    val surfaceRequest by controller.surfaceRequest.collectAsStateWithLifecycle()

    val scrollState = rememberScrollState()
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showBrightnessBar by remember { mutableStateOf(false) }
    var showScriptPicker by remember { mutableStateOf(false) }
    var showStopRecordingDialog by remember { mutableStateOf(false) }

    fun handleBackAttempt() {
        when {
            state.countdownRemaining > 0 -> controller.onRecordButtonTapped(context)
            state.isRecording -> showStopRecordingDialog = true
            else -> onBack()
        }
    }

    BackHandler(enabled = state.isRecording || state.countdownRemaining > 0) {
        handleBackAttempt()
    }

    val requiredPermissions = remember {
        buildList {
            add(Manifest.permission.CAMERA)
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }.toTypedArray()
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasCameraPermission = grants[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        hasAudioPermission = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCameraPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                hasAudioPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(requiredPermissions)
        }
    }

    val originalBrightness = remember(context) {
        context.findActivity()?.window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    }

    DisposableEffect(context) {
        val window = context.findActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window?.let { w ->
                val lp = w.attributes
                lp.screenBrightness = originalBrightness
                w.attributes = lp
            }
        }
    }

    LaunchedEffect(context, settings.screenBrightness) {
        val window = context.findActivity()?.window ?: return@LaunchedEffect
        val lp = window.attributes
        lp.screenBrightness = if (settings.screenBrightness < 0f) {
            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        } else {
            settings.screenBrightness.coerceIn(0.08f, 1.0f)
        }
        window.attributes = lp
    }

    LaunchedEffect(hasCameraPermission, lifecycleOwner) {
        if (hasCameraPermission) {
            controller.bindCamera(context, lifecycleOwner)
        }
    }

    LaunchedEffect(state.resetScrollTick) {
        if (state.resetScrollTick > 0) {
            scrollState.animateScrollTo(0)
        }
    }

    LaunchedEffect(state.savedVideoUri) {
        val uri = state.savedVideoUri ?: return@LaunchedEffect
        controller.consumeSavedVideoUri()
        onVideoSaved(uri.toString(), activeScript.id)
    }

    if (!hasCameraPermission) {
        PermissionGateScreen(
            onBack = onBack,
            onRequestPermission = { permissionLauncher.launch(requiredPermissions) },
            onOpenSettings = {
                runCatching {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    )
                    context.startActivity(intent)
                }
            }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        surfaceRequest?.let { request ->
            CameraXViewfinder(
                surfaceRequest = request,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, _, zoom, _ ->
                            if (zoom != 1f) {
                                controller.setZoomRatio(controller.cameraState.value.zoomRatio * zoom)
                            }
                        }
                    }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(245.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircleGlassButton(
                    icon = CreatorIcons.ArrowBack,
                    contentDescription = "Back",
                    size = 38.dp,
                    onClick = ::handleBackAttempt
                )

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isRecording) {
                        RecordingTimerBadge(
                            durationSec = state.recordingDurationSec,
                            isPaused = state.isRecordingPaused
                        )
                    } else {
                        ScriptPickerChip(
                            scriptTitle = activeScript.title,
                            enabled = true,
                            onClick = { showScriptPicker = true }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (state.hasTorch) {
                        CircleGlassButton(
                            icon = if (state.isTorchEnabled) CreatorIcons.FlashOn else CreatorIcons.FlashOff,
                            contentDescription = "Torch",
                            size = 38.dp,
                            tint = if (state.isTorchEnabled) CreatorColors.AmberGold else Color.White,
                            onClick = controller::toggleTorch
                        )
                    }
                    CircleGlassButton(
                        icon = CreatorIcons.Brightness,
                        contentDescription = "Screen Brightness",
                        size = 38.dp,
                        tint = if (showBrightnessBar || settings.screenBrightness >= 0f) {
                            CreatorColors.AmberGold
                        } else {
                            Color.White
                        },
                        onClick = { showBrightnessBar = !showBrightnessBar }
                    )
                    CircleGlassButton(
                        icon = if (state.showScriptOverlay) CreatorIcons.Visibility else CreatorIcons.VisibilityOff,
                        contentDescription = "Toggle script",
                        size = 38.dp,
                        onClick = controller::toggleScriptOverlay
                    )
                    CircleGlassButton(
                        icon = CreatorIcons.Edit,
                        contentDescription = "Edit script",
                        size = 38.dp,
                        enabled = !state.isRecording,
                        onClick = { onEditScript(activeScript.id) }
                    )
                }
            }

            AnimatedVisibility(
                visible = state.showScriptOverlay,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                TeleprompterOverlay(
                    scriptText = activeScript.teleprompterBodyText,
                    settings = settings,
                    isScrolling = state.isScrolling,
                    scrollState = scrollState,
                    onReachedEnd = controller::onScriptReachedEnd,
                    onToggleScroll = controller::toggleScrolling,
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(settings.overlayHeightFraction)
                )
            }
        }

        AnimatedVisibility(
            visible = state.countdownRemaining > 0,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 40.dp, vertical = 28.dp)
                    .clickable { controller.onRecordButtonTapped(context) }
            ) {
                Text(
                    text = "${state.countdownRemaining}",
                    fontSize = 72.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = "Tap to cancel",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.78f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnimatedVisibility(
                visible = showBrightnessBar,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val isAutoBrightness = settings.screenBrightness < 0f
                val sliderBrightness = if (isAutoBrightness) 0.75f else settings.screenBrightness.coerceIn(0.1f, 1.0f)
                Surface(
                    color = Color.Black.copy(alpha = 0.68f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, CreatorColors.AmberGold.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = CreatorIcons.Brightness,
                            contentDescription = null,
                            tint = CreatorColors.AmberGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Slider(
                            value = sliderBrightness,
                            onValueChange = { value ->
                                onUpdateSettings { it.copy(screenBrightness = value.coerceIn(0.1f, 1.0f)) }
                            },
                            valueRange = 0.1f..1.0f,
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = CreatorColors.AmberGold,
                                activeTrackColor = CreatorColors.AmberGold,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                            )
                        )
                        Surface(
                            onClick = {
                                onUpdateSettings {
                                    it.copy(screenBrightness = if (isAutoBrightness) 0.85f else -1f)
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (isAutoBrightness) {
                                CreatorColors.AmberGold.copy(alpha = 0.24f)
                            } else {
                                Color.White.copy(alpha = 0.14f)
                            }
                        ) {
                            Text(
                                text = if (isAutoBrightness) "Auto" else "${(sliderBrightness * 100).roundToInt()}%",
                                color = if (isAutoBrightness) CreatorColors.AmberGold else Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            onClick = { showBrightnessBar = false },
                            shape = RoundedCornerShape(999.dp),
                            color = CreatorColors.AmberGold
                        ) {
                            Text(
                                text = "Done",
                                color = Color.Black,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Sleek centered Camera Zoom In / Out pill (plus 2-finger pinch-to-zoom on preview)
            val canZoomOut = state.zoomRatio > state.minZoomRatio + 0.02f
            val canZoomIn = state.zoomRatio < state.maxZoomRatio - 0.02f
            val tenths = (state.zoomRatio * 10f).roundToInt()
            val isZoomed = tenths != 10
            val zoomLabel = "${tenths / 10}.${tenths % 10}x"

            Surface(
                color = Color.Black.copy(alpha = 0.56f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(
                    1.dp,
                    if (isZoomed) CreatorColors.CoralAccent.copy(alpha = 0.65f)
                    else Color.White.copy(alpha = 0.16f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = controller::zoomOut,
                        enabled = canZoomOut,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = if (canZoomOut) 0.16f else 0.06f),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = CreatorIcons.Remove,
                                contentDescription = "Zoom Out",
                                tint = Color.White.copy(alpha = if (canZoomOut) 1f else 0.35f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = controller::resetZoom,
                        shape = RoundedCornerShape(999.dp),
                        color = if (isZoomed) CreatorColors.CoralAccent.copy(alpha = 0.2f) else Color.Transparent
                    ) {
                        Text(
                            text = zoomLabel,
                            color = if (isZoomed) CreatorColors.CoralAccent else Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        onClick = controller::zoomIn,
                        enabled = canZoomIn,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = if (canZoomIn) 0.16f else 0.06f),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = CreatorIcons.Add,
                                contentDescription = "Zoom In",
                                tint = Color.White.copy(alpha = if (canZoomIn) 1f else 0.35f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                color = Color.Black.copy(alpha = 0.56f),
                shape = RoundedCornerShape(999.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SmallPillButton(
                        icon = CreatorIcons.Replay,
                        label = "Top",
                        onClick = controller::resetScriptScroll
                    )
                    SmallPillButton(
                        icon = if (state.isScrolling) CreatorIcons.Pause else CreatorIcons.PlayArrow,
                        label = if (state.isScrolling) "Pause Scroll" else "Auto-Scroll",
                        isActive = state.isScrolling,
                        onClick = controller::toggleScrolling
                    )
                    SmallPillButton(
                        icon = if (hasAudioPermission && settings.audioEnabled) CreatorIcons.Mic else CreatorIcons.MicOff,
                        label = when {
                            !hasAudioPermission -> "Mic Blocked"
                            settings.audioEnabled -> "Mic On"
                            else -> "Muted"
                        },
                        enabled = !state.isRecording,
                        onClick = {
                            if (!hasAudioPermission) {
                                permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                            } else {
                                onUpdateSettings { it.copy(audioEnabled = !it.audioEnabled) }
                            }
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                if (state.isRecording) {
                    CircleGlassButton(
                        icon = if (state.isRecordingPaused) CreatorIcons.PlayArrow else CreatorIcons.Pause,
                        contentDescription = if (state.isRecordingPaused) "Resume" else "Pause",
                        size = 54.dp,
                        onClick = controller::togglePauseRecording
                    )
                } else {
                    CircleGlassButton(
                        icon = CreatorIcons.Tune,
                        contentDescription = "Teleprompter Settings",
                        size = 54.dp,
                        onClick = { showSettingsSheet = true }
                    )
                }

                RecordShutterButton(
                    isRecording = state.isRecording || state.countdownRemaining > 0,
                    onClick = { controller.onRecordButtonTapped(context, activeScript.title) }
                )

                CircleGlassButton(
                    icon = CreatorIcons.Cameraswitch,
                    contentDescription = "Switch camera",
                    size = 54.dp,
                    enabled = !state.isRecording && state.countdownRemaining == 0,
                    onClick = { controller.switchCamera(context, lifecycleOwner) }
                )
            }
        }

        state.cameraError?.let { errorMessage ->
            Snackbar(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp),
                containerColor = AndroidStudioSurface,
                contentColor = AndroidStudioTextPrimary,
                action = {
                    Text(
                        text = "Dismiss",
                        color = CreatorColors.CoralAccent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable { controller.clearError() }
                            .padding(horizontal = 8.dp)
                    )
                }
            ) {
                Text(errorMessage)
            }
        }
    }

    if (showSettingsSheet) {
        PrompterSettingsSheet(
            settings = settings,
            showCameraOptions = true,
            onUpdateSettings = onUpdateSettings,
            onQualityChanged = {
                if (hasCameraPermission && !state.isRecording) {
                    controller.bindCamera(context, lifecycleOwner)
                }
            },
            onDismiss = { showSettingsSheet = false }
        )
    }

    if (showScriptPicker) {
        ScriptSwitcherBottomSheet(
            scripts = scripts,
            activeScriptId = activeScript.id,
            onSelectScript = { id ->
                controller.resetScriptScroll()
                onSelectScript(id)
            },
            onCreateNewScript = onCreateNewScript,
            onDismiss = { showScriptPicker = false }
        )
    }

    if (showStopRecordingDialog) {
        AlertDialog(
            onDismissRequest = { showStopRecordingDialog = false },
            containerColor = AndroidStudioSurface,
            title = {
                Text("Recording in Progress", color = AndroidStudioTextPrimary)
            },
            text = {
                Text(
                    "Stop recording now and save this video take to your Gallery?",
                    color = AndroidStudioTextSecondary
                )
            },
            dismissButton = {
                TextButton(onClick = { showStopRecordingDialog = false }) {
                    Text("Keep Recording", color = AndroidStudioTextSecondary)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showStopRecordingDialog = false
                        controller.stopRecording()
                    }
                ) {
                    Text("Stop & Save", color = CreatorColors.CoralAccent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
actual fun PlatformVideoPreviewScreen(
    videoUriString: String,
    scriptId: String,
    onMarkScriptRecorded: () -> Unit,
    onClearRecordedVideo: () -> Unit,
    onRecordAgain: () -> Unit,
    onDoneBack: () -> Unit
) {
    val context = LocalContext.current
    val videoUri = remember(videoUriString) { videoUriString.toUri() }

    var isPlaying by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var videoAspectRatio by remember { mutableFloatStateOf(9f / 16f) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var markedRecorded by remember { mutableStateOf(false) }
    var playbackError by remember { mutableStateOf<String?>(null) }

    val exoPlayer = remember(context, videoUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUri))
            repeatMode = Player.REPEAT_MODE_ONE
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoAspectRatio = (videoSize.width.toFloat() * videoSize.pixelWidthHeightRatio) /
                        videoSize.height.toFloat()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    playbackError = null
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                playbackError = "Video file not found in Phone Gallery (it may have been moved or deleted)."
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(exoPlayer, isPlaying) {
        positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
        durationMs = exoPlayer.duration.coerceAtLeast(0L)
        while (isPlaying) {
            delay(200L)
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AndroidStudioBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onDoneBack) {
                Icon(
                    imageVector = CreatorIcons.ArrowBack,
                    contentDescription = "Back",
                    tint = AndroidStudioTextPrimary
                )
            }

            Surface(
                color = CreatorColors.MintGreen.copy(alpha = 0.16f),
                shape = RoundedCornerShape(999.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = CreatorIcons.Check,
                        contentDescription = null,
                        tint = CreatorColors.MintGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Saved to Phone Gallery",
                        color = CreatorColors.MintGreen,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            IconButton(onClick = { showDeleteDialog = true }) {
                Icon(
                    imageVector = CreatorIcons.Delete,
                    contentDescription = "Delete video",
                    tint = CreatorColors.DangerRed
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.Black)
                .clickable {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                },
            contentAlignment = Alignment.Center
        ) {
            if (playbackError != null) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = CreatorIcons.VideoCamera,
                        contentDescription = null,
                        tint = AndroidStudioTextSecondary,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = playbackError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AndroidStudioTextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                PlayerSurface(
                    player = exoPlayer,
                    modifier = Modifier.aspectRatio(videoAspectRatio.coerceIn(0.45f, 2.2f))
                )

                if (!isPlaying) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.58f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = CreatorIcons.PlayArrow,
                            contentDescription = "Play",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = {
                    val nextMuted = !isMuted
                    isMuted = nextMuted
                    exoPlayer.volume = if (nextMuted) 0f else 1f
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f))
            ) {
                Icon(
                    imageVector = if (isMuted) CreatorIcons.VolumeOff else CreatorIcons.VolumeUp,
                    contentDescription = "Toggle mute",
                    tint = Color.White
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) CreatorIcons.Pause else CreatorIcons.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = AndroidStudioTextPrimary
                    )
                }

                Slider(
                    value = if (durationMs > 0L) positionMs.toFloat() / durationMs.toFloat() else 0f,
                    onValueChange = { fraction ->
                        if (durationMs > 0L) {
                            exoPlayer.seekTo((fraction * durationMs).toLong())
                        }
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = CreatorColors.CoralAccent,
                        activeTrackColor = CreatorColors.CoralAccent,
                        inactiveTrackColor = AndroidStudioSurfaceVariant
                    ),
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = "${formatPrompterDuration((positionMs / 1000L).toInt())} / ${formatPrompterDuration((durationMs / 1000L).toInt())}",
                    style = MaterialTheme.typography.labelMedium,
                    color = AndroidStudioTextSecondary
                )
            }
        }

        if (scriptId.isNotBlank()) {
            Surface(
                onClick = {
                    if (!markedRecorded) {
                        markedRecorded = true
                        onMarkScriptRecorded()
                    }
                },
                shape = RoundedCornerShape(12.dp),
                color = if (markedRecorded) CreatorColors.MintGreen.copy(alpha = 0.16f) else AndroidStudioSurface,
                border = BorderStroke(
                    1.dp,
                    if (markedRecorded) CreatorColors.MintGreen else AndroidStudioBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = CreatorIcons.Check,
                        contentDescription = null,
                        tint = if (markedRecorded) CreatorColors.MintGreen else AndroidStudioTextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (markedRecorded) "Script Marked as Recorded ✓" else "Mark Script Stage as Recorded",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (markedRecorded) CreatorColors.MintGreen else AndroidStudioTextPrimary
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onRecordAgain,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, AndroidStudioBorder),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = CreatorIcons.VideoCamera,
                    contentDescription = null,
                    tint = AndroidStudioTextPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Record Again", color = AndroidStudioTextPrimary)
            }

            Button(
                onClick = {
                    runCatching {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "video/mp4"
                            putExtra(Intent.EXTRA_STREAM, videoUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Video"))
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CreatorColors.CoralAccent,
                    contentColor = Color.White
                ),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = CreatorIcons.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share", fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = AndroidStudioSurface,
            title = { Text("Delete this video?", color = AndroidStudioTextPrimary) },
            text = {
                Text(
                    "This removes the recorded clip from your gallery.",
                    color = AndroidStudioTextSecondary
                )
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = AndroidStudioTextSecondary)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        runCatching { context.contentResolver.delete(videoUri, null, null) }
                        onClearRecordedVideo()
                        onRecordAgain()
                    }
                ) {
                    Text("Delete", color = CreatorColors.DangerRed)
                }
            }
        )
    }
}

@Composable
private fun RecordShutterButton(
    isRecording: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(82.dp)
            .clip(CircleShape)
            .border(4.dp, Color.White, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isRecording) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(CreatorColors.CoralAccent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = CreatorIcons.Stop,
                    contentDescription = "Stop recording",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(CreatorColors.CoralAccent)
            )
        }
    }
}

@Composable
private fun PermissionGateScreen(
    onBack: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AndroidStudioBg)
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Camera & Mic Needed",
            style = MaterialTheme.typography.headlineSmall,
            color = AndroidStudioTextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "ContentFlow needs Camera and Microphone permissions so you can see yourself and record clean videos while reading your script.",
            style = MaterialTheme.typography.bodyMedium,
            color = AndroidStudioTextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onRequestPermission,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CreatorColors.CoralAccent,
                contentColor = Color.White
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Grant Permissions", fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onOpenSettings,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Open App Settings", color = AndroidStudioTextPrimary)
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onBack,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Back", color = AndroidStudioTextSecondary)
        }
    }
}
