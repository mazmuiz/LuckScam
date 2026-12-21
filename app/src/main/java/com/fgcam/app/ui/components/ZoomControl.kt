package com.fgcam.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fgcam.app.ui.theme.FgCamAccent
import com.fgcam.app.ui.theme.FgCamTextPrimary
import com.fgcam.app.ui.theme.FgCamTypography
import kotlin.math.abs

@Composable
fun ZoomControl(
    zoomRatio: Float,
    onSelectZoom: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val presets = remember { listOf(1.0f to "1x", 2.0f to "2x", 5.0f to "5x") }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for ((value, label) in presets) {
            val active = abs(zoomRatio - value) < 0.25f
            val color by animateColorAsState(
                targetValue = if (active) FgCamAccent else FgCamTextPrimary,
                animationSpec = tween(durationMillis = 250),
                label = "zoomColor"
            )
            Text(
                text = label,
                style = FgCamTypography.labelSmall,
                color = color,
                maxLines = 1,
                modifier = Modifier
                    .glassPressable(cornerRadius = 50.dp, active = active) { onSelectZoom(value) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
    }
}
