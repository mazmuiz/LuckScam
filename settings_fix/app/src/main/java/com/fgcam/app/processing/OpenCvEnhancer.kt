package com.fgcam.app.processing

import android.graphics.Bitmap
import com.fgcam.app.domain.model.NoiseLevel
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import timber.log.Timber

/**
 * Pemrosesan native OpenCV. Setiap fungsi mengembalikan null jika OpenCV
 * belum siap atau gagal, sehingga pemanggil bisa kembali ke jalur Kotlin.
 */
object OpenCvEnhancer {

    @Volatile
    private var ready = false

    fun init(): Boolean {
        if (!ready) {
            ready = try {
                OpenCVLoader.initLocal()
            } catch (e: Throwable) {
                Timber.e(e, "OpenCV gagal dimuat")
                false
            }
        }
        return ready
    }

    /** Denoise dengan bilateral filter: menjaga tepi, menghaluskan noise. */
    fun denoise(src: Bitmap, level: NoiseLevel): Bitmap? {
        if (!init()) return null
        val sigma = when (level) {
            NoiseLevel.LOW -> 25.0
            NoiseLevel.MEDIUM -> 50.0
            NoiseLevel.HIGH -> 75.0
            NoiseLevel.OFF -> return null
        }
        return runCatching {
            val rgba = Mat()
            Utils.bitmapToMat(src, rgba)
            val bgr = Mat()
            Imgproc.cvtColor(rgba, bgr, Imgproc.COLOR_RGBA2BGR)
            val filtered = Mat()
            Imgproc.bilateralFilter(bgr, filtered, 7, sigma, sigma)
            val outRgba = Mat()
            Imgproc.cvtColor(filtered, outRgba, Imgproc.COLOR_BGR2RGBA)
            val result = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
            Utils.matToBitmap(outRgba, result)
            rgba.release(); bgr.release(); filtered.release(); outRgba.release()
            result
        }.onFailure { Timber.e(it, "OpenCV denoise gagal") }.getOrNull()
    }

    /** Full-frame smoothing: bilateral filter melembutkan tekstur sambil menjaga tepi utama. */
    fun smooth(src: Bitmap, intensity: Float): Bitmap? {
        if (!init()) return null
        val amount = intensity.coerceIn(0f, 1f)
        if (amount <= 0.01f) return null
        return runCatching {
            val rgba = Mat()
            Utils.bitmapToMat(src, rgba)
            val filtered = Mat()
            val diameter = if (amount < 0.45f) 5 else 7
            val sigma = 12.0 + amount * 58.0
            Imgproc.bilateralFilter(rgba, filtered, diameter, sigma, sigma)
            val mix = Mat()
            Core.addWeighted(rgba, 1.0 - amount * 0.72, filtered, amount * 0.72, 0.0, mix)
            val result = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
            Utils.matToBitmap(mix, result)
            rgba.release(); filtered.release(); mix.release()
            result
        }.onFailure { Timber.e(it, "Full smoothing gagal") }.getOrNull()
    }

    /** Sharpening dengan unsharp mask: foto dikurangi versi bluramnya. */
    fun sharpen(src: Bitmap, amount: Float): Bitmap? {
        if (!init()) return null
        val k = (amount * 1.5).toDouble()
        return runCatching {
            val rgba = Mat()
            Utils.bitmapToMat(src, rgba)
            val blurred = Mat()
            Imgproc.GaussianBlur(rgba, blurred, Size(0.0, 0.0), 2.0)
            val out = Mat()
            Core.addWeighted(rgba, 1.0 + k, blurred, -k, 0.0, out)
            val result = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
            Utils.matToBitmap(out, result)
            rgba.release(); blurred.release(); out.release()
            result
        }.onFailure { Timber.e(it, "OpenCV sharpen gagal") }.getOrNull()
    }
}
