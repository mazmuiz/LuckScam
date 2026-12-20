package com.fgcam.app.camera

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Progres penyimpanan: null = tidak aktif, -1 = tak tentu, 0..1 = persentase. */
object SaveProgress {
    private val _state = MutableStateFlow<Float?>(null)
    val state: StateFlow<Float?> = _state.asStateFlow()

    fun set(value: Float?) {
        _state.value = value
    }
}
