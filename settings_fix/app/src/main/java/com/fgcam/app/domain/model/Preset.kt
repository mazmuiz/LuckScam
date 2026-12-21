package com.fgcam.app.domain.model

data class Preset(
    val id: Long = 0L,
    val name: String,
    val isBuiltIn: Boolean = false,
    val settings: CameraSettings
)
