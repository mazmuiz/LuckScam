package com.fgcam.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.fgcam.app.ui.theme.FgCamAccent
import com.fgcam.app.ui.theme.FgCamDanger
import com.fgcam.app.ui.theme.FgCamTextSecondary
import com.fgcam.app.ui.theme.FgCamTypography
import com.fgcam.app.util.AudioLevelMeter
import kotlinx.coroutines.CancellationException

/** Meter audio mikrofon. Menampilkan status jika izin atau mikrofon tidak tersedia. */
@Composable
fun AudioLevelBar(active: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var level by remember { mutableFloatStateOf(0f) }
    var status by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(active) {
        level = 0f
        if (!active) return@LaunchedEffect
        if (!AudioLevelMeter.hasMicPermission(context)) {
            status = "Izin mikrofon belum diberikan"
            return@LaunchedEffect
        }
        status = null
        try {
            AudioLevelMeter.levels().collect { level = it }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            status = "Audio tidak tersedia"
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (status != null) {
            Text(text = status.orEmpty(), style = FgCamTypography.labelSmall, color = FgCamTextSecondary)
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(FgCamTextSecondary.copy(alpha = 0.25f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(level.coerceIn(0f, 1f))
                        .height(4.dp)
                        .background(if (level > 0.9f) FgCamDanger else FgCamAccent)
                )
            }
        }
    }
}
