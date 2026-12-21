package com.fgcam.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.fgcam.app.domain.model.GridStyle
import com.fgcam.app.ui.theme.FgCamTextPrimary

/** Garis bantu di atas preview. Tidak mempengaruhi hasil foto atau video. */
@Composable
fun GridOverlay(style: GridStyle, modifier: Modifier = Modifier) {
    if (style == GridStyle.OFF) return
    Canvas(modifier = modifier.fillMaxSize()) {
        val color = FgCamTextPrimary.copy(alpha = 0.16f)
        val w = size.width
        val h = size.height
        when (style) {
            GridStyle.THIRDS -> drawLines(color, 3, w, h)
            GridStyle.FOUR_BY_FOUR -> drawLines(color, 4, w, h)
            GridStyle.CENTER_CROSS -> {
                drawLine(color, Offset(w / 2f, 0f), Offset(w / 2f, h), strokeWidth = 1f)
                drawLine(color, Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = 1f)
            }
            GridStyle.OFF -> Unit
        }
    }
}

private fun DrawScope.drawLines(color: androidx.compose.ui.graphics.Color, parts: Int, w: Float, h: Float) {
    for (i in 1 until parts) {
        val x = w * i / parts
        val y = h * i / parts
        drawLine(color, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
        drawLine(color, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
    }
}
