package com.fgcam.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.fgcam.app.domain.model.CameraMode
import com.fgcam.app.ui.theme.FgCamTextPrimary
import com.fgcam.app.ui.theme.FgCamTextSecondary
import com.fgcam.app.ui.theme.FgCamTypography

@Composable
fun ModeSelector(
    selectedMode: CameraMode,
    onSelectMode: (CameraMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val modes = listOf(
        CameraMode.PRO to "PRO",
        CameraMode.VIDEO to "VIDEO",
        CameraMode.FOTO to "FOTO",
        CameraMode.PORTRAIT to "POTRET",
        CameraMode.CINEMATIC to "CINEMATIC"
    )
    Row(
        modifier = modifier
            .liquidGlass(cornerRadius = 30.dp)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 5.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        modes.forEach { (mode, label) ->
            val active = when (mode) {
                CameraMode.FOTO -> selectedMode == CameraMode.FOTO || selectedMode == CameraMode.LIVE_PHOTO || selectedMode == CameraMode.NIGHT
                else -> selectedMode == mode
            }
            val textColor by animateColorAsState(
                targetValue = if (active) FgCamTextPrimary else FgCamTextSecondary,
                animationSpec = tween(180),
                label = "cameraModeColor"
            )
            Text(
                text = label,
                style = FgCamTypography.labelMedium,
                color = textColor,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .then(
                        if (active) Modifier.liquidGlass(cornerRadius = 24.dp, activeGlow = true)
                        else Modifier
                    )
                    .glassPressable(cornerRadius = 24.dp, active = active, growOnActive = false) {
                        onSelectMode(mode)
                    }
                    .padding(horizontal = 17.dp, vertical = 11.dp)
            )
        }
    }
}
