package com.fgcam.app.processing

import android.graphics.Bitmap
import android.os.Trace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import kotlin.math.exp

class HdrMerger(private val bitmapPool: BitmapPool) {

    suspend fun mergeBracketFrames(frames: List<Bitmap>): Bitmap = withContext(Dispatchers.Default) {
        Trace.beginSection("HdrMerger.mergeBracketFrames")
        try {
            require(frames.isNotEmpty()) { "At least one frame is required for HDR merge" }
            if (frames.size == 1) return@withContext frames.first()

            val base = frames.first()
            val w = base.width
            val h = base.height
            val n = frames.size

            val framePixels = frames.map { bmp ->
                val scaled = if (bmp.width != w || bmp.height != h) {
                    Bitmap.createScaledBitmap(bmp, w, h, true)
                } else {
                    bmp
                }
                IntArray(w * h).also { scaled.getPixels(it, 0, w, 0, 0, w, h) }.also {
                    if (scaled !== bmp) scaled.recycle()
                }
            }

            val outPixels = IntArray(w * h)
            val sigma = 0.22f

            for (i in 0 until w * h) {
                var wSum = 0.0
                var rAcc = 0.0
                var gAcc = 0.0
                var bAcc = 0.0

                for (f in 0 until n) {
                    val p = framePixels[f][i]
                    val r = ((p ushr 16) and 0xFF) / 255f
                    val g = ((p ushr 8) and 0xFF) / 255f
                    val b = (p and 0xFF) / 255f

                    val rWeight = exp(-((r - 0.5f) * (r - 0.5f)) / (2.0 * sigma * sigma)) + 1e-4
                    val gWeight = exp(-((g - 0.5f) * (g - 0.5f)) / (2.0 * sigma * sigma)) + 1e-4
                    val bWeight = exp(-((b - 0.5f) * (b - 0.5f)) / (2.0 * sigma * sigma)) + 1e-4
                    val weight = (rWeight + gWeight + bWeight) / 3.0

                    rAcc += r * weight
                    gAcc += g * weight
                    bAcc += b * weight
                    wSum += weight
                }

                val finalR = ((rAcc / wSum) * 255f).toInt().coerceIn(0, 255)
                val finalG = ((gAcc / wSum) * 255f).toInt().coerceIn(0, 255)
                val finalB = ((bAcc / wSum) * 255f).toInt().coerceIn(0, 255)
                outPixels[i] = (0xFF shl 24) or (finalR shl 16) or (finalG shl 8) or finalB
            }

            val out = bitmapPool.acquire(w, h, Bitmap.Config.ARGB_8888)
            out.setPixels(outPixels, 0, w, 0, 0, w, h)
            Timber.d("HdrMerger fused %d frames into %dx%d", n, w, h)
            out
        } finally {
            Trace.endSection()
        }
    }

    suspend fun toneMapSingleFrame(source: Bitmap): Bitmap = withContext(Dispatchers.Default) {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        val outPixels = IntArray(w * h)

        for (i in pixels.indices) {
            val p = pixels[i]
            val a = (p ushr 24) and 0xFF
            val r = (((p ushr 16) and 0xFF) / 255f)
            val g = (((p ushr 8) and 0xFF) / 255f)
            val b = ((p and 0xFF) / 255f)

            val nr = ((r / (1f + 0.35f * r)) * 1.15f).coerceIn(0f, 1f)
            val ng = ((g / (1f + 0.35f * g)) * 1.15f).coerceIn(0f, 1f)
            val nb = ((b / (1f + 0.35f * b)) * 1.15f).coerceIn(0f, 1f)

            outPixels[i] = (a shl 24) or
                ((nr * 255f).toInt() shl 16) or
                ((ng * 255f).toInt() shl 8) or
                (nb * 255f).toInt()
        }

        val out = bitmapPool.acquire(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(outPixels, 0, w, 0, 0, w, h)
        out
    }
}
