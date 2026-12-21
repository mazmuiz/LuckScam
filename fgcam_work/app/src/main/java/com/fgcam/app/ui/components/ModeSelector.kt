package com.fgcam.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.fgcam.app.domain.model.CameraMode
import com.fgcam.app.ui.theme.FgCamTextPrimary
import com.fgcam.app.ui.theme.FgCamTextSecondary
import com.fgcam.app.ui.theme.FgCamTypography

@Composable
fun ModeSelector(
    selectedMode: CameraMode,
    onSelectMode: (CameraMode) -> Unit,
    modifier: Modifier = Modifier,
    onLutClick: () -> Unit = {}
) {
    val tabs = listOf(
        Triple("KAMERA", CameraMode.FOTO, selectedMode == CameraMode.FOTO || selectedMode == CameraMode.PRO || selectedMode == CameraMode.NIGHT),
        Triple("VIDEO", CameraMode.VIDEO, selectedMode == CameraMode.VIDEO || selectedMode == CameraMode.CINEMATIC),
        Triple("FOTO", CameraMode.PORTRAIT, selectedMode == CameraMode.PORTRAIT)
    )
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50.dp))
            .background(Color(0xCC111315))
            .border(1.dp, Color(0x668C969B), RoundedCornerShape(50.dp))
            .horizontalScroll(rememberScrollState())
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEach { (label, mode, active) ->
            val color by animateColorAsState(
                targetValue = if (active) FgCamTextPrimary else FgCamTextSecondary,
                animationSpec = tween(220),
                label = "cameraModeColor"
            )
            Text(
                text = label,
                style = FgCamTypography.labelMedium,
                color = color,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(50.dp))
                    .then(if (active) Modifier
                        .background(Color(0x44FFFFFF))
                        .border(1.dp, Color(0x88FFFFFF), RoundedCornerShape(50.dp)) else Modifier)
                    .glassPressable(cornerRadius = 50.dp, active = active, growOnActive = false) {
                        onSelectMode(mode)
                    }
                    .padding(horizontal = 17.dp, vertical = 10.dp)
            )
        }
        Text(
            text = "LUT",
            style = FgCamTypography.labelMedium,
            color = FgCamTextPrimary,
            maxLines = 1,
            modifier = Modifier
                .glassPressable(cornerRadius = 50.dp, active = false, growOnActive = false, onClick = onLutClick)
                .padding(horizontal = 17.dp, vertical = 10.dp)
        )
    }
}
