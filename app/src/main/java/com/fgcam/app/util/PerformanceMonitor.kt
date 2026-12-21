package com.fgcam.app.util

import android.os.Debug
import timber.log.Timber

object PerformanceMonitor {
    fun logMemorySnapshot(tag: String = "FGCAM_MEM") {
        val memInfo = Debug.MemoryInfo()
        Debug.getMemoryInfo(memInfo)
        val totalPssMb = memInfo.totalPss / 1024f
        Timber.d("[%s] Total PSS: %.1f MB (NativeHeap: %.1f MB, Dalvik: %.1f MB)",
            tag,
            totalPssMb,
            Debug.getNativeHeapAllocatedSize() / (1024f * 1024f),
            Runtime.getRuntime().totalMemory() / (1024f * 1024f)
        )
    }
}
