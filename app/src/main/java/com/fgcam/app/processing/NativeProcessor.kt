package com.fgcam.app.processing

import android.graphics.Bitmap
import timber.log.Timber

/**
 * Pembungkus JNI untuk pemrosesan native C++ (fgcam_native).
 * Setiap fungsi mengembalikan null jika library belum termuat atau proses gagal,
 * sehingga pemanggil bisa lanjut ke jalur OpenCV atau Kotlin.
 */
object NativeProcessor {

    private val loaded: Boolean = try {
        System.loadLibrary("fgcam_native")
        true
    } catch (e: UnsatisfiedLinkError) {
        Timber.e(e, "Library native fgcam_native gagal dimuat")
        false
    }

    private external fun denoiseNative(bitmap: Bitmap, sigmaColor: Float): Int
    private external fun sharpenNative(bitmap: Bitmap, amount: Float): Int
    private external fun clarityNative(bitmap: Bitmap, amount: Float): Int
    private external fun contrastNative(bitmap: Bitmap, amount: Float): Int

    fun denoise(src: Bitmap, sigmaColor: Float): Bitmap? =
        processCopy(src) { denoiseNative(it, sigmaColor) }

    fun sharpen(src: Bitmap, amount: Float): Bitmap? =
        processCopy(src) { sharpenNative(it, amount) }

    fun clarity(src: Bitmap, amount: Float): Bitmap? =
        processCopy(src) { clarityNative(it, amount) }

    fun contrast(src: Bitmap, amount: Float): Bitmap? =
        processCopy(src) { contrastNative(it, amount) }

    private fun processCopy(src: Bitmap, call: (Bitmap) -> Int): Bitmap? {
        if (!loaded) return null
        val copy = src.copy(Bitmap.Config.ARGB_8888, true) ?: return null
        return try {
            if (call(copy) == 0) {
                copy
            } else {
                copy.recycle()
                null
            }
        } catch (e: Throwable) {
            Timber.e(e, "Proses native gagal")
            copy.recycle()
            null
        }
    }
}
