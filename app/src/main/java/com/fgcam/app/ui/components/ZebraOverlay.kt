package com.fgcam.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.fgcam.app.R
import com.fgcam.app.camera.ZebraClippingStats

@Composable
fun ZebraOverlay(
    stats: ZebraClippingStats,
    modifier: Modifier = Modifier
) {
    val hasOver = stats.overExposurePercent > 0.5f
    val hasUnder = stats.underExposurePercent > 0.5f
    if (!hasOver && !hasUnder) return

    val cd = stringResource(id = R.string.cd_zebra_clipping)
    val overColor = Color(0x55E57373)
    val underColor = Color(0x5564B5F6)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = cd }
    ) {
        val step = 28f
        val maxDim = size.width + size.height
        var pos = -size.height
        while (pos < maxDim) {
            if (hasOver) {
                drawLine(
                    color = overColor,
                    start = Offset(pos, 0f),
                    end = Offset(pos + size.height, size.height),
                    strokeWidth = 3f
                )
            }
            if (hasUnder) {
                drawLine(
                    color = underColor,
                    start = Offset(pos + size.height, 0f),
                    end = Offset(pos, size.height),
                    strokeWidth = 2f
                )
            }
            pos += step
        }
    }
}
