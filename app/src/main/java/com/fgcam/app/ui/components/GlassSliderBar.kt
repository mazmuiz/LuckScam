package com.fgcam.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp

/**
 * Slider gaya kaca: jalur translusen, isian kuning bergradasi,
 * thumb putih bulat dengan bayangan dan kilau. Bisa diketuk dan digeser.
 */
@Composable
fun GlassSliderBar(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f
) {
    var widthPx by remember { mutableStateOf(1f) }
    val min = valueRange.start
    val span = (valueRange.endInclusive - min).coerceAtLeast(1e-6f)
    val fraction = ((value - min) / span).coerceIn(0f, 1f)

    fun fromX(x: Float): Float = min + (x / widthPx).coerceIn(0f, 1f) * span

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(valueRange) {
                detectTapGestures { onValueChange(fromX(it.x)) }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onValueChange(fromX(change.position.x))
                }
            }
    ) {
        val cy = size.height / 2f
        val trackH = 6.dp.toPx()
        val radius = 14.dp.toPx()
        val thumbX = (size.width * fraction).coerceIn(radius, size.width - radius)
        val corner = CornerRadius(trackH / 2f)

        // Jalur kaca
        drawRoundRect(
            color = Color(0x33FFFFFF),
            topLeft = Offset(0f, cy - trackH / 2f),
            size = Size(size.width, trackH),
            cornerRadius = corner
        )
        // Isian kuning
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF7AB8F5), Color(0xFF7AB8F5))),
            topLeft = Offset(0f, cy - trackH / 2f),
            size = Size(thumbX, trackH),
            cornerRadius = corner
        )
        // Bayangan thumb
        drawCircle(
            color = Color(0x66000000),
            radius = radius,
            center = Offset(thumbX, cy + 2.dp.toPx())
        )
        // Thumb putih dengan kilau
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color(0xFFDADFE6)),
                center = Offset(thumbX - radius * 0.3f, cy - radius * 0.3f),
                radius = radius * 1.6f
            ),
            radius = radius,
            center = Offset(thumbX, cy)
        )
        // Garis tepi tipis
        drawCircle(
            color = Color(0x55FFFFFF),
            radius = radius,
            center = Offset(thumbX, cy),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}
