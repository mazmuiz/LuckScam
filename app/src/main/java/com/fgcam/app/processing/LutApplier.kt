package com.fgcam.app.processing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import android.os.Build
import android.os.Trace
import com.fgcam.app.domain.model.DeviceTier
import com.fgcam.app.domain.model.Lut
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import timber.log.Timber

class LutApplier(
    private val context: Context,
    private val bitmapPool: BitmapPool
) {
    private val lutShaderSource: String by lazy {
        context.assets.open("shader/lut_3d.agsl")
            .bufferedReader()
            .use { it.readText() }
    }

    suspend fun apply(
        source: Bitmap,
        lut: Lut,
        intensity: Float,
        deviceTier: DeviceTier
    ): Bitmap = withContext(Dispatchers.Default) {
        Trace.beginSection("LutApplier.apply")
        try {
            val strength = intensity.coerceIn(0f, 1f)
            if (strength <= 0.01f) return@withContext source

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                deviceTier == DeviceTier.HIGH_END
            ) {
                val gpuOut = runCatching { applyGpuShader(source, lut, strength) }.getOrNull()
                if (gpuOut != null) return@withContext gpuOut
            }

            applyTrilinearCpu(source, lut, strength)
        } finally {
            Trace.endSection()
        }
    }

    @Suppress("UNUSED_PARAMETER")
    private fun applyGpuShader(source: Bitmap, lut: Lut, strength: Float): Bitmap? {
        // Shader lut_3d.agsl tidak membaca data LUT, jadi tidak dipakai.
        // Trilinear CPU di bawah adalah jalur yang benar.
        return null
    }

    private suspend fun applyTrilinearCpu(source: Bitmap, lut: Lut, strength: Float): Bitmap =
        withContext(Dispatchers.Default) {
            val w = source.width
            val h = source.height
            val size = lut.cubeSize
            val data = lut.data
            if (size < 2 || data.size < size * size * size * 3) return@withContext source

            val srcPixels = IntArray(w * h)
            source.getPixels(srcPixels, 0, w, 0, 0, w, h)
            val dstPixels = IntArray(w * h)

            val maxIdx = (size - 1).toFloat()
            val cores = Runtime.getRuntime().availableProcessors().coerceIn(1, 2)
            val rowsPerChunk = (h + cores - 1) / cores

            val jobs = (0 until cores).map { idx ->
                async {
                    val yStart = idx * rowsPerChunk
                    val yEnd = (yStart + rowsPerChunk).coerceAtMost(h)
                    for (y in yStart until yEnd) {
                        val rowOffset = y * w
                        for (x in 0 until w) {
                            val p = srcPixels[rowOffset + x]
                            val a = (p ushr 24) and 0xFF
                            val rNorm = (((p ushr 16) and 0xFF) / 255f).coerceIn(0f, 1f)
                            val gNorm = (((p ushr 8) and 0xFF) / 255f).coerceIn(0f, 1f)
                            val bNorm = ((p and 0xFF) / 255f).coerceIn(0f, 1f)

                            val rx = rNorm * maxIdx
                            val gx = gNorm * maxIdx
                            val bx = bNorm * maxIdx

                            val r0 = rx.toInt().coerceIn(0, size - 2)
                            val g0 = gx.toInt().coerceIn(0, size - 2)
                            val b0 = bx.toInt().coerceIn(0, size - 2)

                            val fr = rx - r0
                            val fg = gx - g0
                            val fb = bx - b0

                            // Hitung indeks sekali. Hindari 8 FloatArray per piksel yang
                            // sebelumnya menghasilkan ratusan ribu objek sementara.
                            val i000 = lutIndex(size, r0, g0, b0)
                            val i100 = lutIndex(size, r0 + 1, g0, b0)
                            val i010 = lutIndex(size, r0, g0 + 1, b0)
                            val i110 = lutIndex(size, r0 + 1, g0 + 1, b0)
                            val i001 = lutIndex(size, r0, g0, b0 + 1)
                            val i101 = lutIndex(size, r0 + 1, g0, b0 + 1)
                            val i011 = lutIndex(size, r0, g0 + 1, b0 + 1)
                            val i111 = lutIndex(size, r0 + 1, g0 + 1, b0 + 1)

                            val gradedR = trilinearChannel(
                                data[i000], data[i100], data[i010], data[i110],
                                data[i001], data[i101], data[i011], data[i111], fr, fg, fb
                            )
                            val gradedG = trilinearChannel(
                                data[i000 + 1], data[i100 + 1], data[i010 + 1], data[i110 + 1],
                                data[i001 + 1], data[i101 + 1], data[i011 + 1], data[i111 + 1], fr, fg, fb
                            )
                            val gradedB = trilinearChannel(
                                data[i000 + 2], data[i100 + 2], data[i010 + 2], data[i110 + 2],
                                data[i001 + 2], data[i101 + 2], data[i011 + 2], data[i111 + 2], fr, fg, fb
                            )

                            val finalR = (((rNorm * (1f - strength)) + (gradedR * strength)) * 255f)
                                .toInt().coerceIn(0, 255)
                            val finalG = (((gNorm * (1f - strength)) + (gradedG * strength)) * 255f)
                                .toInt().coerceIn(0, 255)
                            val finalB = (((bNorm * (1f - strength)) + (gradedB * strength)) * 255f)
                                .toInt().coerceIn(0, 255)

                            dstPixels[rowOffset + x] =
                                (a shl 24) or (finalR shl 16) or (finalG shl 8) or finalB
                        }
                    }
                }
            }
            jobs.awaitAll()

            val out = bitmapPool.acquire(w, h, Bitmap.Config.ARGB_8888)
            out.setPixels(dstPixels, 0, w, 0, 0, w, h)
            Timber.v("LutApplier applied '%s' strength=%.2f", lut.name, strength)
            out
        }

    private fun lutIndex(size: Int, r: Int, g: Int, b: Int): Int =
        ((b * size * size) + (g * size) + r) * 3

    private fun trilinearChannel(
        c000: Float, c100: Float, c010: Float, c110: Float,
        c001: Float, c101: Float, c011: Float, c111: Float,
        fr: Float, fg: Float, fb: Float
    ): Float {
        val c00 = c000 * (1f - fr) + c100 * fr
        val c10 = c010 * (1f - fr) + c110 * fr
        val c01 = c001 * (1f - fr) + c101 * fr
        val c11 = c011 * (1f - fr) + c111 * fr

        val c0 = c00 * (1f - fg) + c10 * fg
        val c1 = c01 * (1f - fg) + c11 * fg

        return c0 * (1f - fb) + c1 * fb
    }
}
