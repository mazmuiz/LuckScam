package com.fgcam.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.fgcam.app.ui.theme.FgCamAccent
import com.fgcam.app.ui.theme.FgCamTextPrimary
import com.fgcam.app.ui.theme.FgCamTypography
import kotlin.math.abs

/** Geser satu jari ke kiri (+1) atau kanan (-1). Cubit zoom diabaikan. */
@Composable
fun Modifier.swipeModes(onSwipe: (Int) -> Unit): Modifier {
    val callback by rememberUpdatedState(onSwipe)
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var multi = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.changes.size > 1) multi = true
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                    val d = change.position - down.position
                    if (!multi && abs(d.x) > 64.dp.toPx() && abs(d.x) > 2 * abs(d.y)) {
                        change.consume()
                        callback(if (d.x < 0) 1 else -1)
                    }
                    break
                }
            }
        }
    }
}

@Composable
fun ModeSelector(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().swipeModes { onSelect(selectedIndex + it) },
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        listOf("VIDEO", "FOTO", "LIVE", "PRO", "POTRET").forEachIndexed { index, label ->
            val active = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (active) FgCamAccent else Color.Transparent)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = FgCamTypography.labelSmall,
                    color = if (active) Color.Black else FgCamTextPrimary,
                    maxLines = 1
                )
            }
        }
    }
}
