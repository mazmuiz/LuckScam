package com.fgcam.app.domain.usecase

import android.graphics.Bitmap
import com.fgcam.app.processing.HdrMerger

class MergeHdrBracketUseCase(private val hdrMerger: HdrMerger) {
    suspend operator fun invoke(frames: List<Bitmap>): Bitmap =
        hdrMerger.mergeBracketFrames(frames)

    suspend fun toneMapSingle(bitmap: Bitmap): Bitmap =
        hdrMerger.toneMapSingleFrame(bitmap)
}
