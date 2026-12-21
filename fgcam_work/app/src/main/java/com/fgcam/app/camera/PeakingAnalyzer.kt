package com.fgcam.app.camera

import android.os.Trace
import androidx.camera.core.ImageProxy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/** Titik tepi tajam dalam koordinat layar ternormalisasi (0..1), berpasangan x,y. */
class PeakingMask(val points: FloatArray) {
    companion object {
        val EMPTY = PeakingMask(FloatArray(0))
    }
}

/**
 * Mendeteksi tepi tajam dari kanal luma (Sobel) per sel 8x8 piksel.
 * Ambang dihitung dari data: hanya sel dengan tepi paling tajam (sekitar 4%)
 * yang ditandai, sehingga noise tidak ikut berwarna.
 */
class PeakingAnalyzer {

    private val _mask = MutableStateFlow(PeakingMask.EMPTY)
    val mask: StateFlow<PeakingMask> = _mask.asStateFlow()

    private var luma = ByteArray(0)
    private var cellMag = IntArray(0)
    private val hist = IntArray(256)
    private val points = FloatArray(MAX_POINTS * 2)

    fun process(image: ImageProxy) {
        Trace.beginSection("PeakingAnalyzer.process")
        try {
            val plane = image.planes.firstOrNull() ?: return
            val buf = plane.buffer
            val w = image.width
            val h = image.height
            if (w < 16 || h < 16) return

            val rowStride = plane.rowStride
            if (luma.size != w * h) luma = ByteArray(w * h)
            for (y in 0 until h) {
                val base = y * rowStride
                val row = y * w
                for (x in 0 until w) {
                    val idx = base + x
                    luma[row + x] = if (idx < buf.limit()) buf.get(idx) else 0
                }
            }

            val gw = w / CELL
            val gh = h / CELL
            if (cellMag.size != gw * gh) cellMag = IntArray(gw * gh)
            cellMag.fill(0)
            hist.fill(0)

            // Pass 1: kekuatan tepi terbesar per sel, sekaligus histogram
            var total = 0
            for (cy in 1 until gh - 1) {
                for (cx in 1 until gw - 1) {
                    val best = cellStrength(cx, cy, w, h)
                    cellMag[cy * gw + cx] = best
                    hist[(best / 8).coerceAtMost(255)]++
                    total++
                }
            }
            if (total == 0) {
                _mask.value = PeakingMask.EMPTY
                return
            }

            // Ambang: ambil sekitar TOP_FRACTION sel terkuat
            val target = maxOf(1, (total * TOP_FRACTION).toInt())
            var acc = 0
            var thrBin = 255
            for (b in 255 downTo 0) {
                acc += hist[b]
                if (acc >= target) {
                    thrBin = b
                    break
                }
            }
            val threshold = maxOf(MIN_THRESHOLD, thrBin * 8)

            // Pass 2: kumpulkan titik di atas ambang
            val rotation = image.imageInfo.rotationDegrees
            var count = 0
            for (cy in 1 until gh - 1) {
                for (cx in 1 until gw - 1) {
                    if (cellMag[cy * gw + cx] < threshold) continue
                    if (count >= MAX_POINTS) break
                    val nx = (cx * CELL + CELL / 2f) / w
                    val ny = (cy * CELL + CELL / 2f) / h
                    val (dx, dy) = mapToDisplay(nx, ny, rotation)
                    points[count * 2] = dx
                    points[count * 2 + 1] = dy
                    count++
                }
            }

            _mask.value = if (count == 0) PeakingMask.EMPTY else PeakingMask(points.copyOf(count * 2))
        } finally {
            Trace.endSection()
        }
    }

    private fun cellStrength(cx: Int, cy: Int, w: Int, h: Int): Int {
        var best = 0
        val x0 = cx * CELL
        val y0 = cy * CELL
        for (y in y0 until y0 + CELL) {
            for (x in x0 until x0 + CELL) {
                if (x < 1 || y < 1 || x >= w - 1 || y >= h - 1) continue
                val gx = -px(x - 1, y - 1, w) + px(x + 1, y - 1, w) -
                    2 * px(x - 1, y, w) + 2 * px(x + 1, y, w) -
                    px(x - 1, y + 1, w) + px(x + 1, y + 1, w)
                val gy = -px(x - 1, y - 1, w) - 2 * px(x, y - 1, w) - px(x + 1, y - 1, w) +
                    px(x - 1, y + 1, w) + 2 * px(x, y + 1, w) + px(x + 1, y + 1, w)
                val mag = abs(gx) + abs(gy)
                if (mag > best) best = mag
            }
        }
        return best
    }

    private fun px(x: Int, y: Int, w: Int): Int = luma[y * w + x].toInt() and 0xFF

    private fun mapToDisplay(nx: Float, ny: Float, rotation: Int): Pair<Float, Float> = when (rotation) {
        90 -> Pair(1f - ny, nx)
        180 -> Pair(1f - nx, 1f - ny)
        270 -> Pair(ny, 1f - nx)
        else -> Pair(nx, ny)
    }

    companion object {
        private const val CELL = 8
        private const val TOP_FRACTION = 0.04
        private const val MIN_THRESHOLD = 200
        private const val MAX_POINTS = 1500
    }
}
