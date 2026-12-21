package com.fgcam.app.domain.model

enum class DeviceTier(val label: String) {
    LOW_RAM("LOW_RAM"),
    STANDARD("STANDARD"),
    HIGH_END("HIGH_END")
}

enum class ThermalLevel(val label: String) {
    NOMINAL("NOMINAL"),
    MODERATE("MODERATE"),
    CRITICAL("CRITICAL")
}
