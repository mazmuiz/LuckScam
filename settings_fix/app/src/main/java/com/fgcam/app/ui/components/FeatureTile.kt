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

private val TileShape = RoundedCornerShape(22.dp)
private val TileFill = Color(0x18000000)
private val TileBorder = Color(0x33FFFFFF)

/**
 * Kartu fitur: judul, penjelasan fungsi, dan status (AKTIF/NONAKTIF).
 * Aktif berwarna kuning hangat dengan garis tepi kuning.
 */
@Composable
fun FeatureTile(
    title: String,
    description: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    status: String? = null
) {
    val border by animateColorAsState(
        targetValue = if (active) Color(0xAA9BD5FF) else TileBorder,
        animationSpec = tween(durationMillis = 250),
        label = "tileBorder"
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
             .glassPressable(cornerRadius = 22.dp, active = active, onClick = onClick)
            .border(1.dp, border, TileShape)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = FgCamTypography.labelMedium,
            color = if (active) FgCamAccent else FgCamTextPrimary,
            maxLines = 1
        )
        Text(
            text = description,
            style = FgCamTypography.labelSmall,
            color = FgCamTextSecondary,
            maxLines = 3
        )
        if (!status.isNullOrBlank()) {
            Text(
                text = status,
                style = FgCamTypography.labelSmall,
                color = if (active) FgCamAccent else FgCamTextSecondary,
                maxLines = 1
            )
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
