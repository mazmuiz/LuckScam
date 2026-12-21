package com.fgcam.app.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.fgcam.app.domain.model.CameraSettings
import com.fgcam.app.camera.ZebraClippingStats
import com.fgcam.app.ui.components.GlassToggle
import com.fgcam.app.ui.components.liquidGlass
import com.fgcam.app.ui.theme.FgCamTextPrimary
import com.fgcam.app.ui.theme.FgCamTextSecondary
import com.fgcam.app.ui.theme.FgCamTypography
import kotlin.math.roundToInt

@Composable
fun ProModeOverlay(
    settings: CameraSettings,
    zebraStats: ZebraClippingStats,
    onIsoChange: (Int) -> Unit,
    onShutterChange: (Long) -> Unit,
    onWhiteBalanceChange: (Int) -> Unit,
    onFocusDistanceChange: (Float) -> Unit,
    onZebraToggle: (Boolean) -> Unit,
    onExposureChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(cornerRadius = 28.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "OVER %.1f%% | UNDER %.1f%%".format(
                    zebraStats.overExposurePercent,
                    zebraStats.underExposurePercent
                ),
                style = FgCamTypography.labelSmall,
                color = FgCamTextSecondary
            )
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(40.dp)) {
            val bins = zebraStats.histogramBins
            if (bins.isNotEmpty()) {
                val barWidth = size.width / bins.size.toFloat()
                for (i in bins.indices) {
                    val h = (bins[i] * size.height).coerceAtLeast(2f)
                    drawRect(
                        color = Color(0xAAFFFFFF),
                        topLeft = Offset(i * barWidth, size.height - h),
                        size = Size(barWidth * 0.82f, h)
                    )
                }
            }
        }
        ProParamRow(
            title = "ISO",
            valueText = "ISO ${settings.proIso}",
            value = settings.proIso.toFloat(),
            valueRange = 100f..3200f,
            ticks = listOf("100", "200", "400", "800", "1600"),
            onValueChange = { onIsoChange(it.roundToInt()) }
        )
        ProParamRow(
            title = "Shutter Speed",
            valueText = "1/${(1_000_000_000L / settings.proShutterNs.coerceAtLeast(1L)).coerceAtLeast(1L)}s",
            value = (settings.proShutterNs / 1_000_000f).coerceIn(1f, 250f),
            valueRange = 1f..250f,
            ticks = listOf("1/4000", "1/1000", "1/250", "1/60", "1/15"),
            onValueChange = { ms -> onShutterChange((ms * 1_000_000L).toLong()) }
        )
        ProParamRow(
            title = "WB",
            valueText = "${settings.proWhiteBalanceK}K",
            value = settings.proWhiteBalanceK.toFloat(),
            valueRange = 2800f..7500f,
            ticks = listOf("2300K", "4200K", "5600K", "7000K"),
            onValueChange = { onWhiteBalanceChange(it.roundToInt()) }
        )
        ProParamRow(
            title = "Focus",
            valueText = "%.2f".format(settings.proFocusDistance),
            value = settings.proFocusDistance,
            valueRange = 0f..1f,
            ticks = emptyList(),
            onValueChange = onFocusDistanceChange
        )
        ProParamRow(
            title = "EV",
            valueText = "%+.1f".format(settings.exposureEv),
            value = settings.exposureEv,
            valueRange = -2f..2f,
            ticks = listOf("-2", "-1", "0", "+1", "+2"),
            onValueChange = onExposureChange
        )

        GlassToggle(
            title = "Zebra Clipping",
            statusBadge = if (settings.zebraEnabled) "ON" else "OFF",
            checked = settings.zebraEnabled,
            onCheckedChange = onZebraToggle
        )
    }
}

@Composable
private fun ProParamRow(
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    ticks: List<String>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, style = FgCamTypography.labelMedium, color = FgCamTextPrimary)
            Text(text = valueText, style = FgCamTypography.labelSmall, color = FgCamTextSecondary)
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = FgCamTextPrimary,
                activeTrackColor = FgCamTextPrimary,
                inactiveTrackColor = Color(0x55FFFFFF)
            )
        )
        if (ticks.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ticks.forEach { t ->
                    Text(text = t, style = FgCamTypography.labelSmall, color = FgCamTextSecondary)
                }
            }
        }
    }
}
