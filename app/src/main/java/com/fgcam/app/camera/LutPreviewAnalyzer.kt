package com.fgcam.app.camera

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.ImageProxy
import com.fgcam.app.domain.model.DeviceTier
import com.fgcam.app.domain.model.Lut
import com.fgcam.app.processing.LutApplier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import timber.log.Timber

/**
 * Preview LUT ringan untuk perangkat kelas menengah/bawah.
 * Frame diambil pada resolusi analisis yang sudah rendah, dikonversi langsung
 * dari YUV ke RGB (tanpa JPEG encode/decode), lalu LUT diproses di worker.
 */
class LutPreviewAnalyzer(private val applier: LutApplier) {
    private val _frame = kotlinx.coroutines.flow.MutableStateFlow<Bitmap?>(null)
    val frame: kotlinx.coroutines.flow.StateFlow<Bitmap?> = _frame

    @Volatile var lut: Lut? = null
    @Volatile var intensity: Float = 0.8f
    private var skip = 0

    fun process(image: ImageProxy) {
        val currentLut = lut
        if (currentLut == null) {
            if (_frame.value != null) _frame.value = null
            return
        }

        // Maksimum sekitar 10 update/detik pada kamera 30 fps.
        skip = (skip + 1) % 3
        if (skip != 0) return

        var raw: Bitmap? = null
        var upright: Bitmap? = null
        try {
            val src: Bitmap = yuvToBitmapHalf(image) ?: return
            raw = src
            val rotation = image.imageInfo.rotationDegrees
            upright = if (rotation == 0) src else {
                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
                    .also { if (it !== src) src.recycle() }
            }

            val graded = runBlocking(Dispatchers.Default) {
                applier.apply(upright!!, currentLut, intensity, DeviceTier.STANDARD)
            }
            // Jika applier mengembalikan bitmap sumber (mis. intensitas nol),
            // salin agar bitmap yang dipublikasikan tidak didaur ulang di bawah.
            val published = if (graded === upright) graded.copy(Bitmap.Config.ARGB_8888, false) else graded
            if (upright !== published && !upright.isRecycled) upright.recycle()
            _frame.value = published
            upright = null
            raw = null
        } catch (e: Throwable) {
            Timber.e(e, "LUT preview gagal")
        } finally {
            if (upright != null && !upright.isRecycled) upright.recycle()
            if (raw != null && raw !== upright && !raw.isRecycled) raw.recycle()
        }
    }

    /**
     * Mengambil satu sampel Y pada setiap 2x2 piksel. Konversi YUV langsung
     * menghindari kompresi JPEG yang sebelumnya membebani CPU setiap frame.
     */
    private fun yuvToBitmapHalf(image: ImageProxy): Bitmap? {
        val width = image.width / 2
        val height = image.height / 2
        if (width < 2 || height < 2 || image.planes.size < 3) return null

        val yPlane = image.planes[0]
        val uPlane = image.planes[1]
        val vPlane = image.planes[2]
        val yBuffer = yPlane.buffer.duplicate()
        val uBuffer = uPlane.buffer.duplicate()
        val vBuffer = vPlane.buffer.duplicate()
        val pixels = IntArray(width * height)

        var out = 0
        for (row in 0 until height) {
            val sourceY = row * 2
            val yBase = sourceY * yPlane.rowStride
            val chromaBaseU = (sourceY / 2) * uPlane.rowStride
            val chromaBaseV = (sourceY / 2) * vPlane.rowStride
            for (col in 0 until width) {
                val sourceX = col * 2
                val yy = (yBuffer.get(yBase + sourceX * yPlane.pixelStride).toInt() and 0xff) - 16
                val uu = (uBuffer.get(chromaBaseU + (sourceX / 2) * uPlane.pixelStride).toInt() and 0xff) - 128
                val vv = (vBuffer.get(chromaBaseV + (sourceX / 2) * vPlane.pixelStride).toInt() and 0xff) - 128

                val c = yy.coerceAtLeast(0)
                val r = ((298 * c + 409 * vv + 128) shr 8).coerceIn(0, 255)
                val g = ((298 * c - 100 * uu - 208 * vv + 128) shr 8).coerceIn(0, 255)
                val b = ((298 * c + 516 * uu + 128) shr 8).coerceIn(0, 255)
                pixels[out++] = (0xff shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }
}
