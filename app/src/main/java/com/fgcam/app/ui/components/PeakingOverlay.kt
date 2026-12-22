package com.fgcam.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import com.fgcam.app.camera.PeakingMask

/** Menandai tepi yang sedang tajam (focus peaking). */
@Composable
fun PeakingOverlay(
    mask: PeakingMask,
    modifier: Modifier = Modifier
) {
    if (mask.points.isEmpty()) return
    val color = Color(0xE6FF3B30)
    Canvas(modifier = modifier.fillMaxSize()) {
        val pts = mask.points
        var i = 0
        while (i + 1 < pts.size) {
            drawRect(
                color = color,
                topLeft = Offset(pts[i] * size.width - 3f, pts[i + 1] * size.height - 3f),
                size = Size(6f, 6f)
            )
            i += 2
        }
    }
}
