package com.fgcam.app.ui.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.fgcam.app.camera.ZebraClippingStats
import com.fgcam.app.domain.model.CameraSettings
import com.fgcam.app.ui.components.GlassSlider
import com.fgcam.app.ui.components.GlassToggle
import com.fgcam.app.ui.components.liquidGlass
import com.fgcam.app.ui.theme.FgCamAccent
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
            .liquidGlass(cornerRadius = 16.dp)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "PRO CONTROLS",
                style = FgCamTypography.labelSmall,
                color = FgCamAccent
            )
            Text(
                text = "OVER %.1f%% | UNDER %.1f%%".format(
                    zebraStats.overExposurePercent,
                    zebraStats.underExposurePercent
                ),
                style = FgCamTypography.labelSmall,
                color = FgCamTextSecondary
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            val bins = zebraStats.histogramBins
            if (bins.isNotEmpty()) {
                val barWidth = size.width / bins.size.toFloat()
                for (i in bins.indices) {
                    val h = (bins[i] * size.height).coerceAtLeast(2f)
                    drawRect(
                        color = FgCamAccent.copy(alpha = 0.75f),
                        topLeft = Offset(i * barWidth, size.height - h),
                        size = Size(barWidth * 0.82f, h)
                    )
                }
            }
        }

        GlassSlider(
            label = "CAHAYA / EV",
            hint = "Turunkan EV untuk mengurangi area terlalu terang dan pantulan yang tampak putih.",
            valueText = "%+.1f EV".format(settings.exposureEv),
            value = settings.exposureEv,
            valueRange = -2f..2f,
            onValueChange = onExposureChange
        )

        GlassSlider(
            label = "ISO",
            hint = "Kepekaan sensor. Makin tinggi makin terang, tapi makin berisik.",
            valueText = "ISO ${settings.proIso}",
            value = settings.proIso.toFloat(),
            valueRange = 100f..3200f,
            onValueChange = { onIsoChange(it.roundToInt()) }
        )

        GlassSlider(
            label = "SHUTTER",
            hint = "Kecepatan rana. Makin cepat menghentikan gerakan, tapi makin gelap.",
            valueText = "1/${(1_000_000_000L / settings.proShutterNs.coerceAtLeast(1L)).coerceAtLeast(1L)}s",
            value = (settings.proShutterNs / 1_000_000f).coerceIn(1f, 250f),
            valueRange = 1f..250f,
            onValueChange = { ms -> onShutterChange((ms * 1_000_000L).toLong()) }
        )

        GlassSlider(
            label = "WB",
            hint = "Suhu warna cahaya. Geser untuk mengatur kehangatan gambar.",
            valueText = "${settings.proWhiteBalanceK}K",
            value = settings.proWhiteBalanceK.toFloat(),
            valueRange = 2800f..7500f,
            onValueChange = { onWhiteBalanceChange(it.roundToInt()) }
        )

        GlassSlider(
            label = "FOCUS",
            hint = "Fokus manual. Geser ke kiri untuk objek dekat, ke kanan untuk jauh.",
            valueText = "%.2f".format(settings.proFocusDistance),
            value = settings.proFocusDistance,
            valueRange = 0f..1f,
            onValueChange = onFocusDistanceChange
        )

        GlassToggle(
            title = "Zebra Clipping",
            statusBadge = if (settings.zebraEnabled) "ON" else "OFF",
            checked = settings.zebraEnabled,
            onCheckedChange = onZebraToggle
        )
    }
}
