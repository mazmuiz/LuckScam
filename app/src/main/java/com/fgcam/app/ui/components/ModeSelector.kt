package com.fgcam.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    onLutClick: () -> Unit = {},
    liveEnabled: Boolean = false,
    onLiveClick: () -> Unit = {}
) {
    val selected = when (selectedMode) {
        CameraMode.FOTO, CameraMode.PRO, CameraMode.NIGHT -> "KAMERA"
        CameraMode.VIDEO -> "VIDEO"
        CameraMode.PORTRAIT -> "FOTO"
        CameraMode.CINEMATIC -> "SINEMATIK"
        else -> ""
    }
    val tabs = listOf(
        Triple("KAMERA", { onSelectMode(CameraMode.FOTO) }, selected == "KAMERA"),
        Triple("VIDEO", { onSelectMode(CameraMode.VIDEO) }, selected == "VIDEO"),
        Triple("FOTO", { onSelectMode(CameraMode.PORTRAIT) }, selected == "FOTO"),
        Triple("FOTO LIVE", onLiveClick, liveEnabled),
        Triple("SINEMATIK", { onSelectMode(CameraMode.CINEMATIC) }, selected == "SINEMATIK")
    )
    Row(
        modifier = modifier.fillMaxWidth().liquidGlass(cornerRadius = 28.dp)
            .horizontalScroll(rememberScrollState()).padding(horizontal = 5.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEach { (label, action, active) ->
            androidx.compose.foundation.layout.Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f, fill = false)
                    .glassPressable(cornerRadius = 22.dp, active = active, growOnActive = true, onClick = action)
                    .padding(horizontal = 9.dp, vertical = 9.dp)
            ) {
                Text(
                    text = label,
                    style = FgCamTypography.labelSmall,
                    color = if (active) FgCamTextPrimary else FgCamTextSecondary,
                    maxLines = 1
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(3.dp))
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.width(22.dp).height(2.dp)
                        .background(if (active) FgCamTextPrimary else androidx.compose.ui.graphics.Color.Transparent)
                )
            }
        }
    }
}
