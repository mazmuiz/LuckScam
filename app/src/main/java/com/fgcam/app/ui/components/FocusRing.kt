package com.fgcam.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.fgcam.app.camera.FocusUiState
import com.fgcam.app.ui.theme.FgCamAccent
import kotlin.math.roundToInt

@Composable
fun FocusRing(
    focusState: FocusUiState,
    viewWidthPx: Float,
    viewHeightPx: Float,
    modifier: Modifier = Modifier
) {
    val point = focusState.point ?: return
    val scale by animateFloatAsState(
        targetValue = if (focusState.isFocusing) 1.0f else 1.25f,
        animationSpec = tween(durationMillis = 200),
        label = "focusRingScale"
    )
    val ringSize = 68.dp
    val density = LocalDensity.current
    val halfRingPx = with(density) { (ringSize / 2).toPx() }
    val pxX = (point.x * viewWidthPx - halfRingPx).roundToInt()
    val pxY = (point.y * viewHeightPx - halfRingPx).roundToInt()

    AnimatedVisibility(
        visible = true,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(200)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(pxX, pxY) }
                .size(ringSize)
                .scale(scale)
                .border(width = 2.dp, color = FgCamAccent, shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (focusState.isLocked) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = FgCamAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
