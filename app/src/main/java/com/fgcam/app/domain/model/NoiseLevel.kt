package com.fgcam.app.domain.model

enum class NoiseLevel(val label: String, val levelInt: Int) {
    OFF("OFF", 0),
    LOW("LOW", 1),
    MEDIUM("MEDIUM", 2),
    HIGH("HIGH", 3);

    fun reducedByOne(): NoiseLevel = when (this) {
        OFF -> OFF
        LOW -> OFF
        MEDIUM -> LOW
        HIGH -> MEDIUM
    }
}
