package com.fgcam.app.camera

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.YuvImage
import androidx.camera.core.ImageProxy
import com.fgcam.app.domain.model.DeviceTier
import com.fgcam.app.domain.model.Lut
import com.fgcam.app.processing.LutApplier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import timber.log.Timber
import java.io.ByteArrayOutputStream

/**
 * Menerapkan LUT ke frame preview. Hasilnya ditampilkan sebagai lapisan di atas preview.
 * Dijalankan di thread analisis kamera (CPU), jadi frame rate lebih rendah dari preview asli.
 */
class LutPreviewAnalyzer(private val applier: LutApplier) {

    private val _frame = MutableStateFlow<Bitmap?>(null)
    val frame: StateFlow<Bitmap?> = _frame.asStateFlow()

    @Volatile var lut: Lut? = null
    @Volatile var intensity: Float = 0.8f
    private var skip = 0

    fun process(image: ImageProxy) {
        val current = lut
        if (current == null) {
            if (_frame.value != null) _frame.value = null
            return
        }
        skip = (skip + 1) % 3
        if (skip != 0) return
        try {
            val raw = yuvToBitmap(image) ?: return
            val rot = image.imageInfo.rotationDegrees
            val upright = if (rot == 0) raw else {
                val m = Matrix().apply { postRotate(rot.toFloat()) }
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true).also { raw.recycle() }
            }
            val graded = runBlocking(Dispatchers.Default) {
                applier.apply(upright, current, intensity, DeviceTier.STANDARD)
            }
            upright.recycle()
            _frame.value = graded
        } catch (e: Throwable) {
            Timber.e(e, "LUT preview gagal")
            _frame.value = null
        }
    }

    /** Setengah resolusi: jauh lebih ringan untuk CPU. */
    private fun yuvToBitmap(image: ImageProxy): Bitmap? {
        val w = image.width / 2
        val h = image.height / 2
        if (w < 2 || h < 2) return null
        val nv21 = yuvToNv21Half(image, w, h)
        val yuv = YuvImage(nv21, ImageFormat.NV21, w, h, null)
        val os = ByteArrayOutputStream()
        if (!yuv.compressToJpeg(Rect(0, 0, w, h), 80, os)) return null
        val bytes = os.toByteArray()
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    /** Ambil satu sampel dari setiap 2x2 piksel, dengan chroma yang sesuai. */
    private fun yuvToNv21Half(image: ImageProxy, w: Int, h: Int): ByteArray {
        val out = ByteArray(w * h + (w * h) / 2)
        val yPlane = image.planes[0]
        val uPlane = image.planes[1]
        val vPlane = image.planes[2]
        val yBuf = yPlane.buffer
        val uBuf = uPlane.buffer
        val vBuf = vPlane.buffer
        var pos = 0
        for (row in 0 until h) {
            val base = (row * 2) * yPlane.rowStride
            for (col in 0 until w) {
                out[pos++] = yBuf.get(base + (col * 2) * yPlane.pixelStride)
            }
        }
        for (row in 0 until h / 2) {
            for (col in 0 until w / 2) {
                val vIdx = (row * 2) * vPlane.rowStride + (col * 2) * vPlane.pixelStride
                val uIdx = (row * 2) * uPlane.rowStride + (col * 2) * uPlane.pixelStride
                out[pos++] = vBuf.get(vIdx)
                out[pos++] = uBuf.get(uIdx)
            }
        }
        return out
    }
}
