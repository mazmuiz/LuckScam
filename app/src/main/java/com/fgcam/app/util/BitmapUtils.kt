package com.fgcam.app.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect

object BitmapUtils {
    inline fun <T> useBitmap(bitmap: Bitmap, block: (Bitmap) -> T): T {
        return try {
            block(bitmap)
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    fun centerCrop(source: Bitmap, targetWidth: Int, targetHeight: Int): Bitmap {
        val srcW = source.width
        val srcH = source.height
        val scale = maxOf(targetWidth.toFloat() / srcW, targetHeight.toFloat() / srcH)
        val scaledW = (srcW * scale).toInt().coerceAtLeast(1)
        val scaledH = (srcH * scale).toInt().coerceAtLeast(1)
        val left = (scaledW - targetWidth) / 2
        val top = (scaledH - targetHeight) / 2
        val out = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val scaled = Bitmap.createScaledBitmap(source, scaledW, scaledH, true)
        canvas.drawBitmap(
            scaled,
            Rect(left, top, left + targetWidth, top + targetHeight),
            Rect(0, 0, targetWidth, targetHeight),
            null
        )
        if (scaled !== source && !scaled.isRecycled) scaled.recycle()
        return out
    }
}
