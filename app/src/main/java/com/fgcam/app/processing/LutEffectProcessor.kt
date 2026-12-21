package com.fgcam.app.processing

import android.graphics.Bitmap
import com.fgcam.app.domain.model.DeviceTier
import com.fgcam.app.domain.model.Lut

/**
 * Shared LUT entry point for final still-image rendering.
 * Preview/video must call the same LUT math from their own frame pipelines;
 * this class alone does not attach a GPU effect to CameraX Preview/VideoCapture.
 */
class LutEffectProcessor(private val applier: LutApplier) {
    suspend fun renderStill(
        source: Bitmap,
        lut: Lut?,
        intensity: Float,
        deviceTier: DeviceTier
    ): Bitmap {
        if (lut == null || intensity <= 0f) return source
        return applier.apply(source, lut, intensity.coerceIn(0f, 1f), deviceTier)
    }

    fun metadata(jpeg: ByteArray, lut: Lut?, intensity: Float): ByteArray =
        JpegLutXmp.inject(jpeg, lut?.name, intensity)
}
