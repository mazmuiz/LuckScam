package com.fgcam.app.camera

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy

/** Satu sumber frame untuk zebra dan peaking. Frame ditutup tepat sekali di sini. */
class FrameAnalysisHub(
    private val zebra: ZebraAnalyzer,
    private val peaking: PeakingAnalyzer,
    private val zebraOn: () -> Boolean,
    private val peakingOn: () -> Boolean,
    private val lutPreview: LutPreviewAnalyzer,
    private val lutOn: () -> Boolean
) : ImageAnalysis.Analyzer {

    override fun analyze(image: ImageProxy) {
        try {
            if (zebraOn()) zebra.process(image)
            if (peakingOn()) peaking.process(image)
            if (lutOn()) lutPreview.process(image)
        } finally {
            image.close()
        }
    }
}
