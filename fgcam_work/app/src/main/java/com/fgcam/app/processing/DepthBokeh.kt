package com.fgcam.app.processing

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import timber.log.Timber
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Bokeh AI: model kedalaman (TFLite) memperkirakan jarak tiap bagian gambar.
 * Latar yang jauh dari pusat fokus diburamkan. Aktif hanya jika
 * assets/depth/depth_model.tflite tersedia.
 */
object DepthBokeh {

    private const val MODEL = "depth/depth_model.tflite"

    private var appContext: Context? = null
    private var interpreter: Interpreter? = null
    private var loadAttempted = false

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    @Synchronized
    private fun interp(): Interpreter? {
        if (!loadAttempted) {
            loadAttempted = true
            val ctx = appContext ?: return null
            interpreter = try {
                val fd = ctx.assets.openFd(MODEL)
                val buf = FileInputStream(fd.fileDescriptor).channel
                    .map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
                Interpreter(buf)
            } catch (e: Throwable) {
                Timber.w(e, "Model depth tidak tersedia, Bokeh AI nonaktif")
                null
            }
        }
        return interpreter
    }

    fun isAvailable(): Boolean = interp() != null

    /** Mengembalikan bitmap baru dengan latar buram, atau null jika gagal. */
    fun apply(src: Bitmap, strength: Float): Bitmap? {
        val it = interp() ?: return null
        return try {
            val (depth, side) = estimateDepth(it, src) ?: return null
            blend(src, depth, side, strength)
        } catch (e: Throwable) {
            Timber.e(e, "Bokeh AI gagal")
            null
        }
    }

    /** Peta kedalaman ternormalisasi 0..1. */
    private fun estimateDepth(it: Interpreter, src: Bitmap): Pair<FloatArray, Int>? {
        val inShape = it.getInputTensor(0).shape()
        val inH = inShape[1]
        val inW = inShape[2]
        val small = Bitmap.createScaledBitmap(src, inW, inH, true)
        val px = IntArray(inW * inH)
        small.getPixels(px, 0, inW, 0, 0, inW, inH)
        if (small !== src) small.recycle()

        val input = ByteBuffer.allocateDirect(4 * inW * inH * 3).order(ByteOrder.nativeOrder())
        for (c in px) {
            input.putFloat(((c shr 16) and 0xFF) / 255f)
            input.putFloat(((c shr 8) and 0xFF) / 255f)
            input.putFloat((c and 0xFF) / 255f)
        }
        input.rewind()

        val outCount = it.getOutputTensor(0).shape().fold(1) { a, b -> a * b }
        val output = ByteBuffer.allocateDirect(4 * outCount).order(ByteOrder.nativeOrder())
        it.run(input, output)
        output.rewind()

        val raw = FloatArray(outCount) { output.getFloat() }
        val mn = raw.minOrNull() ?: return null
        val mx = raw.maxOrNull() ?: return null
        val range = max(mx - mn, 1e-6f)
        for (i in raw.indices) raw[i] = (raw[i] - mn) / range
        val side = sqrt(outCount.toDouble()).toInt()
        if (side * side != outCount) return null
        return raw to side
    }

    private fun blend(src: Bitmap, depth: FloatArray, side: Int, strength: Float): Bitmap {
        val w = src.width
        val h = src.height
        // Kedalaman di pusat dipakai sebagai fokus
        val focus = depth[(side / 2) * side + side / 2]

        // Latar buram: gambar diperkecil lalu diperbesar lagi
        val small = Bitmap.createScaledBitmap(src, max(1, w / 8), max(1, h / 8), true)
        val blurred = Bitmap.createScaledBitmap(small, w, h, true)
        val sp = IntArray(w * h)
        val bp = IntArray(w * h)
        src.getPixels(sp, 0, w, 0, 0, w, h)
        blurred.getPixels(bp, 0, w, 0, 0, w, h)
        small.recycle()
        blurred.recycle()

        val out = IntArray(w * h)
        val k = strength.coerceIn(0f, 1f) * 3f
        for (y in 0 until h) {
            val sy = y * side / h
            for (x in 0 until w) {
                val sx = x * side / w
                val d = depth[sy * side + sx]
                val wgt = (abs(d - focus) * k).coerceIn(0f, 1f)
                val i = y * w + x
                val c = sp[i]
                val b = bp[i]
                val r = lerp((c shr 16) and 0xFF, (b shr 16) and 0xFF, wgt)
                val g = lerp((c shr 8) and 0xFF, (b shr 8) and 0xFF, wgt)
                val bl = lerp(c and 0xFF, b and 0xFF, wgt)
                out[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun lerp(a: Int, b: Int, t: Float): Int = (a + (b - a) * t).toInt().coerceIn(0, 255)
}
