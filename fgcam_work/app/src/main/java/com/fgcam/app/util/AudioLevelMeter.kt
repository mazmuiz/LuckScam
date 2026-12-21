package com.fgcam.app.util

import android.Manifest
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive

/**
 * Membaca level mikrofon (0..1) untuk meter audio. Hanya dipakai saat tidak sedang
 * merekam, karena mikrofon tidak bisa dipakai dua pembaca sekaligus.
 * Berhenti otomatis saat flow dibatalkan, dan AudioRecord selalu dilepas.
 */
object AudioLevelMeter {
    private const val SAMPLE_RATE = 44_100
    private const val FLOOR_DB = -60.0

    fun hasMicPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED

    /** Level 0..1 dari -60 dBFS hingga 0 dBFS. Melempar exception jika mikrofon tidak tersedia. */
    fun levels(): Flow<Float> = flow {
        val channel = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBuffer = AudioRecord.getMinBufferSize(SAMPLE_RATE, channel, encoding)
        check(minBuffer > 0) { "Format audio tidak didukung perangkat" }

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC, SAMPLE_RATE, channel, encoding, minBuffer * 2
        )
        try {
            check(recorder.state == AudioRecord.STATE_INITIALIZED) { "Mikrofon tidak tersedia" }
            recorder.startRecording()
            val buffer = ShortArray(minBuffer / 2)
            while (currentCoroutineContext().isActive) {
                val read = recorder.read(buffer, 0, buffer.size)
                if (read > 0) {
                    var sum = 0.0
                    for (i in 0 until read) {
                        val s = buffer[i] / 32768.0
                        sum += s * s
                    }
                    val rms = sqrt(sum / read)
                    val db = 20.0 * log10(max(rms, 1e-6))
                    emit(((db - FLOOR_DB) / -FLOOR_DB).coerceIn(0.0, 1.0).toFloat())
                }
                delay(33)
            }
        } finally {
            runCatching { recorder.stop() }
            recorder.release()
        }
    }.flowOn(Dispatchers.IO)
}
