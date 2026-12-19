package com.fgcam.app.camera

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EisStatusState(
    val eisSupported: Boolean = false,
    val oisSupported: Boolean = false,
    val eisActive: Boolean = false,
    val oisActive: Boolean = false
) {
    val badgeLabel: String
        get() = when {
            !eisSupported && !oisSupported -> "EIS N/A"
            eisActive -> "EIS ON"
            oisActive -> "OIS ON"
            else -> "EIS OFF"
        }
}

class EisIndicatorController {
    private val _status = MutableStateFlow(EisStatusState())
    val status: StateFlow<EisStatusState> = _status.asStateFlow()

    fun updateCapabilities(eisSupported: Boolean, oisSupported: Boolean) {
        _status.value = _status.value.copy(
            eisSupported = eisSupported,
            oisSupported = oisSupported
        )
    }

    fun updateActive(eisActive: Boolean, oisActive: Boolean) {
        _status.value = _status.value.copy(
            eisActive = eisActive && _status.value.eisSupported,
            oisActive = oisActive && _status.value.oisSupported
        )
    }
}
