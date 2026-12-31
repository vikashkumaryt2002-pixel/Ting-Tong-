package com.example.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.ContentFormat
import com.example.ui.components.CameraFilterPreset
import com.example.ui.components.CameraModeSwitcherBar
import com.example.ui.components.CameraToolRail
import com.example.ui.components.CameraTopBar
import com.example.ui.components.CreatorMode
import com.example.ui.components.LIVE_MIN_FOLLOWERS
import com.example.ui.components.LiveStreamOverlayPanel
import com.example.ui.components.SoundPickerBottomSheet
import com.example.ui.theme.CoralRose
import com.example.ui.theme.CyberAqua
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.io.File

private const val TAG = "CameraCreatorScreen"
private val SpeedOptions = listOf(0.5f, 1f, 1.5f, 2f)
private val TimerOptions = listOf(0, 3, 10)

@Composable
fun CameraCreatorScreen(
    followersCount: Long = 0L,
    initialMode: CreatorMode = CreatorMode.SHORT,
    onClose: () -> Unit,
    onMediaReady: (format: ContentFormat, uri: Uri?, urlMode: Boolean, musicTrack: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var currentMode by remember(initialMode) { mutableStateOf(initialMode) }
    var selectedSound by remember { mutableStateOf("") }
    var showSoundSheet by remember { mutableStateOf(false) }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var timerSec by remember { mutableIntStateOf(0) }
    var shortDurationSec by remember { mutableIntStateOf(15) }
    var speedFactor by remember { mutableFloatStateOf(1f) }
    var flashEnabled by remember { mutableStateOf(false) }
    var showGrid by remember { mutableStateOf(false) }
    var toolsExpanded by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(CameraFilterPreset.NONE) }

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
    var cameraUnavailable by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var activeOutputFile by remember { mutableStateOf<File?>(null) }
    var discardPendingRecording by remember { mutableStateOf(false) }

    var isRecording by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var countdownValue by remember { mutableIntStateOf(0) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var maxQualityBadge by remember { mutableStateOf<String?>(null) }

    val maxDurationSec = when (currentMode) {
        CreatorMode.SHORT -> shortDurationSec
        CreatorMode.VIDEO -> 180
        else -> 60
    }
    val selectedFormat = if (currentMode == CreatorMode.VIDEO) {
        ContentFormat.VIDEO
    } else {
        ContentFormat.SHORT
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasCameraPermission = result[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        hasAudioPermission = result[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }

    // Request camera + mic once on entry if not yet granted.
    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    // Zero-permission Android Photo Picker (Google Play compliant).
    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onMediaReady(selectedFormat, uri, false, selectedSound)
        }
    }

    val stopRecording: (Boolean) -> Unit = { discard ->
        if (discard) discardPendingRecording = true
        activeRecording?.stop()
        activeRecording = null
    }

    val handleClose: () -> Unit = {
        countdownValue = 0
        if (isRecording) {
            stopRecording(true)
        }
        onClose()
    }

    BackHandler(onBack = handleClose)

    @SuppressLint("MissingPermission")
    fun beginActualRecording() {
        val capture = videoCapture
        if (capture == null) {
            statusBanner = "Camera is still getting ready..."
            return
        }
        val outFile = File(context.cacheDir, "tingtong_rec_${System.currentTimeMillis()}.mp4")
        activeOutputFile = outFile
        discardPendingRecording = false
        statusBanner = null

        val outputOptions = FileOutputOptions.Builder(outFile).build()
        var pending = capture.output.prepareRecording(context, outputOptions)
        if (hasAudioPermission) {
            pending = pending.withAudioEnabled()
        }

        val capturedFormat = selectedFormat
        val capturedSound = selectedSound

        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> {
                    isRecording = true
                    elapsedMs = 0L
                }
                is VideoRecordEvent.Finalize -> {
                    isRecording = false
                    activeRecording = null
                    val shouldDiscard = discardPendingRecording
                    discardPendingRecording = false
                    if (!shouldDiscard && !event.hasError()) {
                        val savedUri = Uri.fromFile(outFile)
                        onMediaReady(capturedFormat, savedUri, false, capturedSound)
                    } else {
                        outFile.delete()
                        if (!shouldDiscard) {
                            Log.e(TAG, "Recording failed: error=${event.error}", event.cause)
                            statusBanner = "Could not save recording. Try Gallery upload."
                        }
                    }
                    activeOutputFile = null
                    elapsedMs = 0L
                }
            }
        }
    }

    // Countdown effect when timer (3s / 10s) is armed.
    LaunchedEffect(countdownValue) {
        if (countdownValue > 0) {
            delay(1000L)
            if (countdownValue == 1) {
                countdownValue = 0
                beginActualRecording()
            } else {
                countdownValue -= 1
            }
        }
    }

    // Elapsed timer & auto-stop when reaching max duration.
    LaunchedEffect(isRecording, maxDurationSec) {
        if (!isRecording) return@LaunchedEffect
        val maxMs = maxDurationSec * 1000L
        while (isRecording) {
            delay(100L)
            elapsedMs = (elapsedMs + 100L).coerceAtMost(maxMs)
            if (elapsedMs >= maxMs) {
                stopRecording(false)
                break
            }
        }
    }

    // Keep torch in sync when flash toggled or camera switches.
    LaunchedEffect(boundCamera, flashEnabled, lensFacing) {
        val cam = boundCamera ?: return@LaunchedEffect
        if (cam.cameraInfo.hasFlashUnit() && lensFacing == CameraSelector.LENS_FACING_BACK) {
            cam.cameraControl.enableTorch(flashEnabled)
        } else if (flashEnabled) {
            flashEnabled = false
        }
    }

    // PreviewView instance kept across recompositions while screen is alive.
    val previewView = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    // Bind CameraX whenever camera permission or lensFacing changes.
    DisposableEffect(hasCameraPermission, lensFacing, lifecycleOwner) {
        if (!hasCameraPermission) {
            return@DisposableEffect onDispose {}
        }
        var providerRef: ProcessCameraProvider? = null
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            try {
                val provider = providerFuture.get()
                providerRef = provider
                val selector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()

                val resolvedSelector = when {
                    provider.hasCamera(selector) -> selector
                    provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                    provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                    else -> {
                        cameraUnavailable = true
                        return@Runnable
                    }
                }

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val recorder = Recorder.Builder()
                    .setQualitySelector(
                        QualitySelector.fromOrderedList(
                            listOf(Quality.UHD, Quality.FHD, Quality.HD, Quality.SD),
                            FallbackStrategy.lowerQualityOrHigherThan(Quality.HD),
                        )
                    )
                    .build()
                val capture = VideoCapture.withOutput(recorder)

                provider.unbindAll()
                val camera = provider.bindToLifecycle(
                    lifecycleOwner,
                    resolvedSelector,
                    preview,
                    capture,
                )
                boundCamera = camera
                videoCapture = capture
                cameraUnavailable = false
                val supported = try {
                    Recorder.getVideoCapabilities(camera.cameraInfo)
                        .getSupportedQualities(androidx.camera.core.DynamicRange.SDR)
                } catch (_: Exception) {
                    emptyList()
                }
                maxQualityBadge = when {
                    Quality.UHD in supported -> "4K UHD"
                    Quality.FHD in supported -> "1080p HD"
                    Quality.HD in supported -> "720p HD"
                    else -> null
                }
            } catch (e: Exception) {
                Log.e(TAG, "CameraX bind failed", e)
                cameraUnavailable = true
            }
        }
        providerFuture.addListener(listener, ContextCompat.getMainExecutor(context))

        onDispose {
            try {
                if (activeRecording != null) {
                    discardPendingRecording = true
                    activeRecording?.stop()
                    activeRecording = null
                }
                boundCamera?.cameraControl?.enableTorch(false)
                providerRef?.unbindAll()
            } catch (_: Exception) {
            }
        }
    }

    val topGradient = remember {
        Brush.verticalGradient(
            listOf(Color.Black.copy(alpha = 0.58f), Color.Transparent)
        )
    }
    val bottomGradient = remember {
        Brush.verticalGradient(
            listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
        )
    }
    val shutterInnerSize by animateDpAsState(
        targetValue = if (isRecording) 30.dp else 64.dp,
        animationSpec = tween(180),
        label = "shutterInnerSize",
    )
    val shutterInnerCorner by animateDpAsState(
        targetValue = if (isRecording) 8.dp else 32.dp,
        animationSpec = tween(180),
        label = "shutterInnerCorner",
    )
    val canCapture = hasCameraPermission && !cameraUnavailable &&
        (currentMode == CreatorMode.SHORT || currentMode == CreatorMode.VIDEO)
    val canUseFlash = boundCamera?.cameraInfo?.hasFlashUnit() == true &&
        lensFacing == CameraSelector.LENS_FACING_BACK

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // Rounded fullscreen camera viewport
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(ObsidianSurface),
        ) {
            if (hasCameraPermission && !cameraUnavailable) {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                // Sleek fallback card when permission denied or no hardware camera
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF1A1624), Color(0xFF0D0D12))
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(CoralRose.copy(alpha = 0.16f)),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VideocamOff,
                                contentDescription = null,
                                tint = CoralRose,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(
                                if (cameraUnavailable) R.string.camera_unavailable_title
                                else R.string.camera_permission_title
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(
                                if (cameraUnavailable) R.string.camera_unavailable_body
                                else R.string.camera_permission_body
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        if (!hasCameraPermission) {
                            Button(
                                onClick = {
                                    permissionLauncher.launch(
                                        arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CoralRose,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("grant_camera_permission_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.grant_camera_access),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                        OutlinedButton(
                            onClick = {
                                galleryPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.pick_video),
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            // Active live filter tint overlay
            if (activeFilter != CameraFilterPreset.NONE) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(activeFilter.tintColor),
                )
            }

            // Optional 3x3 composition grid
            if (showGrid && hasCameraPermission && !cameraUnavailable) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 1.dp.toPx()
                    val color = Color.White.copy(alpha = 0.28f)
                    drawLine(color, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), stroke)
                    drawLine(color, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), stroke)
                    drawLine(color, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), stroke)
                    drawLine(color, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), stroke)
                }
            }

            // Edge scrims for crisp floating icon contrast
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .align(Alignment.TopCenter)
                    .background(topGradient),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .align(Alignment.BottomCenter)
                    .background(bottomGradient),
            )

            // Top progress bar + floating bar (X / Add sound / Effects)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
            ) {
                val progress = if (isRecording && maxDurationSec > 0) {
                    (elapsedMs.toFloat() / (maxDurationSec * 1000f)).coerceIn(0f, 1f)
                } else 0f
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 12.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.36f)),
                ) {
                    if (progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(4.dp)
                                .background(CoralRose, RoundedCornerShape(50)),
                        )
                    }
                }

                CameraTopBar(
                    selectedSound = selectedSound,
                    isRecording = isRecording,
                    activeFilter = activeFilter,
                    onClose = handleClose,
                    onOpenSoundPicker = { showSoundSheet = true },
                    onCycleFilter = {
                        val all = CameraFilterPreset.entries
                        activeFilter = all[(all.indexOf(activeFilter) + 1) % all.size]
                    },
                )

                // Active recording timer badge, error status, or detected max camera quality
                val pillText = when {
                    isRecording -> {
                        val secs = (elapsedMs / 1000L).toInt()
                        "● 0:${secs.toString().padStart(2, '0')} / ${maxDurationSec}s"
                    }
                    statusBanner != null -> statusBanner
                    maxQualityBadge != null && (currentMode == CreatorMode.SHORT || currentMode == CreatorMode.VIDEO) -> maxQualityBadge
                    else -> null
                }
                if (pillText != null) {
                    val isQualityPill = !isRecording && statusBanner == null && maxQualityBadge != null
                    Surface(
                        color = when {
                            isRecording -> CoralRose.copy(alpha = 0.9f)
                            isQualityPill -> Color.Black.copy(alpha = 0.52f)
                            else -> Color.Black.copy(alpha = 0.72f)
                        },
                        border = if (isQualityPill) BorderStroke(0.75.dp, CyberAqua.copy(alpha = 0.75f)) else null,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 4.dp),
                    ) {
                        Text(
                            text = pillText,
                            style = if (isQualityPill) MaterialTheme.typography.labelSmall
                            else MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isQualityPill) CyberAqua else Color.White,
                            modifier = Modifier.padding(
                                horizontal = if (isQualityPill) 10.dp else 14.dp,
                                vertical = if (isQualityPill) 4.dp else 6.dp,
                            ),
                        )
                    }
                }
            }

            // Right-side vertical frosted glass tool pill (Short & Video modes)
            if (currentMode == CreatorMode.SHORT || currentMode == CreatorMode.VIDEO) {
                CameraToolRail(
                    isShortMode = currentMode == CreatorMode.SHORT,
                    maxDurationSec = shortDurationSec,
                    timerSec = timerSec,
                    speedFactor = speedFactor,
                    flashEnabled = flashEnabled,
                    canUseFlash = canUseFlash,
                    showGrid = showGrid,
                    activeFilter = activeFilter,
                    expanded = toolsExpanded,
                    onFlipCamera = {
                        if (!isRecording) {
                            flashEnabled = false
                            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                CameraSelector.LENS_FACING_FRONT
                            } else {
                                CameraSelector.LENS_FACING_BACK
                            }
                        }
                    },
                    onCycleTimer = {
                        if (!isRecording) {
                            timerSec = TimerOptions[(TimerOptions.indexOf(timerSec) + 1) % TimerOptions.size]
                        }
                    },
                    onToggleDuration = {
                        if (!isRecording) {
                            shortDurationSec = if (shortDurationSec == 15) 60 else 15
                        }
                    },
                    onCycleFilter = {
                        val all = CameraFilterPreset.entries
                        activeFilter = all[(all.indexOf(activeFilter) + 1) % all.size]
                    },
                    onCycleSpeed = {
                        if (!isRecording) {
                            val idx = SpeedOptions.indexOf(speedFactor).coerceAtLeast(0)
                            speedFactor = SpeedOptions[(idx + 1) % SpeedOptions.size]
                        }
                    },
                    onToggleFlash = { flashEnabled = !flashEnabled },
                    onToggleGrid = { showGrid = !showGrid },
                    onToggleExpanded = { toolsExpanded = !toolsExpanded },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 12.dp),
                )
            }

            // Centered countdown overlay before timer recording starts
            androidx.compose.animation.AnimatedVisibility(
                visible = countdownValue > 0,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = "$countdownValue",
                        fontSize = 64.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                }
            }

            // Live mode: locked below 100 followers, unlocks Camera Live + Phone Screen Live at 100+
            if (currentMode == CreatorMode.LIVE) {
                LiveStreamOverlayPanel(
                    followersCount = followersCount,
                    onSwitchToShort = { currentMode = CreatorMode.SHORT },
                    onPickGallery = {
                        galleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 20.dp),
                )
            }

            // Post mode quick composer card
            if (currentMode == CreatorMode.POST) {
                ModeNoticeCard(
                    icon = Icons.Rounded.EditNote,
                    accentColor = CyberAqua,
                    title = stringResource(R.string.post_mode_title),
                    body = stringResource(R.string.post_mode_body),
                    primaryLabel = stringResource(R.string.post_pick_gallery),
                    onPrimaryClick = {
                        galleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    secondaryLabel = stringResource(R.string.post_add_url),
                    onSecondaryClick = {
                        onMediaReady(ContentFormat.VIDEO, null, true, selectedSound)
                    },
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                )
            }

            // Bottom capture row (Gallery left, Shutter center, Quick filters + URL right)
            if (currentMode == CreatorMode.SHORT || currentMode == CreatorMode.VIDEO) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Left: Gallery picker button (zero-permission PickVisualMedia)
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.Black.copy(alpha = 0.52f))
                                    .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                                    .clickable(enabled = !isRecording) {
                                        galleryPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    }
                                    .testTag("camera_gallery_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = stringResource(R.string.camera_gallery),
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp),
                                )
                            }

                            if (!isRecording) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.45f))
                                        .clickable {
                                            onMediaReady(selectedFormat, null, true, selectedSound)
                                        }
                                        .testTag("camera_url_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Link,
                                        contentDescription = stringResource(R.string.camera_url_shortcut),
                                        tint = CyberAqua,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Center: Iconic YouTube Shorts Shutter Button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .border(
                                width = 4.dp,
                                color = if (isRecording) CoralRose else Color.White,
                                shape = CircleShape,
                            )
                            .clickable(enabled = canCapture) {
                                when {
                                    isRecording -> stopRecording(false)
                                    countdownValue > 0 -> countdownValue = 0
                                    timerSec > 0 -> countdownValue = timerSec
                                    else -> beginActualRecording()
                                }
                            }
                            .testTag("camera_shutter_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(shutterInnerSize)
                                .clip(RoundedCornerShape(shutterInnerCorner))
                                .background(
                                    when {
                                        isRecording -> CoralRose
                                        canCapture -> Color.White
                                        else -> Color.White.copy(alpha = 0.38f)
                                    }
                                ),
                        )
                    }

                    // Right: Quick filter swatch circles (matching Shorts reference)
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        if (!isRecording) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                            ) {
                                CameraFilterPreset.entries.take(3).forEach { preset ->
                                    val isSelected = activeFilter == preset
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(preset.swatchColors))
                                            .border(
                                                width = if (isSelected) 2.5.dp else 1.dp,
                                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.35f),
                                                shape = CircleShape,
                                            )
                                            .clickable { activeFilter = preset }
                                            .testTag("camera_filter_${preset.label.lowercase()}"),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom black mode switcher bar: Video | Short | Live | Post
        CameraModeSwitcherBar(
            currentMode = currentMode,
            enabled = !isRecording && countdownValue == 0,
            isLiveLocked = followersCount < LIVE_MIN_FOLLOWERS,
            onModeSelected = { currentMode = it },
            modifier = Modifier
                .background(Color.Black)
                .windowInsetsPadding(WindowInsets.navigationBars),
        )
    }

    if (showSoundSheet) {
        SoundPickerBottomSheet(
            selectedSound = selectedSound,
            onDismiss = { showSoundSheet = false },
            onSelectSound = { sound ->
                selectedSound = sound
                showSoundSheet = false
            },
        )
    }
}

@Composable
private fun ModeNoticeCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    title: String,
    body: String,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    secondaryLabel: String,
    onSecondaryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = ObsidianBackground.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.18f)),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = onSecondaryClick,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text(
                        text = secondaryLabel,
                        color = Color.White,
                        maxLines = 1,
                    )
                }
                Button(
                    onClick = onPrimaryClick,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = if (accentColor == CyberAqua) ObsidianBackground else Color.White,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text(
                        text = primaryLabel,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
