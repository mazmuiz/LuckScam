package com.fgcam.app.processing

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader

/**
 * Membungkus foto dengan bingkai liquid glass:
 * latar buram dari foto itu sendiri, lapisan kaca tipis, sudut membulat,
 * garis tepi terang, dan kilau di bagian atas.
 */
object GlassFrame {

    fun wrap(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val m = (maxOf(w, h) * 0.04f).toInt().coerceAtLeast(8)
        val outW = w + m * 2
        val outH = h + m * 2
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // 1. Latar buram: foto diperkecil lalu diperbesar lagi (blur murah)
        val small = Bitmap.createScaledBitmap(
            src,
            (outW / 24).coerceAtLeast(2),
            (outH / 24).coerceAtLeast(2),
            true
        )
        val blurred = Bitmap.createScaledBitmap(small, outW, outH, true)
        canvas.drawBitmap(blurred, 0f, 0f, null)
        if (small !== src) small.recycle()
        if (blurred !== small) blurred.recycle()

        // 2. Lapisan kaca tipis di atas latar
        canvas.drawRect(
            0f, 0f, outW.toFloat(), outH.toFloat(),
            Paint().apply { color = Color.argb(70, 255, 255, 255) }
        )

        // 3. Foto dengan sudut membulat
        val radius = m * 1.4f
        val photoRect = RectF(m.toFloat(), m.toFloat(), (m + w).toFloat(), (m + h).toFloat())
        val clip = Path().apply { addRoundRect(photoRect, radius, radius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clip)
        canvas.drawBitmap(src, m.toFloat(), m.toFloat(), null)

        // 4. Kilau di bagian atas foto
        val gloss = Paint().apply {
            shader = LinearGradient(
                0f, photoRect.top,
                0f, photoRect.top + h * 0.35f,
                Color.argb(90, 255, 255, 255),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(photoRect, gloss)
        canvas.restore()

        // 5. Garis tepi kaca
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = m * 0.25f
            color = Color.argb(170, 255, 255, 255)
        }
        canvas.drawRoundRect(photoRect, radius, radius, rim)

        return out
    }
}
