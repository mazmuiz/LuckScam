package com.fgcam.app.util

import android.os.Environment
import android.os.StatFs

object StorageInfo {
    /** Ruang kosong penyimpanan utama dalam MB. */
    fun freeMb(): Long = runCatching {
        val stat = StatFs(Environment.getExternalStorageDirectory().path)
        stat.availableBytes / (1024L * 1024L)
    }.getOrDefault(0L)
}
