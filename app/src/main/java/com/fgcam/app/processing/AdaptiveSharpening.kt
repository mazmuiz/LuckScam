package com.fgcam.app.processing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Shader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import android.os.Build
import android.os.Trace
import com.fgcam.app.domain.model.DeviceTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import timber.log.Timber
import kotlin.math.abs

class AdaptiveSharpening(
    private val context: Context,
    private val bitmapPool: BitmapPool
) {
    private val shaderSource: String by lazy {
        context.assets.open("shader/adaptive_sharpen.agsl")
            .bufferedReader()
            .use { it.readText() }
    }

    suspend fun apply(
        source: Bitmap,
        amount: Float,
        deviceTier: DeviceTier,
        isPreview: Boolean = false
    ): Bitmap = withContext(Dispatchers.Default) {
        Trace.beginSection("AdaptiveSharpening.apply")
        try {
            val clampedAmount = amount.coerceIn(0f, 1f)
            if (clampedAmount <= 0.01f) {
                return@withContext source
            }

            NativeProcessor.sharpen(source, clampedAmount)?.let { return@withContext it }
            OpenCvEnhancer.sharpen(source, clampedAmount)?.let { return@withContext it }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                deviceTier != DeviceTier.LOW_RAM
            ) {
                val gpuResult = runCatching { applyGpuShader(source, clampedAmount) }.getOrNull()
                if (gpuResult != null) {
                    return@withContext gpuResult
                }
            }

            if (deviceTier == DeviceTier.LOW_RAM && isPreview) {
                val halfW = (source.width / 2).coerceAtLeast(1)
                val halfH = (source.height / 2).coerceAtLeast(1)
                val down = Bitmap.createScaledBitmap(source, halfW, halfH, true)
                val sharpenedHalf = applyChunkedLaplacian(down, clampedAmount)
                if (sharpenedHalf !== down) down.recycle()
                val up = Bitmap.createScaledBitmap(sharpenedHalf, source.width, source.height, true)
                if (sharpenedHalf !== up) sharpenedHalf.recycle()
                return@withContext up
            }

            applyChunkedLaplacian(source, clampedAmount)
        } finally {
            Trace.endSection()
        }
    }

    private fun applyGpuShader(source: Bitmap, amount: Float): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val runtimeShader = RuntimeShader(shaderSource)
        runtimeShader.setFloatUniform("resolution", source.width.toFloat(), source.height.toFloat())
        runtimeShader.setFloatUniform("amount", amount)
        val out = bitmapPool.acquire(source.width, source.height, Bitmap.Config.ARGB_8888)
        try {
            runtimeShader.setInputShader(
                "image",
                BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            )
            val paint = Paint().apply { shader = runtimeShader }
            Canvas(out).drawRect(0f, 0f, source.width.toFloat(), source.height.toFloat(), paint)
            return out
        } catch (e: Throwable) {
            bitmapPool.release(out)
            throw e
        }
    }

    private suspend fun applyChunkedLaplacian(source: Bitmap, amount: Float): Bitmap =
        withContext(Dispatchers.Default) {
            val w = source.width
            val h = source.height
            if (w < 3 || h < 3) return@withContext source

            val srcPixels = IntArray(w * h)
            source.getPixels(srcPixels, 0, w, 0, 0, w, h)
            val dstPixels = IntArray(w * h)

            val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(2)
            val rowsPerChunk = ((h - 2) + cores - 1) / cores

            val jobs = (0 until cores).map { chunkIdx ->
                async {
                    val startY = 1 + chunkIdx * rowsPerChunk
                    val endY = (startY + rowsPerChunk).coerceAtMost(h - 1)
                    if (startY >= endY) return@async

                    for (y in startY until endY) {
                        val rowOffset = y * w
                        val upOffset = (y - 1) * w
                        val downOffset = (y + 1) * w

                        for (x in 1 until w - 1) {
                            val c = srcPixels[rowOffset + x]
                            val u = srcPixels[upOffset + x]
                            val d = srcPixels[downOffset + x]
                            val l = srcPixels[rowOffset + x - 1]
                            val r = srcPixels[rowOffset + x + 1]

                            val a = (c ushr 24) and 0xFF
                            val cr = (c ushr 16) and 0xFF
                            val cg = (c ushr 8) and 0xFF
                            val cb = c and 0xFF

                            val lapR = (4 * cr) - (((u ushr 16) and 0xFF) + ((d ushr 16) and 0xFF) +
                                ((l ushr 16) and 0xFF) + ((r ushr 16) and 0xFF))
                            val lapG = (4 * cg) - (((u ushr 8) and 0xFF) + ((d ushr 8) and 0xFF) +
                                ((l ushr 8) and 0xFF) + ((r ushr 8) and 0xFF))
                            val lapB = (4 * cb) - ((u and 0xFF) + (d and 0xFF) + (l and 0xFF) + (r and 0xFF))

                            val edgeMag = ((abs(lapR) + abs(lapG) + abs(lapB)) / 3f / 255f).coerceIn(0f, 1f)
                            val deltaR = (lapR * amount * edgeMag).toInt().coerceIn(-32, 32)
                            val deltaG = (lapG * amount * edgeMag).toInt().coerceIn(-32, 32)
                            val deltaB = (lapB * amount * edgeMag).toInt().coerceIn(-32, 32)

                            val nr = (cr + deltaR).coerceIn(0, 255)
                            val ng = (cg + deltaG).coerceIn(0, 255)
                            val nb = (cb + deltaB).coerceIn(0, 255)

                            dstPixels[rowOffset + x] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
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
            Timber.v("AdaptiveSharpening completed %dx%d amount=%.2f", w, h, amount)
            out
        }
}
