package com.fgcam.app.camera

import android.graphics.PointF
import androidx.camera.core.Camera
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.MeteringPointFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.TimeUnit

data class FocusUiState(
    val point: PointF? = null,
    val isLocked: Boolean = false,
    val isFocusing: Boolean = false
)

class FocusController {
    private val _focusState = MutableStateFlow(FocusUiState())
    val focusState: StateFlow<FocusUiState> = _focusState.asStateFlow()

    fun triggerTapFocus(
        camera: Camera?,
        factory: MeteringPointFactory,
        x: Float,
        y: Float,
        normX: Float,
        normY: Float,
        lockPermanent: Boolean = false
    ) {
        if (lockPermanent) {
            _focusState.value = FocusUiState(
                point = PointF(normX, normY),
                isLocked = true,
                isFocusing = true
            )
            val point = factory.createPoint(x, y)
            val action = FocusMeteringAction.Builder(
                point,
                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE or FocusMeteringAction.FLAG_AWB
            ).disableAutoCancel().build()
            camera?.cameraControl?.startFocusAndMetering(action)
            return
        }

        if (_focusState.value.isLocked) {
            unlock()
            return
        }

        _focusState.value = FocusUiState(
            point = PointF(normX, normY),
            isLocked = false,
            isFocusing = true
        )
        val point = factory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(
            point,
            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE or FocusMeteringAction.FLAG_AWB
        ).setAutoCancelDuration(3, TimeUnit.SECONDS).build()
        camera?.cameraControl?.startFocusAndMetering(action)
    }

    fun unlock() {
        _focusState.value = FocusUiState(point = null, isLocked = false, isFocusing = false)
    }
}
