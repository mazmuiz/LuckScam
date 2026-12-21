package com.fgcam.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.fgcam.app.ui.theme.FgCamAccent
import com.fgcam.app.ui.theme.FgCamBackground
import com.fgcam.app.ui.theme.FgCamTextPrimary
import com.fgcam.app.ui.theme.FgCamTextSecondary
import com.fgcam.app.ui.theme.FgCamTypography

@Composable
fun GlassToggle(
    title: String,
    statusBadge: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbX by animateDpAsState(
        targetValue = if (checked) 24.dp else 2.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "toggleThumb"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) FgCamAccent else Color(0x33FFFFFF),
        animationSpec = tween(durationMillis = 250),
        label = "toggleTrack"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) FgCamBackground else FgCamTextPrimary,
        animationSpec = tween(durationMillis = 250),
        label = "toggleThumbColor"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .glassPressable(cornerRadius = 14.dp, active = checked) { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                style = FgCamTypography.bodyMedium,
                color = FgCamTextPrimary
            )
            if (!statusBadge.isNullOrBlank()) {
                Text(
                    text = statusBadge.uppercase(),
                    style = FgCamTypography.labelSmall,
                    color = if (checked) FgCamAccent else FgCamTextSecondary
                )
            }
        }
        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 26.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(trackColor)
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbX, y = 2.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
    }
}
