package com.fgcam.app

import android.app.Application
import android.os.Trace
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber

@HiltAndroidApp
class FgCamApplication : Application() {
    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(base)
        // Dipasang paling awal, sebelum ContentProvider dan Hilt berjalan.
        CrashLogger.install(base)
    }

    override fun onCreate() {
        Trace.beginSection("FgCamApplication.onCreate")
        super.onCreate()
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
        com.fgcam.app.processing.DepthBokeh.init(this)
        com.fgcam.app.processing.OpenCvEnhancer.init()
        Timber.d("FgCamApplication initialized")
        Trace.endSection()
    }
}
