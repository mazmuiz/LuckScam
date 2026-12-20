package com.fgcam.app.camera

import com.fgcam.app.processing.LutApplier

import com.fgcam.app.processing.BitmapPool

import android.graphics.Bitmap

import kotlin.math.roundToInt

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.os.Trace
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.MeteringPointFactory
import androidx.camera.core.UseCase
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.Recorder
import androidx.camera.video.VideoCapture
import androidx.camera.view.PreviewView
import androidx.lifecycle.LifecycleOwner
import com.fgcam.app.domain.model.CameraMode
import com.fgcam.app.domain.model.CameraSettings
import com.fgcam.app.domain.model.DeviceTier
import com.fgcam.app.domain.model.FlashMode
import com.fgcam.app.domain.model.Lut
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber
import java.util.concurrent.Executors

class CameraController(
    private val context: Context,
    private val cameraXSetup: CameraXSetup,
    private val photoCaptureManager: PhotoCaptureManager,
    private val videoRecorder: VideoRecorder,
    private val capabilityChecker: CapabilityChecker,
    private val eisIndicatorController: EisIndicatorController,
    val focusController: FocusController,
    val zebraAnalyzer: ZebraAnalyzer
) {
    private val analysisExecutor = Executors.newSingleThreadExecutor()

    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var lastBindKey: String? = null

    val peakingAnalyzer = PeakingAnalyzer()
    private val lutPreview by lazy {
        LutPreviewAnalyzer(LutApplier(context.applicationContext, BitmapPool()))
    }
    val lutPreviewFrame: StateFlow<Bitmap?> get() = lutPreview.frame
    private val analysisHub by lazy {
        FrameAnalysisHub(
            zebraAnalyzer,
            peakingAnalyzer,
            { currentSettings.zebraEnabled },
            { currentSettings.peakingEnabled },
            lutPreview,
            {
                lutPreview.lut = currentLut.takeIf { currentSettings.lutEnabled }
                lutPreview.intensity = currentSettings.lutIntensity
                currentSettings.lutEnabled && !videoRecorder.isRecording.value
            }
        )
    }
    private var imageCapture: ImageCapture? = null
    private var videoCapture: VideoCapture<Recorder>? = null

    private var currentLensFacing = CameraCharacteristics.LENS_FACING_BACK
    private var currentSettings = CameraSettings()
    private var currentTier = DeviceTier.STANDARD
    private var currentLut: Lut? = null

    private val _cameraReady = MutableStateFlow(false)
    val cameraReady: StateFlow<Boolean> = _cameraReady.asStateFlow()

    val isRecording: StateFlow<Boolean> = videoRecorder.isRecording
    val recordStartMs: StateFlow<Long> = videoRecorder.recordStartMs
    val isPaused: StateFlow<Boolean> = videoRecorder.isPaused

    fun toggleVideoPause() = videoRecorder.togglePause()

    fun liveSettings(): Pair<Boolean, Int> =
        (currentSettings.liveEnabled || currentSettings.mode == CameraMode.LIVE_PHOTO) to currentSettings.liveSeconds
    val lastSavedMediaUri: StateFlow<String?> = videoRecorder.lastSavedUri

    /**
     * Pengaturan yang benar-benar mengubah pipeline kamera. Jika key ini sama
     * dengan bind sebelumnya, kamera tidak perlu dilepas dan dipasang ulang.
     */
    private fun bindKey(settings: CameraSettings, tier: DeviceTier): String {
        val pipeline = when (settings.mode) {
            CameraMode.VIDEO, CameraMode.CINEMATIC,
            CameraMode.PORTRAIT, CameraMode.NIGHT -> settings.mode.name
            else -> "PHOTO"
        }
        return listOf(
            currentLensFacing,
            tier.name,
            pipeline,
            settings.aspectRatio.name,
            settings.eisEnabled,
            settings.oisEnabled,
            settings.walkingStabilizationEnabled,
            settings.antiShakeEnabled,
            settings.zebraEnabled,
            settings.thermalThrottled,
            settings.hdrUltraEnabled,
            // Bokeh changes the CameraX extension selector, so it must force a rebind.
            settings.aiBokehEnabled,
            settings.peakingEnabled,
            settings.videoFps,
            (settings.liveEnabled || settings.mode == CameraMode.LIVE_PHOTO),
            settings.lutEnabled
        ).joinToString("|")
    }

    suspend fun bindCamera(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        settings: CameraSettings,
        deviceTier: DeviceTier,
        activeLut: Lut?
    ) {
        Trace.beginSection("CameraController.bindCamera")
        try {
            val key = bindKey(settings, deviceTier)
            photoCaptureManager.mirrorFrontCapture = currentLensFacing == CameraCharacteristics.LENS_FACING_FRONT
            if (camera != null && key == lastBindKey) {
                // Hanya pengaturan yang bisa diubah langsung: tanpa unbind/rebind
                currentSettings = settings
                currentTier = deviceTier
                currentLut = activeLut
                imageCapture?.flashMode = when (settings.flashMode) {
                    FlashMode.OFF -> ImageCapture.FLASH_MODE_OFF
                    FlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
                    FlashMode.ON -> ImageCapture.FLASH_MODE_ON
                }
                val zoom = if (settings.walkingStabilizationEnabled) {
                    (settings.zoomRatio * 1.1f).coerceAtLeast(1.1f)
                } else {
                    settings.zoomRatio
                }
                camera?.cameraControl?.setZoomRatio(zoom)
                applyExposure(settings)
                return
            }
            lastBindKey = null
            currentSettings = settings
            currentTier = deviceTier
            currentLut = activeLut

            val report = capabilityChecker.inspect(currentLensFacing)
            eisIndicatorController.updateCapabilities(report.eisSupported, report.oisSupported)
            eisIndicatorController.updateActive(
                eisActive = settings.eisEnabled,
                oisActive = settings.oisEnabled
            )

            val provider = cameraProvider ?: cameraXSetup.getCameraProvider().also {
                cameraProvider = it
            }
            provider.unbindAll()

            val selector = cameraXSetup.resolveCameraSelector(provider, currentLensFacing, settings)
            val preview = cameraXSetup.buildPreview(settings, deviceTier).also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

            val useCases = mutableListOf<UseCase>(preview)
            val videoMode = settings.mode == CameraMode.VIDEO || settings.mode == CameraMode.CINEMATIC
            // LIVE_PHOTO always requires both still capture and a companion video,
            // even when the separate Live Photo toggle is disabled in preferences.
            val livePhotoMode = settings.mode == CameraMode.LIVE_PHOTO || settings.liveEnabled

            if (videoMode) {
                val vid = cameraXSetup.buildVideoCapture(settings)
                videoCapture = vid
                useCases.add(vid)
            } else {
                val cap = cameraXSetup.buildImageCapture(settings)
                cap.flashMode = when (settings.flashMode) {
                    FlashMode.OFF -> ImageCapture.FLASH_MODE_OFF
                    FlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
                    FlashMode.ON -> ImageCapture.FLASH_MODE_ON
                }
                imageCapture = cap
                useCases.add(cap)
                if (livePhotoMode) {
                    // Foto Live: foto tetap diambil, dan video ikut direkam.
                    // Bind kedua use case sekaligus agar shutter tidak mencoba
                    // memulai Recorder yang belum terpasang pada lifecycle kamera.
                    val vid = cameraXSetup.buildVideoCapture(settings)
                    videoCapture = vid
                    useCases.add(vid)
                } else {
                    videoCapture = null
                }
            }

            val analysisUseCase = if (settings.zebraEnabled || settings.peakingEnabled || settings.lutEnabled) {
                cameraXSetup.buildImageAnalysis(analysisHub, analysisExecutor)
            } else {
                null
            }
            analysisUseCase?.let { useCases.add(it) }

            val boundCamera = try {
                provider.bindToLifecycle(lifecycleOwner, selector, *useCases.toTypedArray())
            } catch (e: IllegalArgumentException) {
                // Kombinasi use case terlalu banyak untuk hardware ini: lepas analisis dulu
                Timber.w(e, "Analisis dilepas agar kamera bisa terpasang")
                analysisUseCase?.let { useCases.remove(it) }
                provider.bindToLifecycle(lifecycleOwner, selector, *useCases.toTypedArray())
            }
            camera = boundCamera
            photoCaptureManager.cameraControl = boundCamera.cameraControl
            val effectiveZoom = if (settings.walkingStabilizationEnabled) {
                (settings.zoomRatio * 1.1f).coerceAtLeast(1.1f)
            } else {
                settings.zoomRatio
            }
            boundCamera.cameraControl.setZoomRatio(effectiveZoom)
            applyExposure(settings)
            _cameraReady.value = true
            lastBindKey = key
            Timber.d("Camera bound mode=%s lens=%d", settings.mode, currentLensFacing)
        } finally {
            Trace.endSection()
        }
    }

    fun switchCamera() {
        currentLensFacing = if (currentLensFacing == CameraCharacteristics.LENS_FACING_BACK) {
            CameraCharacteristics.LENS_FACING_FRONT
        } else {
            CameraCharacteristics.LENS_FACING_BACK
        }
    }

    fun setZoom(zoomRatio: Float) {
        val target = if (currentSettings.walkingStabilizationEnabled) {
            (zoomRatio * 1.1f).coerceAtLeast(1.1f)
        } else {
            zoomRatio
        }
        camera?.cameraControl?.setZoomRatio(target)
    }

    fun tapFocus(
        factory: MeteringPointFactory,
        x: Float,
        y: Float,
        normX: Float,
        normY: Float,
        lock: Boolean = false
    ) {
        focusController.triggerTapFocus(camera, factory, x, y, normX, normY, lock)
    }

    suspend fun capturePhoto(): Result<String> {
        val cap = imageCapture ?: return Result.failure(IllegalStateException("ImageCapture belum siap"))
        return photoCaptureManager.captureSingle(
            cap, currentSettings, currentLut, currentTier
        )
    }

    /** Kompensasi EV dalam stop, dikonversi ke indeks sesuai langkah perangkat. */
    private fun applyExposure(settings: CameraSettings) {
        val state = camera?.cameraInfo?.exposureState ?: return
        if (!state.isExposureCompensationSupported) return
        val rational = state.exposureCompensationStep
        if (rational.denominator == 0) return
        val step = rational.numerator.toFloat() / rational.denominator.toFloat()
        if (step <= 0f) return
        val range = state.exposureCompensationRange
        val index = (settings.exposureEv / step).roundToInt().coerceIn(range.lower, range.upper)
        camera?.cameraControl?.setExposureCompensationIndex(index)
    }

    fun isVideoMode(): Boolean =
        currentSettings.mode == CameraMode.VIDEO || currentSettings.mode == CameraMode.CINEMATIC

    fun toggleVideoRecording(): Boolean {
        if (videoRecorder.isRecording.value) {
            videoRecorder.stopRecording()
            return true
        }
        val vid = videoCapture ?: run {
            Timber.e("VideoCapture belum terpasang; bind kamera belum menyiapkan use case video")
            return false
        }
        videoRecorder.startRecording(vid, currentSettings)
        return true
    }

    /** Stop recording without toggling; used by the timed Live Photo workflow. */
    fun stopVideoRecording() {
        videoRecorder.stopRecording()
    }

    /**
     * CameraController disediakan sebagai singleton oleh Hilt. Executor analisis
     * ikut hidup selama singleton hidup; jangan dimatikan saat ViewModel layar
     * kamera dibersihkan (mis. rotasi/pergantian Activity), karena instance ini
     * dapat dipakai lagi dan executor yang sudah shutdown tidak bisa digunakan.
     */
    fun release() {
        cameraProvider?.unbindAll()
        camera = null
        imageCapture = null
        videoCapture = null
        lastBindKey = null
        _cameraReady.value = false
    }
}
