package com.fgcam.app.util

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FileUtils {
    fun createTimestampedCacheFile(context: Context, prefix: String, suffix: String): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        return File(context.cacheDir, "${prefix}_$stamp$suffix")
    }
}
