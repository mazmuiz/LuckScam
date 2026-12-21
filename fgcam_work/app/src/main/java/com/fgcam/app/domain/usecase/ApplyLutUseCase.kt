package com.fgcam.app.domain.usecase

import android.graphics.Bitmap
import com.fgcam.app.domain.model.DeviceTier
import com.fgcam.app.domain.model.Lut
import com.fgcam.app.processing.LutApplier

class ApplyLutUseCase(private val lutApplier: LutApplier) {
    suspend operator fun invoke(
        bitmap: Bitmap,
        lut: Lut,
        intensity: Float,
        tier: DeviceTier
    ): Bitmap = lutApplier.apply(bitmap, lut, intensity, tier)
}
