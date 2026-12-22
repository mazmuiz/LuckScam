package com.fgcam.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import com.fgcam.app.ui.theme.FgCamTextPrimary
import com.fgcam.app.ui.theme.FgCamTextSecondary
import com.fgcam.app.ui.theme.FgCamTypography

/** Tombol kotak sudut tumpul: nama fitur dan statusnya. Aktif berwarna amber. */
@Composable
fun FeatureTile(
    title: String,
    description: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    status: String? = null
) {
    val fill by animateColorAsState(
        targetValue = if (active) FgCamAccent else Color(0xFF19191C),
        animationSpec = tween(durationMillis = 200),
        label = "tileFill"
    )
    val ink = if (active) Color.Black else FgCamTextPrimary
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(100.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(fill)
            .clickable(onClickLabel = description, onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = title, style = FgCamTypography.labelSmall, color = ink, maxLines = 3)
        if (!status.isNullOrBlank()) {
            Text(text = status, style = FgCamTypography.labelMedium, color = ink, maxLines = 1)
        }
    }
}

/** Kartu lebar berisi slider gaya kaca, dengan keterangan fungsi di bawah label. */
@Composable
fun FeatureSliderTile(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    hint: String? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(cornerRadius = 22.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = FgCamTypography.labelMedium, color = FgCamTextPrimary)
            Text(text = valueText, style = FgCamTypography.labelSmall, color = FgCamAccent)
        }
        if (!hint.isNullOrBlank()) {
            Text(text = hint, style = FgCamTypography.labelSmall, color = FgCamTextSecondary)
        }
        GlassSliderBar(value = value, onValueChange = onValueChange, valueRange = valueRange)
    }
}
