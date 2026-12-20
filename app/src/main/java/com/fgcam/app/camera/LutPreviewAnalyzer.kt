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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicBoolean

/**
 * LUT preview dibuat di worker terpisah dan tidak pernah menahan thread ImageAnalysis.
 * Hanya satu frame yang diproses pada satu waktu; frame baru dilewati saat worker sibuk.
 */
class LutPreviewAnalyzer(private val applier: LutApplier) {

    private val _frame = MutableStateFlow<Bitmap?>(null)
    val frame: StateFlow<Bitmap?> = _frame.asStateFlow()

    @Volatile var lut: Lut? = null
    @Volatile var intensity: Float = 0.8f
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val processing = AtomicBoolean(false)
    private var skip = 0

    fun process(image: ImageProxy) {
        val current = lut
        if (current == null) {
            if (_frame.value != null) _frame.value = null
            return
        }
        skip = (skip + 1) % 3
        if (skip != 0 || !processing.compareAndSet(false, true)) return

        // ImageProxy ditutup oleh FrameAnalysisHub setelah process() kembali,
        // jadi konversi YUV harus selesai secara sinkron di sini.
        val smallFrame = try {
            yuvToBitmap(image)
        } catch (e: Throwable) {
            processing.set(false)
            Timber.e(e, "Konversi frame LUT gagal")
            null
        } ?: run {
            processing.set(false)
            return
        }

        val rotation = image.imageInfo.rotationDegrees
        scope.launch {
            var upright: Bitmap? = null
            try {
                upright = if (rotation == 0) smallFrame else {
                    val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                    Bitmap.createBitmap(smallFrame, 0, 0, smallFrame.width, smallFrame.height, matrix, true)
                        .also { if (it !== smallFrame) smallFrame.recycle() }
                }
                val result = withContext(Dispatchers.Default) {
                    applier.apply(upright!!, current, intensity, DeviceTier.STANDARD)
                }
                _frame.value = result
            } catch (e: Throwable) {
                Timber.e(e, "LUT preview gagal")
            } finally {
                upright?.takeIf { it !== _frame.value }?.recycle()
                if (upright == null || upright === smallFrame) smallFrame.takeIf { it !== _frame.value }?.recycle()
                processing.set(false)
            }
        }
    }

    /** Resolusi preview LUT 1/2 pada tiap sisi (1/4 jumlah piksel) untuk meringankan CPU. */
    private fun yuvToBitmap(image: ImageProxy): Bitmap? {
        val w = image.width / 2
        val h = image.height / 2
        if (w < 2 || h < 2) return null
        val nv21 = yuvToNv21Half(image, w, h)
        val yuv = YuvImage(nv21, ImageFormat.NV21, w, h, null)
        val os = ByteArrayOutputStream()
        if (!yuv.compressToJpeg(Rect(0, 0, w, h), 78, os)) return null
        val bytes = os.toByteArray()
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    /** Sampel luma tiap 2 piksel dan chroma pada resolusi setengah yang sesuai. */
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
