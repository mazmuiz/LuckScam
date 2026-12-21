package com.fgcam.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.fgcam.app.domain.model.CameraMode
import com.fgcam.app.ui.theme.FgCamTextPrimary
import com.fgcam.app.ui.theme.FgCamTextSecondary
import com.fgcam.app.ui.theme.FgCamTypography

/**
 * Bottom mode row in the reference style: plain text labels, the active
 * mode sits on a soft glass pill with a small dot beneath it.
 */
@Composable
fun ModeSelector(
    selectedMode: CameraMode,
    onSelectMode: (CameraMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val modes = listOf(
        CameraMode.VIDEO to "VIDEO",
        CameraMode.FOTO to "FOTO",
        CameraMode.PORTRAIT to "POTRET",
        CameraMode.CINEMATIC to "CINEMATIC",
        CameraMode.PRO to "PRO"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        modes.forEach { (mode, label) ->
            val active = selectedMode == mode ||
                (mode == CameraMode.FOTO && (selectedMode == CameraMode.LIVE_PHOTO || selectedMode == CameraMode.NIGHT))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .glassPressable(cornerRadius = 20.dp, active = active, growOnActive = false) { onSelectMode(mode) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = label,
                    style = FgCamTypography.labelMedium,
                    color = if (active) FgCamTextPrimary else FgCamTextSecondary,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .background(if (active) FgCamTextPrimary else Color.Transparent, CircleShape)
                )
            }
        }
    }
}
