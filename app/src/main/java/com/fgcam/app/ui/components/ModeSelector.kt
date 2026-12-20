package com.fgcam.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fgcam.app.domain.model.CameraMode
import com.fgcam.app.ui.theme.FgCamAccent
import com.fgcam.app.ui.theme.FgCamTextSecondary
import com.fgcam.app.ui.theme.FgCamTypography

@Composable
fun ModeSelector(
    selectedMode: CameraMode,
    onSelectMode: (CameraMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val modes = remember { CameraMode.entries }
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(items = modes, key = { it.name }) { mode ->
            val isSelected = mode == selectedMode
            val textColor by animateColorAsState(
                targetValue = if (isSelected) FgCamAccent else FgCamTextSecondary,
                animationSpec = tween(durationMillis = 250),
                label = "modeTextColor"
            )
            Text(
                text = mode.displayName,
                style = FgCamTypography.labelSmall,
                color = textColor,
                maxLines = 1,
                modifier = Modifier
                    .glassPressable(cornerRadius = 50.dp, active = isSelected) { onSelectMode(mode) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}
