package com.fgcam.app.domain.usecase

import com.fgcam.app.data.repository.PresetRepository
import com.fgcam.app.data.settings.CameraSettingsDataStore
import com.fgcam.app.domain.model.CameraSettings
import com.fgcam.app.domain.model.Preset

class ApplyPresetUseCase(
    private val presetRepository: PresetRepository,
    private val settingsDataStore: CameraSettingsDataStore
) {
    suspend fun applyPreset(preset: Preset, currentSettings: CameraSettings) {
        val merged = currentSettings.copy(
            mode = preset.settings.mode,
            hdrUltraEnabled = preset.settings.hdrUltraEnabled,
            eisEnabled = preset.settings.eisEnabled,
            oisEnabled = preset.settings.oisEnabled,
            sharpeningAmount = preset.settings.sharpeningAmount,
            cameraSharpness = preset.settings.cameraSharpness,
            noiseReduction = preset.settings.noiseReduction,
            walkingStabilizationEnabled = preset.settings.walkingStabilizationEnabled,
            walkingStabilizationIntensity = preset.settings.walkingStabilizationIntensity,
            antiShakeEnabled = preset.settings.antiShakeEnabled,
            antiShakeIntensity = preset.settings.antiShakeIntensity,
            videoBitrate = preset.settings.videoBitrate,
            hdr10BitVideoEnabled = preset.settings.hdr10BitVideoEnabled,
            logProfileEnabled = preset.settings.logProfileEnabled,
            lutIntensity = preset.settings.lutIntensity
        )
        settingsDataStore.applyAtomicSettings(merged)
    }

    suspend fun saveCustomPreset(name: String, settings: CameraSettings, overwriteId: Long? = null): Preset =
        presetRepository.saveCustomPreset(name, settings, overwriteId)
}
