package com.fgcam.app.domain.usecase

import android.graphics.Bitmap
import com.fgcam.app.domain.model.NoiseLevel
import com.fgcam.app.processing.NoiseReducer

class ApplyNoiseReductionUseCase(private val noiseReducer: NoiseReducer) {
    suspend operator fun invoke(bitmap: Bitmap, level: NoiseLevel): Bitmap =
        noiseReducer.apply(bitmap, level)

    suspend fun mergeFrames(frames: List<Bitmap>): Bitmap =
        noiseReducer.mergeMultiFrame(frames)
}
