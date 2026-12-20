package com.fgcam.app.processing

import android.graphics.Bitmap
import android.os.Trace
import com.fgcam.app.domain.model.CameraSettings
import com.fgcam.app.domain.model.DeviceTier
import com.fgcam.app.domain.model.Lut
import com.fgcam.app.domain.model.NoiseLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber

class ImageProcessor(
    private val adaptiveSharpening: AdaptiveSharpening,
    private val noiseReducer: NoiseReducer,
    private val lutApplier: LutApplier,
    private val hdrMerger: HdrMerger,
    private val bitmapPool: BitmapPool
) {

    suspend fun processPhoto(
        inputBitmap: Bitmap,
        settings: CameraSettings,
        activeLut: Lut?,
        deviceTier: DeviceTier,
        bracketFrames: List<Bitmap>? = null
    ): Bitmap = withContext(Dispatchers.Default) {
        Trace.beginSection("ImageProcessor.processPhoto")
        var current: Bitmap = inputBitmap
        try {
            if (!bracketFrames.isNullOrEmpty() && bracketFrames.size > 1) {
                val merged = hdrMerger.mergeBracketFrames(bracketFrames)
                if (merged !== current) {
                    bitmapPool.release(current)
                    current = merged
                }
            } else if (settings.hdrUltraEnabled) {
                val tonemapped = hdrMerger.toneMapSingleFrame(current)
                if (tonemapped !== current) {
                    bitmapPool.release(current)
                    current = tonemapped
                }
            }

            if (settings.smoothEnabled && settings.smoothIntensity > 0.01f) {
                val smooth = OpenCvEnhancer.smooth(current, settings.smoothIntensity)
                if (smooth != null && smooth !== current) {
                    bitmapPool.release(current)
                    current = smooth
                }
            }

            if (settings.noiseReduction != NoiseLevel.OFF) {
                val nr = noiseReducer.apply(current, settings.noiseReduction)
                if (nr !== current) {
                    bitmapPool.release(current)
                    current = nr
                }
            }

            val totalSharpness = (settings.sharpeningAmount * 0.7f + settings.cameraSharpness * 0.3f)
                .coerceIn(0f, 1f)
            if (totalSharpness > 0.02f) {
                val sharp = adaptiveSharpening.apply(current, totalSharpness, deviceTier, isPreview = false)
                if (sharp !== current) {
                    bitmapPool.release(current)
                    current = sharp
                }
            }

            if (settings.clarityAmount > 0.01f) {
                val clear = NativeProcessor.clarity(current, settings.clarityAmount)
                if (clear != null && clear !== current) {
                    bitmapPool.release(current)
                    current = clear
                }
            }

            if (kotlin.math.abs(settings.contrastAmount) > 0.01f) {
                val contrasted = NativeProcessor.contrast(current, settings.contrastAmount)
                if (contrasted != null && contrasted !== current) {
                    bitmapPool.release(current)
                    current = contrasted
                }
            }

            if (settings.aiBokehEnabled && DepthBokeh.isAvailable()) {
                val bokeh = DepthBokeh.apply(current, settings.bokehStrength)
                if (bokeh != null && bokeh !== current) {
                    bitmapPool.release(current)
                    current = bokeh
                }
            }

            val effectiveLut = activeLut?.takeIf {
                (settings.lutEnabled || settings.logProfileEnabled || settings.mode.name == "CINEMATIC") &&
                    !settings.thermalThrottled
            }
            if (effectiveLut != null) {
                val intensity = if (settings.thermalThrottled) 0f else settings.lutIntensity
                val graded = lutApplier.apply(current, effectiveLut, intensity, deviceTier)
                if (graded !== current) {
                    bitmapPool.release(current)
                    current = graded
                }
            }

            Timber.d("ImageProcessor finished %dx%d", current.width, current.height)
            current
        } finally {
            Trace.endSection()
        }
    }
}
