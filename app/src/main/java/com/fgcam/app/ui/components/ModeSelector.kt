package com.fgcam.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.fgcam.app.domain.model.CameraMode
import com.fgcam.app.ui.theme.FgCamAccent
import com.fgcam.app.ui.theme.FgCamTextSecondary
import com.fgcam.app.ui.theme.FgCamTypography

private val FloatingGreen = Color(0xFF20C765)
private val FloatingGreenDark = Color(0xFF155C37)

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
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(items = modes, key = { it.name }) { mode ->
            val isSelected = mode == selectedMode
            if (mode == CameraMode.FOTO || mode == CameraMode.VIDEO) {
                val container by animateColorAsState(
                    targetValue = if (isSelected) FloatingGreen else FloatingGreenDark,
                    animationSpec = tween(220),
                    label = "photoVideoButton"
                )
                Text(
                    text = mode.displayName,
                    style = FgCamTypography.labelSmall,
                    color = Color.White,
                    maxLines = 1,
                    modifier = Modifier
                        .shadow(if (isSelected) 12.dp else 5.dp, CircleShape)
                        .clip(CircleShape)
                        .background(container)
                        .clickable { onSelectMode(mode) }
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                )
            } else {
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
}
