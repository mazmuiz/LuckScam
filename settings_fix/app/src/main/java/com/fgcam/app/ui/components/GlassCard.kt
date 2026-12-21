package com.fgcam.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Liquid-glass surface built from translucent layered gradients, a soft shadow,
 * a bright upper rim and a subtle specular highlight. It intentionally avoids
 * pretending to provide backdrop blur on Android versions where Compose cannot.
 */
fun Modifier.liquidGlass(
    cornerRadius: Dp = 22.dp,
    blurRadiusPx: Float = 20f,
    activeGlow: Boolean = false
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    val tint = if (activeGlow) Color(0xFF7AB8F5) else Color(0xFFB8D9FF)
    val fill = Brush.linearGradient(
        colors = if (activeGlow) {
            listOf(Color(0x559BD5FF), Color(0x252A91A0), Color(0x6603060B))
        } else {
            listOf(Color(0x30FFFFFF), Color(0x14D8EEFF), Color(0x6603060B))
        }
    )
    val rim = Brush.verticalGradient(
        colors = listOf(
            if (activeGlow) Color(0xD69BD5FF) else Color(0x99FFFFFF),
            if (activeGlow) Color(0x559BD5FF) else Color(0x228DB9D8),
            Color(0x1AFFFFFF)
        )
    )
    return this
        .shadow(if (activeGlow) 16.dp else 10.dp, shape, clip = false)
        .clip(shape)
        .background(Color(0x18000000))
        .background(fill)
        .border(if (activeGlow) 1.4.dp else 1.dp, rim, shape)
        .background(
            Brush.verticalGradient(
                0f to Color(0x20FFFFFF),
                0.10f to Color(0x0EFFFFFF),
                0.45f to Color.Transparent,
                1f to Color(0x26000000)
            )
        )
}

@Composable
fun Modifier.glassPressable(
    cornerRadius: Dp = 16.dp,
    active: Boolean = false,
    growOnActive: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.96f
            active && growOnActive -> 1.025f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "glassScale"
    )
    return this
        .scale(scale)
        .liquidGlass(cornerRadius = cornerRadius, activeGlow = active)
        .clickable(
            interactionSource = interaction,
            indication = null,
            role = Role.Button,
            onClick = onClick
        )
}

@Composable
fun GlassBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    activeGlow: Boolean = false,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit
) {
    androidx.compose.foundation.layout.Box(
        modifier = modifier.liquidGlass(cornerRadius = cornerRadius, activeGlow = activeGlow),
        content = content
    )
}
