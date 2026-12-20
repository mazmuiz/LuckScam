package com.fgcam.app.camera

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.core.content.ContextCompat
import com.fgcam.app.domain.model.CameraSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class VideoRecorder(private val context: Context) {

    private var activeRecording: Recording? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _lastSavedUri = MutableStateFlow<String?>(null)
    val lastSavedUri: StateFlow<String?> = _lastSavedUri.asStateFlow()

    /** Waktu mulai rekaman (ms), 0 jika tidak sedang merekam. */
    private val _recordStartMs = MutableStateFlow(0L)
    val recordStartMs: StateFlow<Long> = _recordStartMs.asStateFlow()

    @SuppressLint("MissingPermission")
    fun startRecording(
        videoCapture: VideoCapture<androidx.camera.video.Recorder>,
        settings: CameraSettings
    ) {
        if (activeRecording != null) return

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val name = LiveNaming.base?.let { "$it.mp4" } ?: "FGCAM_VID_$timestamp.mp4"
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Movies/FGCAM")
            }
        }

        val mediaStoreOutput = MediaStoreOutputOptions.Builder(
            context.contentResolver,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        ).setContentValues(contentValues).build()

        val audioGranted = ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.RECORD_AUDIO
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

        activeRecording = try {
            val legacy = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
            var pending = if (legacy) {
                val dir = File(
                    android.os.Environment.getExternalStoragePublicDirectory(
                        android.os.Environment.DIRECTORY_MOVIES
                    ),
                    "FGCAM"
                ).apply { mkdirs() }
                videoCapture.output.prepareRecording(
                    context,
                    androidx.camera.video.FileOutputOptions.Builder(File(dir, name)).build()
                )
            } else {
                videoCapture.output.prepareRecording(context, mediaStoreOutput)
            }
            if (audioGranted && settings.audioRecordingEnabled) pending = pending.withAudioEnabled()
            pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> {
                    _isRecording.value = true
                    _recordStartMs.value = System.currentTimeMillis()
                    _isPaused.value = false
                    Timber.d("Video recording started")
                }
                is VideoRecordEvent.Finalize -> {
                    _isRecording.value = false
                    activeRecording = null
                    _recordStartMs.value = 0L
                    _isPaused.value = false
                    SaveProgress.set(null)
                    if (!event.hasError()) {
                        val savedUri = event.outputResults.outputUri
                        if (savedUri.scheme == "file") {
                            savedUri.path?.let {
                                android.media.MediaScannerConnection.scanFile(
                                    context, arrayOf(it), arrayOf("video/mp4"), null
                                )
                            }
                        }
                        val saved = savedUri.toString()
                        _lastSavedUri.value = saved
                        if (settings.logProfileEnabled) {
                            runCatching {
                                val meta = File(context.cacheDir, "$name.json")
                                meta.writeText(
                                    "{\"profile\":\"LOG\",\"hdr10Bit\":${settings.hdr10BitVideoEnabled},\"bitrateMbps\":${settings.videoBitrate.mbps}}"
                                )
                            }
                        }
                        Timber.d("Video recording saved: %s", saved)
                    } else {
                        Timber.e("Video recording error code=%d", event.error)
                    }
                }
            }
        }
        } catch (e: Exception) {
            Timber.e(e, "Gagal memulai rekaman video")
            _isRecording.value = false
            null
        }
    }

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    /** Jeda atau lanjutkan rekaman yang sedang berjalan. */
    fun togglePause() {
        val rec = activeRecording ?: return
        if (_isPaused.value) {
            rec.resume()
            _isPaused.value = false
        } else {
            rec.pause()
            _isPaused.value = true
        }
    }

    fun stopRecording() {
        val recording = activeRecording ?: return
        // Keep the handle until CameraX delivers Finalize. Clearing it here
        // allowed a second recording to start while the first output was closing.
        SaveProgress.set(-1f)
        runCatching { recording.stop() }
            .onFailure { Timber.e(it, "Gagal menghentikan rekaman") }
    }
}
