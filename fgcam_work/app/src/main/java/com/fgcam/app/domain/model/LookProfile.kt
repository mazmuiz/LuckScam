package com.fgcam.app.domain.model

/**
 * Profil tampilan. Hanya mengatur angka pemrosesan (warna dan ketajaman),
 * tidak meniru spesifikasi perangkat tertentu.
 */
object LookProfile {

    /** Warna lebih netral dan detail lembut. Tanpa HDR, LUT, atau LOG. */
    fun neutral(base: CameraSettings): CameraSettings = base.copy(
        sharpeningAmount = 0.2f,
        cameraSharpness = 0.3f,
        noiseReduction = NoiseLevel.LOW,
        hdrUltraEnabled = false,
        lutEnabled = false,
        logProfileEnabled = false
    )

    /** Default sesuai kelas perangkat: HP ber-RAM kecil dibuat lebih ringan. */
    fun deviceDefault(base: CameraSettings, tier: DeviceTier): CameraSettings = when (tier) {
        DeviceTier.LOW_RAM -> base.copy(
            sharpeningAmount = 0.15f,
            cameraSharpness = 0.3f,
            noiseReduction = NoiseLevel.LOW,
            hdrUltraEnabled = false
        )
        DeviceTier.STANDARD -> base.copy(
            sharpeningAmount = 0.2f,
            cameraSharpness = 0.3f,
            noiseReduction = NoiseLevel.LOW
        )
        DeviceTier.HIGH_END -> base.copy(
            sharpeningAmount = 0.25f,
            cameraSharpness = 0.4f,
            noiseReduction = NoiseLevel.MEDIUM
        )
    }
}
