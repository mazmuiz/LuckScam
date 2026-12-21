package com.fgcam.app.camera

import android.os.Trace
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ZebraClippingStats(
    val overExposurePercent: Float = 0f,
    val underExposurePercent: Float = 0f,
    val histogramBins: FloatArray = FloatArray(32)
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as ZebraClippingStats
        return overExposurePercent == other.overExposurePercent &&
            underExposurePercent == other.underExposurePercent
    }

    override fun hashCode(): Int = overExposurePercent.hashCode() * 31 + underExposurePercent.hashCode()
}

class ZebraAnalyzer(
    private val isEnabledProvider: () -> Boolean
) {

    private val _stats = MutableStateFlow(ZebraClippingStats())
    val stats: StateFlow<ZebraClippingStats> = _stats.asStateFlow()

    fun process(image: ImageProxy) {
        Trace.beginSection("ZebraAnalyzer.process")
        try {
            if (!isEnabledProvider()) return

            val yPlane = image.planes.firstOrNull() ?: return
            val buffer = yPlane.buffer
            val rowStride = yPlane.rowStride
            val pixelStride = yPlane.pixelStride
            val w = image.width
            val h = image.height

            val bins = IntArray(32)
            var overCount = 0
            var underCount = 0
            var sampled = 0

            var y = 0
            while (y < h) {
                val rowPos = y * rowStride
                var x = 0
                while (x < w) {
                    val idx = rowPos + x * pixelStride
                    if (idx >= 0 && idx < buffer.capacity()) {
                        val lum = buffer.get(idx).toInt() and 0xFF
                        val binIndex = ((lum * 31) / 255).coerceIn(0, 31)
                        bins[binIndex]++
                        if (lum >= 242) overCount++
                        if (lum <= 13) underCount++
                        sampled++
                    }
                    x += 2
                }
                y += 2
            }

            if (sampled > 0) {
                val maxBin = bins.maxOrNull()?.coerceAtLeast(1)?.toFloat() ?: 1f
                val normBins = FloatArray(32) { i -> bins[i] / maxBin }
                _stats.value = ZebraClippingStats(
                    overExposurePercent = (overCount * 100f) / sampled,
                    underExposurePercent = (underCount * 100f) / sampled,
                    histogramBins = normBins
                )
            }
        } finally {
            Trace.endSection()
        }
    }
}
