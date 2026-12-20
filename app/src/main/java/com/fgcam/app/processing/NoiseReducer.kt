package com.fgcam.app.processing

import android.graphics.Bitmap
import android.os.Trace
import com.fgcam.app.domain.model.NoiseLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import timber.log.Timber
import kotlin.math.exp

class NoiseReducer(private val bitmapPool: BitmapPool) {

    suspend fun apply(source: Bitmap, level: NoiseLevel): Bitmap = withContext(Dispatchers.Default) {
        Trace.beginSection("NoiseReducer.apply")
        try {
            if (level == NoiseLevel.OFF) return@withContext source
            NativeProcessor.denoise(
                source,
                when (level) {
                    NoiseLevel.LOW -> 25f
                    NoiseLevel.MEDIUM -> 50f
                    else -> 75f
                }
            )?.let { return@withContext it }
            OpenCvEnhancer.denoise(source, level)?.let { return@withContext it }
            val w = source.width
            val h = source.height
            if (w < 3 || h < 3) return@withContext source

            val srcPixels = IntArray(w * h)
            source.getPixels(srcPixels, 0, w, 0, 0, w, h)
            val dstPixels = IntArray(w * h)

            val spatialSigma = when (level) {
                NoiseLevel.OFF -> 0.0
                NoiseLevel.LOW -> 1.2
                NoiseLevel.MEDIUM -> 2.0
                NoiseLevel.HIGH -> 3.0
            }
            val rangeSigma = when (level) {
                NoiseLevel.OFF -> 1.0
                NoiseLevel.LOW -> 22.0
                NoiseLevel.MEDIUM -> 35.0
                NoiseLevel.HIGH -> 52.0
            }

            val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(2)
            val rowsPerChunk = ((h - 2) + cores - 1) / cores

            val jobs = (0 until cores).map { idx ->
                async {
                    val startY = 1 + idx * rowsPerChunk
                    val endY = (startY + rowsPerChunk).coerceAtMost(h - 1)
                    if (startY >= endY) return@async

                    for (y in startY until endY) {
                        for (x in 1 until w - 1) {
                            val center = srcPixels[y * w + x]
                            val a = (center ushr 24) and 0xFF
                            val cr = (center ushr 16) and 0xFF
                            val cg = (center ushr 8) and 0xFF
                            val cb = center and 0xFF

                            var sumR = 0.0
                            var sumG = 0.0
                            var sumB = 0.0
                            var weightSum = 0.0

                            for (dy in -1..1) {
                                for (dx in -1..1) {
                                    val neighbor = srcPixels[(y + dy) * w + (x + dx)]
                                    val nr = (neighbor ushr 16) and 0xFF
                                    val ng = (neighbor ushr 8) and 0xFF
                                    val nb = neighbor and 0xFF

                                    val distSq = (dx * dx + dy * dy).toDouble()
                                    val colorDiffSq = ((nr - cr) * (nr - cr) +
                                        (ng - cg) * (ng - cg) +
                                        (nb - cb) * (nb - cb)).toDouble() / 3.0

                                    val weight = exp(
                                        -distSq / (2.0 * spatialSigma * spatialSigma) -
                                            colorDiffSq / (2.0 * rangeSigma * rangeSigma)
                                    )
                                    sumR += nr * weight
                                    sumG += ng * weight
                                    sumB += nb * weight
                                    weightSum += weight
                                }
                            }

                            val outR = (sumR / weightSum).toInt().coerceIn(0, 255)
                            val outG = (sumG / weightSum).toInt().coerceIn(0, 255)
                            val outB = (sumB / weightSum).toInt().coerceIn(0, 255)
                            dstPixels[y * w + x] = (a shl 24) or (outR shl 16) or (outG shl 8) or outB
                        }
                    }
                }
            }
            jobs.awaitAll()

            for (x in 0 until w) {
                dstPixels[x] = srcPixels[x]
                dstPixels[(h - 1) * w + x] = srcPixels[(h - 1) * w + x]
            }
            for (y in 0 until h) {
                dstPixels[y * w] = srcPixels[y * w]
                dstPixels[y * w + (w - 1)] = srcPixels[y * w + (w - 1)]
            }

            val out = bitmapPool.acquire(w, h, Bitmap.Config.ARGB_8888)
            out.setPixels(dstPixels, 0, w, 0, 0, w, h)
            Timber.v("NoiseReducer applied level=%s on %dx%d", level, w, h)
            out
        } finally {
            Trace.endSection()
        }
    }

    suspend fun mergeMultiFrame(frames: List<Bitmap>): Bitmap = withContext(Dispatchers.Default) {
        require(frames.isNotEmpty()) { "Frames must not be empty" }
        val base = frames.first()
        val w = base.width
        val h = base.height
        val count = frames.size

        val allPixels = frames.map { bmp ->
            IntArray(w * h).also { bmp.getPixels(it, 0, w, 0, 0, w, h) }
        }
        val merged = IntArray(w * h)
        for (i in 0 until w * h) {
            var accR = 0
            var accG = 0
            var accB = 0
            for (f in 0 until count) {
                val p = allPixels[f][i]
                accR += (p ushr 16) and 0xFF
                accG += (p ushr 8) and 0xFF
                accB += p and 0xFF
            }
            val r = (accR / count).coerceIn(0, 255)
            val g = (accG / count).coerceIn(0, 255)
            val b = (accB / count).coerceIn(0, 255)
            merged[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }

        val out = bitmapPool.acquire(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(merged, 0, w, 0, 0, w, h)
        out
    }
}
