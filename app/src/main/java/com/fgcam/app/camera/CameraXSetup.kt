package com.fgcam.app.camera

import android.content.Context
import android.hardware.camera2.CaptureRequest
import android.os.Build
import android.util.Range
import android.util.Size
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.AspectRatio
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.extensions.ExtensionMode
import androidx.camera.extensions.ExtensionsManager
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.Quality
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.VideoCapture
import androidx.core.content.ContextCompat
import com.fgcam.app.domain.model.AspectRatioMode
import com.fgcam.app.domain.model.CameraMode
import com.fgcam.app.domain.model.CameraSettings
import com.fgcam.app.domain.model.DeviceTier
import kotlinx.coroutines.guava.await
import timber.log.Timber
import java.util.concurrent.Executor

class CameraXSetup(private val context: Context) {

    suspend fun getCameraProvider(): ProcessCameraProvider {
        return ProcessCameraProvider.getInstance(context).await()
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun buildPreview(settings: CameraSettings, deviceTier: DeviceTier): Preview {
        val builder = Preview.Builder()
        val ext = Camera2Interop.Extender(builder)

        val targetResolution = when {
            deviceTier == DeviceTier.LOW_RAM || settings.thermalThrottled -> Size(1280, 720)
            settings.aspectRatio == AspectRatioMode.RATIO_4_3 -> Size(1440, 1080)
            else -> Size(1920, 1080)
        }
        builder.setTargetResolution(targetResolution)

        val fps = when (settings.mode) {
            CameraMode.CINEMATIC -> 24
            CameraMode.VIDEO -> settings.videoFps
            else -> if (settings.liveEnabled || settings.mode == CameraMode.LIVE_PHOTO) 30 else null
        }
        if (fps != null) {
            ext.setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, Range(fps, fps))
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && settings.eisEnabled) {
            ext.setCaptureRequestOption(
                CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON
            )
        }
        if (settings.oisEnabled) {
            ext.setCaptureRequestOption(
                CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,
                CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON
            )
        }

        if (settings.mode == CameraMode.PRO) {
            ext.setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
            ext.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, settings.proIso)
            ext.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, settings.proShutterNs)
            ext.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
            ext.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, settings.proFocusDistance)
        }

        return builder.build()
    }

    fun buildImageCapture(settings: CameraSettings): ImageCapture {
        val ratio = when (settings.aspectRatio) {
            AspectRatioMode.RATIO_16_9, AspectRatioMode.RATIO_CINEMA -> AspectRatio.RATIO_16_9
            AspectRatioMode.RATIO_4_3 -> AspectRatio.RATIO_4_3
        }
        val chosen = settings.photoSize.split("x").takeIf { it.size == 2 }
            ?.let { parts -> parts[0].toIntOrNull()?.let { w -> parts[1].toIntOrNull()?.let { h -> Size(w, h) } } }
        val captureMode = when (settings.mode) {
            CameraMode.NIGHT -> ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
            else -> ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
        }
        val builder = ImageCapture.Builder().setCaptureMode(captureMode)
        // CameraX tidak mengizinkan target rasio dan target resolusi bersamaan.
        if (chosen != null) builder.setTargetResolution(chosen) else builder.setTargetAspectRatio(ratio)
        return builder.build()
    }

    fun buildImageAnalysis(analyzer: ImageAnalysis.Analyzer, executor: Executor): ImageAnalysis {
        return ImageAnalysis.Builder()
            .setTargetResolution(Size(640, 480))
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also { it.setAnalyzer(executor, analyzer) }
    }

    fun buildVideoCapture(settings: CameraSettings): VideoCapture<Recorder> {
        val effectiveBitrate = if (settings.thermalThrottled) {
            settings.videoBitrate.bytesPerSecond / 2
        } else {
            settings.videoBitrate.bytesPerSecond
        }
        // CameraX memilih kualitas terdekat yang didukung jika resolusi pilihan tidak tersedia.
        val quality = when (settings.videoResolution) {
            com.fgcam.app.domain.model.VideoResolution.HD_720 -> Quality.HD
            com.fgcam.app.domain.model.VideoResolution.FHD_1080 -> Quality.FHD
            com.fgcam.app.domain.model.VideoResolution.UHD_4K -> Quality.UHD
        }
        val recorder = Recorder.Builder()
            .setQualitySelector(
                QualitySelector.from(
                    quality,
                    FallbackStrategy.lowerQualityOrHigherThan(quality)
                )
            )
            .setTargetVideoEncodingBitRate(effectiveBitrate)
            .build()

        // Stabilization options must be attached to the VideoCapture use case too.
        // Applying them only to Preview can make the preview look stable while the
        // encoded MP4 remains shaky. Camera2Interop forwards the requests to the
        // capture session; the camera may ignore unsupported combinations.
        val videoBuilder = VideoCapture.Builder<Recorder>(recorder)
        val videoInterop = Camera2Interop.Extender(videoBuilder)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && settings.eisEnabled) {
            videoInterop.setCaptureRequestOption(
                CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON
            )
        }
        if (settings.oisEnabled) {
            videoInterop.setCaptureRequestOption(
                CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,
                CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON
            )
        }
        val fps = settings.videoFps.coerceIn(24, 60)
        videoInterop.setCaptureRequestOption(
            CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,
            Range(fps, fps)
        )
        return videoBuilder.build()
    }

    suspend fun resolveCameraSelector(
        provider: ProcessCameraProvider,
        lensFacing: Int,
        settings: CameraSettings
    ): CameraSelector {
        val baseSelector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
        val extensionsManager = runCatching {
            ExtensionsManager.getInstanceAsync(context, provider).await()
        }.getOrNull() ?: return baseSelector

        val desiredMode = when {
            (settings.aiBokehEnabled || settings.mode == CameraMode.PORTRAIT) &&
                extensionsManager.isExtensionAvailable(baseSelector, ExtensionMode.BOKEH) ->
                ExtensionMode.BOKEH
            settings.hdrUltraEnabled &&
                extensionsManager.isExtensionAvailable(baseSelector, ExtensionMode.HDR) ->
                ExtensionMode.HDR
            settings.mode == CameraMode.NIGHT &&
                extensionsManager.isExtensionAvailable(baseSelector, ExtensionMode.NIGHT) ->
                ExtensionMode.NIGHT
            else -> null
        }

        return if (desiredMode != null) {
            Timber.d("Using CameraX extension mode=%d", desiredMode)
            extensionsManager.getExtensionEnabledCameraSelector(baseSelector, desiredMode)
        } else {
            baseSelector
        }
    }

    fun mainExecutor(): Executor = ContextCompat.getMainExecutor(context)
}
