package com.fgcam.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.fgcam.app.R
import com.fgcam.app.camera.HorizonState
import com.fgcam.app.ui.theme.FgCamDanger
import com.fgcam.app.ui.theme.FgCamTextPrimary
import com.fgcam.app.ui.theme.FgCamWarning

@Composable
fun HorizonLevel(
    horizonState: HorizonState,
    modifier: Modifier = Modifier
) {
    if (!horizonState.isAvailable) return

    val animatedAngle by animateFloatAsState(
        targetValue = -horizonState.rollDegrees,
        animationSpec = tween(durationMillis = 80),
        label = "horizonRoll"
    )
    val levelColor = when {
        horizonState.deviationDegrees < 2f -> FgCamTextPrimary
        horizonState.deviationDegrees <= 5f -> FgCamWarning
        else -> FgCamDanger
    }
    val cd = stringResource(id = R.string.cd_horizon_level)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = cd }
    ) {
        val w = size.width
        val h = size.height

        val center = Offset(w / 2f, h / 2f)
        val halfSpan = w * 0.14f
        rotate(degrees = animatedAngle, pivot = center) {
            drawLine(
                color = levelColor,
                start = Offset(center.x - halfSpan, center.y),
                end = Offset(center.x + halfSpan, center.y),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
        }
    }
}
