package com.fgcam.app.camera


import com.fgcam.app.processing.GlassFrame
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.core.content.ContextCompat
import com.fgcam.app.domain.model.CameraSettings
import com.fgcam.app.domain.model.DeviceTier
import com.fgcam.app.domain.model.Lut
import com.fgcam.app.processing.BitmapPool
import com.fgcam.app.processing.ImageProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.io.ByteArrayOutputStream
import com.fgcam.app.processing.JpegLutXmp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class PhotoCaptureManager(
    private val context: Context,
    private val imageProcessor: ImageProcessor,
    private val bitmapPool: BitmapPool
) {

    var cameraControl: androidx.camera.core.CameraControl? = null

    /** Foto dari kamera depan dibalik horizontal agar sama dengan tampilan di layar. */
    var mirrorFrontCapture: Boolean = false
    suspend fun captureSingle(
        imageCapture: ImageCapture,
        settings: CameraSettings,
        activeLut: Lut?,
        deviceTier: DeviceTier
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            SaveProgress.set(0.05f)
            val tempFile = File.createTempFile("fgcam_raw_", ".jpg", context.cacheDir)
            try {
                takeToTempFile(imageCapture, tempFile)
                SaveProgress.set(0.3f)
                try {
                    processAndSave(tempFile, settings, activeLut, deviceTier)
                } catch (e: Throwable) {
                    Timber.e(e, "Pemrosesan gagal, menyimpan foto mentah")
                    saveFileToMediaStore(tempFile, settings)
                }
            } finally {
                if (tempFile.exists()) tempFile.delete()
                SaveProgress.set(null)
            }
        }
    }

    private suspend fun processAndSave(
        tempFile: File,
        settings: CameraSettings,
        activeLut: Lut?,
        deviceTier: DeviceTier
    ): String {
        val rawBitmap = BitmapFactory.decodeFile(tempFile.absolutePath)
            ?: error("Gagal decode foto mentah")
        try {
            SaveProgress.set(0.4f)
            val processed = imageProcessor.processPhoto(
                inputBitmap = rawBitmap,
                settings = settings,
                activeLut = activeLut,
                deviceTier = deviceTier
            )
            SaveProgress.set(0.8f)
            try {
                return saveBitmapToMediaStore(
                    processed,
                    settings,
                    activeLut?.name.takeIf {
                        settings.lutEnabled || settings.logProfileEnabled || settings.mode.name == "CINEMATIC"
                    }
                )
            } finally {
                if (processed !== rawBitmap) bitmapPool.release(processed)
            }
        } finally {
            if (!rawBitmap.isRecycled) rawBitmap.recycle()
        }
    }

    private fun saveFileToMediaStore(file: File, settings: CameraSettings): String =
        insertPhoto(settings) { out -> file.inputStream().use { it.copyTo(out) } }

    private suspend fun takeToTempFile(imageCapture: ImageCapture, outFile: File) =
        suspendCancellableCoroutine<Unit> { cont ->
            val outputOptions = ImageCapture.OutputFileOptions.Builder(outFile).build()
            imageCapture.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        if (cont.isActive) cont.resume(Unit)
                    }

                    override fun onError(exception: ImageCaptureException) {
                        if (cont.isActive) cont.resumeWithException(exception)
                    }
                }
            )
        }

    private fun saveBitmapToMediaStore(bitmap: Bitmap, settings: CameraSettings, lutName: String?): String {
        val source = if (mirrorFrontCapture) {
            val matrix = android.graphics.Matrix().apply { preScale(-1f, 1f) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } else {
            bitmap
        }
        val framed = if (settings.glassFrameEnabled) {
            runCatching { GlassFrame.wrap(source) }.getOrDefault(source)
        } else {
            source
        }
        try {
            return insertPhoto(settings) { out ->
                val encoded = ByteArrayOutputStream()
                check(framed.compress(Bitmap.CompressFormat.JPEG, 95, encoded)) { "Gagal encode JPEG" }
                val jpeg = JpegLutXmp.inject(encoded.toByteArray(), lutName, settings.lutIntensity)
                out.write(jpeg)
            }
        } finally {
            if (framed !== source) framed.recycle()
            if (source !== bitmap) source.recycle()
        }
    }

    private fun insertPhoto(settings: CameraSettings, write: (java.io.OutputStream) -> Unit): String {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        val fileName = LiveNaming.base?.let { "$it.jpg" } ?: "FGCAM_${settings.mode.name}_$timestamp.jpg"
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "FGCAM/$day"
            )
            dir.mkdirs()
            val target = File(dir, fileName)
            target.outputStream().use(write)
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.DATA, target.absolutePath)
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            return uri?.toString() ?: target.absolutePath
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/FGCAM/$day")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("Gagal membuat entri MediaStore")
        try {
            context.contentResolver.openOutputStream(uri)?.use(write)
                ?: error("Gagal membuka output stream MediaStore")
        } catch (e: Exception) {
            context.contentResolver.delete(uri, null, null)
            throw e
        }
        context.contentResolver.update(
            uri,
            ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) },
            null, null
        )
        return uri.toString()
    }
}
