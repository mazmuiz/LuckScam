package com.fgcam.app.ui.screen

import androidx.compose.ui.layout.ContentScale

import androidx.compose.ui.graphics.asImageBitmap

import androidx.compose.foundation.Image

import kotlinx.coroutines.launch

import androidx.compose.runtime.rememberCoroutineScope

import androidx.compose.animation.core.Animatable

import com.fgcam.app.util.StorageInfo

import kotlinx.coroutines.delay

import androidx.compose.ui.graphics.Color

import androidx.compose.foundation.layout.width

import androidx.compose.material3.LinearProgressIndicator

import android.annotation.SuppressLint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.fgcam.app.R
import com.fgcam.app.domain.model.CameraMode
import com.fgcam.app.ui.components.FocusRing
import com.fgcam.app.ui.components.GlassButton
import com.fgcam.app.ui.components.GlassTopBar
import com.fgcam.app.ui.components.glassPressable
import com.fgcam.app.ui.components.liquidGlass
import com.fgcam.app.ui.components.HorizonLevel
import com.fgcam.app.ui.components.ModeSelector
import com.fgcam.app.ui.components.ShutterButton
import com.fgcam.app.ui.components.GridOverlay
import com.fgcam.app.ui.components.PeakingOverlay
import com.fgcam.app.ui.components.ZebraOverlay
import com.fgcam.app.ui.components.ZoomControl
import com.fgcam.app.ui.theme.FgCamAccent
import com.fgcam.app.ui.theme.FgCamBackground
import com.fgcam.app.ui.theme.FgCamTextPrimary
import com.fgcam.app.ui.theme.FgCamTypography
import com.fgcam.app.ui.viewmodel.CameraViewModel
import com.fgcam.app.ui.viewmodel.PresetViewModel
import com.fgcam.app.ui.viewmodel.SettingsViewModel

