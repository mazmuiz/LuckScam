package com.fgcam.app.domain.model

/** Pilihan stabilisasi tunggal. Dipetakan ke flag yang sudah ada di CameraSettings. */
enum class StabilizationMode(val label: String) {
    OFF("MATI"),
    STANDARD("STANDAR"),
    ACTION("AKSI"),
    CINEMATIC("SINEMATIK"),
    OIS("OIS");

    companion object {
        fun apply(base: CameraSettings, mode: StabilizationMode): CameraSettings = when (mode) {
            OFF -> base.copy(
                eisEnabled = false, oisEnabled = false,
                antiShakeEnabled = false, walkingStabilizationEnabled = false
            )
            STANDARD -> base.copy(
                eisEnabled = true, oisEnabled = false,
                antiShakeEnabled = false, walkingStabilizationEnabled = false
            )
            ACTION -> base.copy(
                eisEnabled = true, oisEnabled = false,
                antiShakeEnabled = true, walkingStabilizationEnabled = false
            )
            CINEMATIC -> base.copy(
                eisEnabled = true, oisEnabled = false,
                antiShakeEnabled = false, walkingStabilizationEnabled = true
            )
            OIS -> base.copy(
                eisEnabled = false, oisEnabled = true,
                antiShakeEnabled = false, walkingStabilizationEnabled = false
            )
        }

        /** Mode yang sesuai dengan flag saat ini. */
        fun detect(s: CameraSettings): StabilizationMode = when {
            s.walkingStabilizationEnabled -> CINEMATIC
            s.antiShakeEnabled -> ACTION
            s.eisEnabled -> STANDARD
            s.oisEnabled -> OIS
            else -> OFF
        }
    }
}
