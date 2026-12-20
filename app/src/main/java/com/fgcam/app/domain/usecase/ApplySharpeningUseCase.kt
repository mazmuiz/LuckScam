package com.fgcam.app.domain.usecase

import android.graphics.Bitmap
import com.fgcam.app.domain.model.DeviceTier
import com.fgcam.app.processing.AdaptiveSharpening

class ApplySharpeningUseCase(private val adaptiveSharpening: AdaptiveSharpening) {
    suspend operator fun invoke(
        bitmap: Bitmap,
        amount: Float,
        tier: DeviceTier,
        isPreview: Boolean = false
    ): Bitmap = adaptiveSharpening.apply(bitmap, amount, tier, isPreview)
}