@SuppressLint("ClickableViewAccessibility")
@Composable
fun CameraScreen(
    cameraViewModel: CameraViewModel,
    settingsViewModel: SettingsViewModel,
    presetViewModel: PresetViewModel,
    hasPermissions: Boolean,
    onRequestPermissions: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by settingsViewModel.settings.collectAsState()
    val luts by settingsViewModel.luts.collectAsState()
    val presets by presetViewModel.presets.collectAsState()
    val eisStatus by cameraViewModel.eisStatus.collectAsState()
    val horizonState by cameraViewModel.horizonState.collectAsState()
    val focusState by cameraViewModel.focusState.collectAsState()
    val zebraStats by cameraViewModel.zebraStats.collectAsState()
    val peakingMask by cameraViewModel.peakingMask.collectAsState()
    val lutFrame by cameraViewModel.lutPreviewFrame.collectAsState()
    val saveProgress by cameraViewModel.saveProgress.collectAsState()
    val scope = rememberCoroutineScope()
    val splash = remember { Animatable(0f) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val onShutter: () -> Unit = {
        if (settings.hapticEnabled) {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
        }
        val videoMode = settings.mode == CameraMode.VIDEO || settings.mode == CameraMode.CINEMATIC
        if ((settings.liveEnabled || settings.mode == CameraMode.FOTO) && !videoMode) {
            scope.launch {
                splash.snapTo(0.9f)
                splash.animateTo(0f, tween(durationMillis = 450))
            }
        }
        cameraViewModel.triggerShutter()
    }
    val isRecording by cameraViewModel.isRecording.collectAsState()
    val lastMessage by cameraViewModel.statusMessage.collectAsState()
    val supports10BitHdr = remember { cameraViewModel.supports10BitHdrVideo() }

    var settingsOpen by remember { mutableStateOf(false) }
    var proPanelOpen by remember { mutableStateOf(false) }
    var galleryOpen by remember { mutableStateOf(false) }
    BackHandler(enabled = galleryOpen || settingsOpen) {
        if (galleryOpen) galleryOpen = false else settingsOpen = false
    }
    var shutterPressed by remember { mutableStateOf(false) }
    var viewWidthPx by remember { mutableFloatStateOf(1080f) }
    var viewHeightPx by remember { mutableFloatStateOf(1920f) }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val lutImporterLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            settingsViewModel.importLut(uri)
        }
    }

    LaunchedEffect(hasPermissions) {
        if (hasPermissions) {
            cameraViewModel.startSensors()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraViewModel.stopSensors()
        }
    }

    val activeLut = remember(luts, settings.activeLutId) {
        luts.firstOrNull { it.id == settings.activeLutId }
    }

    LaunchedEffect(hasPermissions, settings, activeLut) {
        if (hasPermissions) {
            cameraViewModel.bindCamera(lifecycleOwner, previewView, settings, activeLut)
        }
    }

    val modeAnimScale by animateFloatAsState(
        targetValue = 1.0f,
        animationSpec = tween(durationMillis = 200),
        label = "modeScale"
    )

    if (!hasPermissions) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(FgCamBackground)
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("PHOTONIX", style = FgCamTypography.titleSmall, color = FgCamAccent)
                Text(
                    text = stringResource(id = R.string.permission_camera_required),
                    style = FgCamTypography.bodyMedium,
                    color = FgCamTextPrimary
                )
                Text(
                    text = "Izin diperlukan agar kamera, mikrofon, dan penyimpanan dapat digunakan sesuai fitur yang dipilih.",
                    style = FgCamTypography.labelSmall,
                    color = com.fgcam.app.ui.theme.FgCamTextSecondary
                )
            }
            Button(
                onClick = onRequestPermissions,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FgCamAccent,
                    contentColor = FgCamBackground
                )
            ) {
                Text(
                    text = stringResource(id = R.string.permission_grant),
                    style = FgCamTypography.labelMedium
                )
            }
        }
        return
    }

    if (galleryOpen) {
        GalleryScreen(
            onClose = { galleryOpen = false },
            activeLut = activeLut,
            lutIntensity = settings.lutIntensity
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FgCamBackground)
            .onSizeChanged { sz ->
                viewWidthPx = sz.width.toFloat().coerceAtLeast(1f)
                viewHeightPx = sz.height.toFloat().coerceAtLeast(1f)
            }
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier
                .fillMaxSize()
                .scale(modeAnimScale)
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoomChange, _ ->
                        val nextZoom = (settings.zoomRatio * zoomChange).coerceIn(1.0f, 8.0f)
                        settingsViewModel.setZoom(nextZoom)
                        cameraViewModel.setZoom(nextZoom)
                    }
                }
                .pointerInput(previewView) {
                    detectTapGestures(
                        onTap = { offset ->
                            val normX = (offset.x / viewWidthPx).coerceIn(0f, 1f)
                            val normY = (offset.y / viewHeightPx).coerceIn(0f, 1f)
                            cameraViewModel.tapFocus(
                                factory = previewView.meteringPointFactory,
                                x = offset.x,
                                y = offset.y,
                                normX = normX,
                                normY = normY,
                                lock = false
                            )
                        },
                        onLongPress = { offset ->
                            val normX = (offset.x / viewWidthPx).coerceIn(0f, 1f)
                            val normY = (offset.y / viewHeightPx).coerceIn(0f, 1f)
                            cameraViewModel.tapFocus(
                                factory = previewView.meteringPointFactory,
                                x = offset.x,
                                y = offset.y,
                                normX = normX,
                                normY = normY,
                                lock = true
                            )
                        }
                    )
                }
        )

        val lutFrameNow = lutFrame
        if (settings.lutEnabled && lutFrameNow != null) {
            Image(
                bitmap = lutFrameNow.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (settings.mode == CameraMode.CINEMATIC || settings.aspectRatio.name == "RATIO_CINEMA") {
            val barHeight = with(LocalDensity.current) { (viewHeightPx * 0.11f).toDp() }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(barHeight)
                    .background(FgCamBackground)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(barHeight)
                    .background(FgCamBackground)
            )
        }

        GridOverlay(style = settings.gridStyle)
        if (settings.horizonLevelEnabled) {
            HorizonLevel(horizonState = horizonState)
        }

        val recordStart by cameraViewModel.recordStartMs.collectAsState()
        var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
        var freeMb by remember { mutableStateOf(0L) }
        LaunchedEffect(recordStart) {
            while (recordStart > 0L) {
                nowMs = System.currentTimeMillis()
                freeMb = StorageInfo.freeMb()
                delay(1000L)
            }
        }
        val paused by cameraViewModel.isPaused.collectAsState()
        if (recordStart > 0L) {
            val secs = ((nowMs - recordStart) / 1000L).coerceAtLeast(0L)
            val perMin = settings.videoBitrate.estimatedMbPerMinute.coerceAtLeast(1)
            val remainMin = freeMb / perMin
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 170.dp)
                    .liquidGlass(cornerRadius = 12.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "REC %02d:%02d".format(secs / 60, secs % 60),
                    style = FgCamTypography.labelSmall,
                    color = FgCamAccent
                )
                Text(
                    text = "Sisa ~$remainMin menit",
                    style = FgCamTypography.labelSmall,
                    color = FgCamTextPrimary
                )
                GlassButton(
                    text = if (paused) "LANJUT" else "JEDA",
                    active = paused,
                    onClick = { cameraViewModel.toggleVideoPause() }
                )
            }
        }

        if (splash.value > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = splash.value))
            )
        }


        if (settings.mode == CameraMode.PRO && settings.zebraEnabled) {
            ZebraOverlay(stats = zebraStats)
            if (settings.peakingEnabled) {
                PeakingOverlay(mask = peakingMask)
            }
        }

        FocusRing(
            focusState = focusState,
            viewWidthPx = viewWidthPx,
            viewHeightPx = viewHeightPx
        )

        GlassTopBar(
            settings = settings,
            eisStatus = eisStatus,
            supports10BitHdr = supports10BitHdr,
            onOpenSettings = { settingsOpen = !settingsOpen },
            onCycleFlash = { settingsViewModel.cycleFlash() },
            onCycleTimer = { settingsViewModel.cycleTimer() },
            onCycleAspectRatio = { settingsViewModel.cycleAspectRatio() },
            showAudioMeter = (settings.mode == CameraMode.VIDEO || settings.mode == CameraMode.CINEMATIC) &&
                !isRecording && settings.audioRecordingEnabled,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 12.dp)
        )

        // Small floating LUT label mirrors the neutral-glass reference layout.
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 14.dp, top = 76.dp)
                .liquidGlass(cornerRadius = 18.dp)
                .clickable { settingsOpen = true }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = "LUT :",
                style = FgCamTypography.labelSmall,
                color = FgCamTextPrimary
            )
            Text(
                text = activeLut?.name ?: "OFF",
                style = FgCamTypography.labelSmall,
                color = FgCamTextPrimary
            )
            Text(
                text = "${(settings.lutIntensity * 100).toInt()}%",
                style = FgCamTypography.labelSmall,
                color = FgCamTextPrimary.copy(alpha = 0.72f)
            )
        }

        // Floating stabilization control inspired by the reference design.
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 12.dp, end = 0.dp)
                .liquidGlass(cornerRadius = 18.dp)
                .clickable { settingsViewModel.setWalkingStabilization(!settings.walkingStabilizationEnabled) }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "Stabilisasi Kamera",
                style = FgCamTypography.labelSmall,
                color = FgCamTextPrimary
            )
            Text(
                text = if (settings.walkingStabilizationEnabled) "WALK ON  ▾" else "STANDAR  ▾",
                style = FgCamTypography.labelSmall,
                color = FgCamAccent
            )
        }

        // Compact right-side quick tools.
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp)
                .liquidGlass(cornerRadius = 28.dp)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Pro  ›",
                style = FgCamTypography.labelMedium,
                color = FgCamTextPrimary,
                modifier = Modifier.clickable {
                    settingsViewModel.setMode(CameraMode.PRO)
                    proPanelOpen = true
                }.padding(vertical = 5.dp)
            )
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0x33FFFFFF)))
            Text(
                text = "LUT",
                style = FgCamTypography.labelMedium,
                color = FgCamTextPrimary,
                modifier = Modifier.clickable { settingsOpen = true }.padding(vertical = 5.dp)
            )
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0x33FFFFFF)))
            Text(
                text = "↶ Reset",
                style = FgCamTypography.labelMedium,
                color = FgCamTextPrimary,
                modifier = Modifier.clickable { settingsViewModel.applyNeutralLook() }.padding(vertical = 5.dp)
            )
        }

        if (!lastMessage.isNullOrBlank()) {
            GlassButton(
                text = lastMessage.orEmpty(),
                active = true,
                onClick = { cameraViewModel.clearStatusMessage() },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (settings.mode == CameraMode.PRO) {
                GlassButton(
                    text = if (proPanelOpen) "PRO CONTROLS  ▾" else "PRO CONTROLS  ▴",
                    active = proPanelOpen,
                    onClick = { proPanelOpen = !proPanelOpen },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                AnimatedVisibility(
                    visible = proPanelOpen,
                    enter = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.97f),
                    exit = fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.97f)
                ) {
                ProModeOverlay(
                    settings = settings,
                    zebraStats = zebraStats,
                    onIsoChange = { settingsViewModel.setProIso(it) },
                    onShutterChange = { settingsViewModel.setProShutter(it) },
                    onWhiteBalanceChange = { settingsViewModel.setProWhiteBalance(it) },
                    onFocusDistanceChange = { settingsViewModel.setProFocusDistance(it) },
                    onZebraToggle = { settingsViewModel.setZebraEnabled(it) },
                    onExposureChange = { settingsViewModel.setExposureEv(it) },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                }
            }

            ZoomControl(
                zoomRatio = settings.zoomRatio,
                onSelectZoom = { z ->
                    settingsViewModel.setZoom(z)
                    cameraViewModel.setZoom(z)
                },
                modifier = Modifier
                    .liquidGlass(cornerRadius = 28.dp)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                supportedZooms = listOf(1f, 2f, 3f, 4f, 5f)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .padding(top = 8.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModeSelector(
                    selectedMode = settings.mode,
                    onSelectMode = { mode -> settingsViewModel.setMode(mode) },
                    onLutClick = { settingsOpen = true },
                    liveEnabled = settings.liveEnabled,
                    onLiveClick = { settingsViewModel.setLive(!settings.liveEnabled) }
                )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .align(Alignment.CenterStart)
                        .glassPressable(cornerRadius = 22.dp) { galleryOpen = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_gallery),
                        contentDescription = stringResource(id = R.string.cd_gallery),
                        tint = FgCamTextPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }

                ShutterButton(
                    isRecording = isRecording,
                    isPressed = shutterPressed,
                    onPressStart = { shutterPressed = true },
                    onPressEnd = { shutterPressed = false },
                    onClick = onShutter,
                    modifier = Modifier.align(Alignment.Center)
                )

                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .glassPressable(cornerRadius = 22.dp, active = settingsOpen, growOnActive = false) { settingsOpen = !settingsOpen },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_settings),
                            contentDescription = stringResource(id = R.string.cd_settings),
                            tint = FgCamTextPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .glassPressable(cornerRadius = 22.dp) {
                                cameraViewModel.switchCamera()
                                cameraViewModel.bindCamera(lifecycleOwner, previewView, settings, activeLut)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_camera_switch),
                            contentDescription = stringResource(id = R.string.cd_switch_camera),
                            tint = FgCamTextPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
            }
        }

        AnimatedVisibility(
            visible = settingsOpen,
            enter = fadeIn(tween(200)) + scaleIn(tween(200), initialScale = 0.985f),
            exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.985f),
            modifier = Modifier.fillMaxSize()
        ) {
            // Full-screen modal scrim owns the layer above all camera controls.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x99000000))
                        .clickable { settingsOpen = false }
                )
                SettingsPanel(
                    settings = settings,
                luts = luts,
                presets = presets,
                onClose = { settingsOpen = false },
                onToggleHdrUltra = { settingsViewModel.setHdrUltra(it) },
                onToggleHaptic = { settingsViewModel.setHaptic(it) },
                onCycleGrid = { settingsViewModel.cycleGrid() },
                onCycleVideoResolution = { settingsViewModel.cycleVideoResolution() },
                onCycleTimer = { settingsViewModel.cycleTimer() },
                onCyclePhotoSize = { settingsViewModel.cyclePhotoSize() },
                onToggleAudio = { settingsViewModel.setAudioRecording(it) },
                onToggleEis = { settingsViewModel.setEis(it) },
                onToggleOis = { settingsViewModel.setOis(it) },
                onSharpeningChange = { settingsViewModel.setSharpening(it) },
                onCameraSharpnessChange = { settingsViewModel.setCameraSharpness(it) },
                onNoiseReductionChange = { settingsViewModel.setNoiseReduction(it) },
                onToggleWalkStab = { settingsViewModel.setWalkingStabilization(it) },
                onWalkStabIntensityChange = { settingsViewModel.setWalkingStabilizationIntensity(it) },
                onToggleAntiShake = { settingsViewModel.setAntiShake(it) },
                onAntiShakeIntensityChange = { settingsViewModel.setAntiShakeIntensity(it) },
                onBitrateChange = { settingsViewModel.setVideoBitrate(it) },
                onToggle10BitHdr = { settingsViewModel.set10BitHdrVideo(it) },
                onToggleLog = { settingsViewModel.setLogProfile(it) },
                onToggleGlassFrame = { settingsViewModel.setGlassFrame(it) },
                onTogglePeaking = { settingsViewModel.setPeaking(it) },
                onSetVideoFps = { settingsViewModel.setVideoFps(it) },
                onSetExposureEv = { settingsViewModel.setExposureEv(it) },
                onApplyLook = { settingsViewModel.applyNeutralLook() },
                onClarityChange = { settingsViewModel.setClarity(it) },
                onToggleSmooth = { settingsViewModel.setSmooth(it) },
                onSmoothIntensityChange = { settingsViewModel.setSmoothIntensity(it) },
                onContrastChange = { settingsViewModel.setContrast(it) },
                onToggleLive = { settingsViewModel.setLive(it) },
                onSetLiveSeconds = { settingsViewModel.setLiveSeconds(it) },
                onToggleAiBokeh = { settingsViewModel.setAiBokeh(it) },
                onBokehStrength = { settingsViewModel.setBokehStrength(it) },
                onSetStabilization = { settingsViewModel.setStabilization(it) },
                onApplyDeviceProfile = { settingsViewModel.applyDeviceProfile() },
                onSelectLut = { lut -> settingsViewModel.toggleLut(lut) },
                onLutIntensityChange = { intensity -> settingsViewModel.setLutIntensity(intensity) },
                onRequestImportLut = { lutImporterLauncher.launch(arrayOf("*/*")) },
                onApplyPreset = { preset ->
                    presetViewModel.applyPreset(preset, settings)
                    settingsOpen = false
                },
                    onSaveCustomPreset = { name ->
                        presetViewModel.saveCustomPreset(name, settings)
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
        // Lapisan simpan berada paling atas agar kontrol kamera tidak tertimpa.
        saveProgress?.let { progress ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.30f))
                    .clickable(enabled = true, onClick = {}),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .liquidGlass(cornerRadius = 22.dp, activeGlow = true)
                        .padding(horizontal = 26.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "MENYIMPAN MEDIA",
                        style = FgCamTypography.labelMedium,
                        color = FgCamTextPrimary
                    )
                    if (progress < 0f) {
                        LinearProgressIndicator(
                            modifier = Modifier.width(220.dp),
                            color = FgCamAccent,
                            trackColor = Color(0x33FFFFFF)
                        )
                    } else {
                        LinearProgressIndicator(
                            progress = progress.coerceIn(0f, 1f),
                            modifier = Modifier.width(220.dp),
                            color = FgCamAccent,
                            trackColor = Color(0x33FFFFFF)
                        )
                        Text(
                            text = "${(progress.coerceIn(0f, 1f) * 100).toInt()}%",
                            style = FgCamTypography.labelSmall,
                            color = FgCamAccent
                        )
                    }
                    Text(
                        text = "Jangan tutup aplikasi dulu",
                        style = FgCamTypography.labelSmall,
                        color = com.fgcam.app.ui.theme.FgCamTextSecondary
                    )
                }
            }
        }

    }
}
