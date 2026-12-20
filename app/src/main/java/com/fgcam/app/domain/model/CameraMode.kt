package com.fgcam.app.domain.model

enum class CameraMode(val displayName: String, val badgeText: String?) {
    FOTO("FOTO", null),
    VIDEO("VIDEO", null),
    PRO("PRO", "PRO"),
    CINEMATIC("CINEMATIC", "CINEMA 24fps"),
    PORTRAIT("PORTRAIT", "PORTRAIT"),
    NIGHT("NIGHT", "NIGHT"),
    LIVE_PHOTO("LIVE", "LIVE")
}

enum class VideoResolution(val label: String) {
    HD_720("720p"),
    FHD_1080("1080p"),
    UHD_4K("4K")
}

enum class GridStyle(val label: String) {
    OFF("OFF"),
    THIRDS("3x3"),
    FOUR_BY_FOUR("4x4"),
    CENTER_CROSS("SILANG")
}

enum class FlashMode(val label: String) {
    OFF("OFF"),
    AUTO("AUTO"),
    ON("ON")
}

enum class AspectRatioMode(val label: String, val ratio: Float) {
    RATIO_4_3("4:3", 4f / 3f),
    RATIO_16_9("16:9", 16f / 9f),
    RATIO_CINEMA("2.39:1", 2.39f)
}

enum class TimerSeconds(val seconds: Int, val label: String) {
    OFF(0, "OFF"),
    SEC_3(3, "3s"),
    SEC_5(5, "5s"),
    SEC_10(10, "10s")
}

