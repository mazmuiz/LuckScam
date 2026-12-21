package com.fgcam.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fgcam.app.ui.theme.FgCamAccent
import com.fgcam.app.ui.theme.FgCamTextPrimary
import com.fgcam.app.ui.theme.FgCamTypography

@Composable
fun GlassButton(
    text: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 50.dp
) {
    val textColor by animateColorAsState(
        targetValue = if (active) FgCamTextPrimary else FgCamTextPrimary.copy(alpha = 0.78f),
        animationSpec = tween(durationMillis = 250),
        label = "glassButtonColor"
    )
    Box(
        modifier = modifier
            .glassPressable(cornerRadius = cornerRadius, active = active, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text.uppercase(),
            style = FgCamTypography.labelSmall,
            color = textColor,
            maxLines = 1
        )
    }
}
