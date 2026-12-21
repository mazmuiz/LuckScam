package com.fgcam.app.processing

import android.graphics.Bitmap
import timber.log.Timber
import java.util.ArrayDeque

class BitmapPool(private val maxPoolSize: Int = 8) {

    private val pool = ArrayDeque<Bitmap>(maxPoolSize)
    private val lock = Any()

    @Synchronized
    fun acquire(width: Int, height: Int, config: Bitmap.Config = Bitmap.Config.ARGB_8888): Bitmap {
        synchronized(lock) {
            val iterator = pool.iterator()
            while (iterator.hasNext()) {
                val candidate = iterator.next()
                if (!candidate.isRecycled &&
                    candidate.width == width &&
                    candidate.height == height &&
                    candidate.config == config
                ) {
                    iterator.remove()
                    candidate.eraseColor(0)
                    Timber.v("BitmapPool hit: %dx%d", width, height)
                    return candidate
                }
            }
        }
        Timber.v("BitmapPool miss -> allocate: %dx%d", width, height)
        return Bitmap.createBitmap(width, height, config)
    }

    @Synchronized
    fun release(bitmap: Bitmap?) {
        if (bitmap == null || bitmap.isRecycled) return
        synchronized(lock) {
            if (pool.size < maxPoolSize && bitmap.isMutable) {
                pool.addLast(bitmap)
            } else {
                bitmap.recycle()
            }
        }
    }

    @Synchronized
    fun clear() {
        synchronized(lock) {
            while (pool.isNotEmpty()) {
                val bmp = pool.removeFirst()
                if (!bmp.isRecycled) bmp.recycle()
            }
        }
    }
}
