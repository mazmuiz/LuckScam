package com.fgcam.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.fgcam.app.ui.theme.FgCamTextSecondary
import com.fgcam.app.ui.theme.FgCamTypography
import kotlin.math.abs

/**
 * Zoom row in the reference style: dark glass pill, the active ratio is
 * highlighted in amber on a round glass chip.
 */
@Composable
fun ZoomControl(
    zoomRatio: Float,
    onSelectZoom: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val presets = remember { listOf(1.0f to "1x", 2.0f to "2x", 5.0f to "5x") }
    val amber = Color(0xFFFFD60A)
    Row(
        modifier = modifier
            .glassPressable(cornerRadius = 30.dp, active = false, growOnActive = false) {}
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        presets.forEach { (value, label) ->
            val active = abs(zoomRatio - value) < 0.12f
            Box(
                modifier = Modifier
                    .size(if (active) 40.dp else 34.dp)
                    .background(if (active) Color(0x33FFFFFF) else Color.Transparent, CircleShape)
                    .glassPressable(cornerRadius = 20.dp, active = active, growOnActive = false) { onSelectZoom(value) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = FgCamTypography.labelMedium,
                    color = if (active) amber else FgCamTextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}
