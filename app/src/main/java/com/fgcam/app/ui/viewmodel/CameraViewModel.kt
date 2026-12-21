package com.fgcam.app.ui.viewmodel

import com.fgcam.app.camera.LiveNaming

import kotlinx.coroutines.delay

import androidx.camera.core.MeteringPointFactory
import androidx.camera.view.PreviewView
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fgcam.app.camera.CameraController
import com.fgcam.app.camera.EisIndicatorController
import com.fgcam.app.camera.EisStatusState
import com.fgcam.app.camera.FocusUiState
import com.fgcam.app.camera.HorizonLevelController
import com.fgcam.app.camera.HorizonState
import com.fgcam.app.camera.PeakingMask
import com.fgcam.app.camera.SaveProgress
import com.fgcam.app.camera.ZebraClippingStats
import com.fgcam.app.domain.model.CameraMode
import com.fgcam.app.domain.model.CameraSettings
import com.fgcam.app.domain.model.DeviceTier
import com.fgcam.app.domain.model.Lut
import com.fgcam.app.domain.usecase.CheckFeatureSupportUseCase
import com.fgcam.app.domain.usecase.DetectDeviceTierUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import javax.inject.Inject

@HiltViewModel
class CameraViewModel @Inject constructor(
    private val cameraController: CameraController,
    private val horizonLevelController: HorizonLevelController,
    private val eisIndicatorController: EisIndicatorController,
    private val detectDeviceTierUseCase: DetectDeviceTierUseCase,
    private val checkFeatureSupportUseCase: CheckFeatureSupportUseCase
) : ViewModel() {

    private val deviceTier: DeviceTier = detectDeviceTierUseCase.execute()

    private val _hasPermissions = MutableStateFlow(false)
    val hasPermissions: StateFlow<Boolean> = _hasPermissions.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val eisStatus: StateFlow<EisStatusState> = eisIndicatorController.status
    val horizonState: StateFlow<HorizonState> = horizonLevelController.horizonState
    val focusState: StateFlow<FocusUiState> = cameraController.focusController.focusState
    val zebraStats: StateFlow<ZebraClippingStats> = cameraController.zebraAnalyzer.stats
    val peakingMask: StateFlow<PeakingMask> = cameraController.peakingAnalyzer.mask
    val saveProgress: StateFlow<Float?> = SaveProgress.state
    val recordStartMs: StateFlow<Long> = cameraController.recordStartMs
    val lutPreviewFrame: StateFlow<android.graphics.Bitmap?> = cameraController.lutPreviewFrame
    val isPaused: StateFlow<Boolean> = cameraController.isPaused

    fun toggleVideoPause() = cameraController.toggleVideoPause()
    val isRecording: StateFlow<Boolean> = cameraController.isRecording

    fun setPermissionsGranted(granted: Boolean) {
        _hasPermissions.value = granted
    }

    fun startSensors() {
        horizonLevelController.start()
    }

    fun stopSensors() {
        horizonLevelController.stop()
    }

    fun supports10BitHdrVideo(): Boolean =
        checkFeatureSupportUseCase.execute().supportsHdr10Metadata

    fun bindCamera(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        settings: CameraSettings,
        activeLut: Lut?
    ) {
        viewModelScope.launch {
            runCatching {
                cameraController.bindCamera(
                    lifecycleOwner = lifecycleOwner,
                    previewView = previewView,
                    settings = settings,
                    deviceTier = deviceTier,
                    activeLut = activeLut
                )
            }.onFailure { err ->
                _statusMessage.value = "KAMERA ERROR: ${err.message ?: "GAGAL BIND"}"
            }
        }
    }

    fun switchCamera() {
        cameraController.switchCamera()
    }

    fun setZoom(zoomRatio: Float) {
        cameraController.setZoom(zoomRatio)
    }

    fun tapFocus(
        factory: MeteringPointFactory,
        x: Float,
        y: Float,
        normX: Float,
        normY: Float,
        lock: Boolean
    ) {
        cameraController.tapFocus(factory, x, y, normX, normY, lock)
    }

    private var liveCaptureInProgress = false

    fun triggerShutter() {
        viewModelScope.launch {
            if (liveCaptureInProgress) return@launch
            if (cameraController.isRecording.value || cameraController.isVideoMode()) {
                cameraController.toggleVideoRecording()
                return@launch
            }

            val (live, liveSec) = cameraController.liveSettings()
            if (live) {
                liveCaptureInProgress = true
                val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss_SSS", java.util.Locale.US)
                    .format(java.util.Date())
                val liveBase = "FGCAM_LIVE_$stamp"
                LiveNaming.base = liveBase
                try {
                    // Start the companion clip first and wait for CameraX's Start event.
                    val videoCaptureReady = cameraController.toggleVideoRecording()
                    if (!videoCaptureReady) {
                        _statusMessage.value = "FOTO LIVE GAGAL: VideoCapture belum siap. Coba masuk ulang ke mode LIVE."
                        return@launch
                    }
                    val started = withTimeoutOrNull(8_000L) {
                        cameraController.isRecording.first { it }
                    } ?: false
                    if (!started) {
                        cameraController.stopVideoRecording()
                        _statusMessage.value = "FOTO LIVE GAGAL: kamera tidak memulai video"
                        return@launch
                    }

                    // The deadline is anchored to CameraX's real Start event, not
                    // to the end of still capture. This prevents 6s clips becoming
                    // 6s + photo processing time (the previous overrun bug).
                    val recordStartedAt = cameraController.recordStartMs.value
                    val durationMs = liveSec.coerceIn(3, 7) * 1_000L
                    val stopAt = recordStartedAt + durationMs

                    // Fallback path: record a complete companion clip. The still is
                    // captured at the 2-second presentation point; this is NOT a
                    // pre-shutter ring buffer and is labelled as fallback in the notes.
                    val photoAtMs = recordStartedAt + 2_000L
                    val prePhotoWait = (photoAtMs - System.currentTimeMillis()).coerceAtLeast(0L)
                    if (prePhotoWait > 0L) delay(prePhotoWait)

                    SaveProgress.set(-1f)
                    val photoResult = cameraController.capturePhoto()
                    photoResult.onSuccess {
                        SaveProgress.set(null)
                        _statusMessage.value = "FOTO LIVE TERSIMPAN"
                    }.onFailure { err ->
                        SaveProgress.set(null)
                        _statusMessage.value = "GAGAL SIMPAN: ${err.message ?: err.javaClass.simpleName}"
                    }

                    // If still capture already consumed the selected duration,
                    // stop immediately; otherwise wait only for the remainder.
                    val remainingMs = (stopAt - System.currentTimeMillis()).coerceAtLeast(0L)
                    if (remainingMs > 0L) kotlinx.coroutines.delay(remainingMs)
                } finally {
                    // Stop even when still capture throws or the coroutine is cancelled.
                    cameraController.stopVideoRecording()
                    LiveNaming.base = null
                    liveCaptureInProgress = false
                }
                return@launch
            }

            SaveProgress.set(-1f)
            cameraController.capturePhoto()
                .onSuccess {
                    SaveProgress.set(null)
                    _statusMessage.value = "TERSIMPAN"
                }
                .onFailure { err ->
                    SaveProgress.set(null)
                    _statusMessage.value = "GAGAL SIMPAN: ${err.message ?: err.javaClass.simpleName}"
                }
        }
    }

    fun toggleVideoIfVideoMode(mode: CameraMode) {
        if (mode == CameraMode.VIDEO || mode == CameraMode.CINEMATIC) {
            cameraController.toggleVideoRecording()
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    override fun onCleared() {
        stopSensors()
        cameraController.release()
        super.onCleared()
    }
}
