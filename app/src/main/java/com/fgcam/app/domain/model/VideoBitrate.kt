package com.fgcam.app.domain.model

enum class VideoBitrate(val mbps: Int, val label: String) {
    LOW(8, "Low 8 Mbps"),
    MEDIUM(16, "Medium 16 Mbps"),
    HIGH(32, "High 32 Mbps");

    val bytesPerSecond: Int get() = mbps * 1_000_000 / 8
    val estimatedMbPerMinute: Int get() = (mbps * 60) / 8
}
