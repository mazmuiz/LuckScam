package com.fgcam.app

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Mencatat penyebab crash ke folder Download, tanpa PC dan tanpa izin penyimpanan.
 *  - fgcam_crash.txt : exception Java yang tertangkap saat aplikasi berjalan.
 *  - fgcam_exit.txt  : riwayat penyebab kematian proses (native crash, kehabisan memori, ANR),
 *                      ditulis ulang setiap aplikasi dibuka. Android 11+.
 *
 * Dipanggil dari attachBaseContext agar sudah terpasang sebelum ContentProvider dan Hilt berjalan.
 */
object CrashLogger {
    private const val CRASH_FILE = "fgcam_crash.txt"
    private const val EXIT_FILE = "fgcam_exit.txt"
    private const val PENDING_FILE = "pending_report.txt"
    private const val PREFS = "fgcam_crash"
    private const val KEY_LAST_PENDING = "last_pending_ts"

    /** Catat error yang sudah tertangkap (tidak menutup aplikasi) ke file dan Logcat. */
    fun recordError(context: Context, error: Throwable) {
        runCatching {
            val sw = StringWriter()
            error.printStackTrace(PrintWriter(sw))
            val text = header("caught") + sw.toString()
            save(context, CRASH_FILE, text.toByteArray())
            File(context.filesDir, PENDING_FILE).writeText(text)
        }
    }

    fun install(context: Context) {
        val app = context.applicationContext ?: context
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { writeCrash(app, thread, error) }
            previous?.uncaughtException(thread, error)
        }
        runCatching { writeExitHistory(app) }
    }

    private fun writeCrash(context: Context, thread: Thread, error: Throwable) {
        val sw = StringWriter()
        error.printStackTrace(PrintWriter(sw))
        val text = header(thread.name) + sw.toString()
        save(context, CRASH_FILE, text.toByteArray())
        File(context.filesDir, PENDING_FILE).writeText(text)
    }

    private fun writeExitHistory(context: Context) {
        val sdkOk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        val exits = if (sdkOk) {
            context.getSystemService(ActivityManager::class.java)
                ?.getHistoricalProcessExitReasons(context.packageName, 0, 10).orEmpty()
        } else emptyList()
        val text = buildString {
            append(header(null))
            if (!sdkOk) {
                append("Riwayat exit hanya tersedia di Android 11 ke atas.\n")
            } else {
                append("Jumlah catatan exit: ").append(exits.size).append("\n\n")
                exits.forEachIndexed { i, e ->
                    append("#").append(i + 1).append("  ").append(stamp(e.timestamp)).append('\n')
                    append("    Penyebab : ").append(reasonName(e.reason)).append('\n')
                    append("    Deskripsi: ").append(e.description ?: "-").append('\n')
                    append("    Status   : ").append(e.status).append('\n')
                }
                val newest = exits.maxByOrNull { it.timestamp }
                val trace = newest?.traceInputStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (trace.isNotBlank()) append("\n--- Trace exit terbaru ---\n").append(trace)
            }
        }
        save(context, EXIT_FILE, text.toByteArray())

        // Tandai exit abnormal terbaru yang belum pernah ditampilkan sebagai laporan untuk pengguna.
        val newest = exits.maxByOrNull { it.timestamp } ?: return
        val normal = setOf(
            ApplicationExitInfo.REASON_USER_REQUESTED,
            ApplicationExitInfo.REASON_USER_STOPPED,
            ApplicationExitInfo.REASON_EXIT_SELF
        )
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (newest.reason !in normal && newest.timestamp > prefs.getLong(KEY_LAST_PENDING, 0L)) {
            prefs.edit().putLong(KEY_LAST_PENDING, newest.timestamp).apply()
            File(context.filesDir, PENDING_FILE).writeText(text)
        }
    }

    /** Ambil laporan crash terakhir untuk ditampilkan ke pengguna, lalu hapus agar tidak berulang. */
    fun takePendingReport(context: Context): String? {
        val f = File(context.filesDir, PENDING_FILE)
        if (!f.exists()) return null
        val text = runCatching { f.readText() }.getOrNull()
        f.delete()
        return text
    }

    private fun reasonName(reason: Int): String = when (reason) {
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "CRASH_NATIVE (kode C++ crash)"
        ApplicationExitInfo.REASON_CRASH -> "CRASH (exception Java)"
        ApplicationExitInfo.REASON_LOW_MEMORY -> "LOW_MEMORY (sistem kekurangan RAM)"
        ApplicationExitInfo.REASON_ANR -> "ANR (aplikasi tidak merespons)"
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "EXCESSIVE_RESOURCE_USAGE"
        ApplicationExitInfo.REASON_SIGNALED -> "SIGNALED (dihentikan sinyal)"
        ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "INITIALIZATION_FAILURE"
        ApplicationExitInfo.REASON_USER_REQUESTED -> "USER_REQUESTED"
        ApplicationExitInfo.REASON_USER_STOPPED -> "USER_STOPPED"
        ApplicationExitInfo.REASON_EXIT_SELF -> "EXIT_SELF"
        ApplicationExitInfo.REASON_OTHER -> "OTHER"
        else -> "KODE $reason"
    }

    private fun header(thread: String?): String = buildString {
        append("FGCAM @ ").append(stamp(System.currentTimeMillis())).append('\n')
        if (thread != null) append("Thread: ").append(thread).append('\n')
        append("Device: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL)
        append(" | Android ").append(Build.VERSION.RELEASE)
        append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n")
        append("ABI: ").append(Build.SUPPORTED_ABIS.joinToString()).append("\n\n")
    }

    private fun stamp(ms: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(ms))

    /**
     * Tulis ke tiga lokasi, masing-masing dibungkus sendiri agar satu kegagalan tidak
     * membatalkan yang lain:
     *  1. Download (MediaStore/Environment) - mudah dibuka dari aplikasi File.
     *  2. getExternalFilesDir - Android/data/com.fgcam.app/files, selalu bisa ditulis.
     *  3. filesDir - penyimpanan internal, sebagai cadangan terakhir.
     * Selain itu dikirim ke Logcat dengan tag FGCAM_CRASH.
     */
    private fun save(context: Context, name: String, bytes: ByteArray) {
        android.util.Log.e("FGCAM_CRASH", "$name:\n" + String(bytes))
        runCatching { writeDownloads(context, name, bytes) }
            .onFailure { android.util.Log.e("FGCAM_CRASH", "gagal tulis Download: $it") }
        runCatching {
            context.getExternalFilesDir(null)?.let { File(it, name).writeBytes(bytes) }
        }.onFailure { android.util.Log.e("FGCAM_CRASH", "gagal tulis external: $it") }
        runCatching { File(context.filesDir, name).writeBytes(bytes) }
    }

    private fun writeDownloads(context: Context, name: String, bytes: ByteArray) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            resolver.delete(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                "${MediaStore.Downloads.DISPLAY_NAME} = ?",
                arrayOf(name)
            )
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
            resolver.openOutputStream(uri, "wt")?.use { it.write(bytes) }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } else {
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            dir.mkdirs()
            File(dir, name).writeBytes(bytes)
        }
    }
}
