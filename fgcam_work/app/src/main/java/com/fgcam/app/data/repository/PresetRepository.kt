package com.fgcam.app.data.repository

import com.fgcam.app.data.local.PresetDao
import com.fgcam.app.data.local.entity.PresetEntity
import com.fgcam.app.domain.model.CameraMode
import com.fgcam.app.domain.model.CameraSettings
import com.fgcam.app.domain.model.NoiseLevel
import com.fgcam.app.domain.model.Preset
import com.fgcam.app.domain.model.VideoBitrate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class PresetRepository(private val presetDao: PresetDao) {

    fun observePresets(): Flow<List<Preset>> = presetDao.observePresets().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun ensureBuiltInPresetsSeeded() = withContext(Dispatchers.IO) {
        if (presetDao.count() > 0) return@withContext
        val builtIns = listOf(
            Preset(
                name = "Stabil",
                isBuiltIn = true,
                settings = CameraSettings(
                    mode = CameraMode.VIDEO,
                    eisEnabled = true,
                    oisEnabled = true,
                    walkingStabilizationEnabled = true,
                    walkingStabilizationIntensity = 0.75f,
                    antiShakeEnabled = true,
                    antiShakeIntensity = 0.6f,
                    videoBitrate = VideoBitrate.HIGH
                )
            ),
            Preset(
                name = "Detail",
                isBuiltIn = true,
                settings = CameraSettings(
                    mode = CameraMode.FOTO,
                    sharpeningAmount = 0.65f,
                    cameraSharpness = 0.8f,
                    noiseReduction = NoiseLevel.LOW,
                    hdrUltraEnabled = true
                )
            ),
            Preset(
                name = "Cinematic",
                isBuiltIn = true,
                settings = CameraSettings(
                    mode = CameraMode.CINEMATIC,
                    eisEnabled = true,
                    oisEnabled = true,
                    videoBitrate = VideoBitrate.HIGH,
                    hdr10BitVideoEnabled = true,
                    lutEnabled = true,
                    lutIntensity = 0.85f
                )
            ),
            Preset(
                name = "Low Light",
                isBuiltIn = true,
                settings = CameraSettings(
                    mode = CameraMode.NIGHT,
                    noiseReduction = NoiseLevel.HIGH,
                    hdrUltraEnabled = true,
                    oisEnabled = true,
                    antiShakeEnabled = true,
                    antiShakeIntensity = 0.7f
                )
            )
        )
        for (preset in builtIns) {
            presetDao.upsert(preset.toEntity())
        }
    }

    suspend fun saveCustomPreset(name: String, settings: CameraSettings, overwriteId: Long? = null): Preset =
        withContext(Dispatchers.IO) {
            val entity = Preset(
                id = overwriteId ?: 0L,
                name = name.trim().ifEmpty { "Custom Preset" },
                isBuiltIn = false,
                settings = settings
            ).toEntity()
            val newId = presetDao.upsert(entity)
            entity.copy(id = newId).toDomain()
        }

    suspend fun deletePreset(preset: Preset) = withContext(Dispatchers.IO) {
        if (!preset.isBuiltIn) {
            presetDao.delete(preset.toEntity())
        }
    }

    private fun Preset.toEntity(): PresetEntity = PresetEntity(
        id = id,
        name = name,
        isBuiltIn = isBuiltIn,
        modeName = settings.mode.name,
        hdrUltraEnabled = settings.hdrUltraEnabled,
        eisEnabled = settings.eisEnabled,
        oisEnabled = settings.oisEnabled,
        sharpeningAmount = settings.sharpeningAmount,
        cameraSharpness = settings.cameraSharpness,
        noiseReductionName = settings.noiseReduction.name,
        walkingStabilizationEnabled = settings.walkingStabilizationEnabled,
        walkingStabilizationIntensity = settings.walkingStabilizationIntensity,
        antiShakeEnabled = settings.antiShakeEnabled,
        antiShakeIntensity = settings.antiShakeIntensity,
        videoBitrateName = settings.videoBitrate.name,
        hdr10BitVideoEnabled = settings.hdr10BitVideoEnabled,
        logProfileEnabled = settings.logProfileEnabled,
        lutIntensity = settings.lutIntensity
    )

    private fun PresetEntity.toDomain(): Preset = Preset(
        id = id,
        name = name,
        isBuiltIn = isBuiltIn,
        settings = CameraSettings(
            mode = runCatching { CameraMode.valueOf(modeName) }.getOrDefault(CameraMode.FOTO),
            hdrUltraEnabled = hdrUltraEnabled,
            eisEnabled = eisEnabled,
            oisEnabled = oisEnabled,
            sharpeningAmount = sharpeningAmount,
            cameraSharpness = cameraSharpness,
            noiseReduction = runCatching { NoiseLevel.valueOf(noiseReductionName) }
                .getOrDefault(NoiseLevel.MEDIUM),
            walkingStabilizationEnabled = walkingStabilizationEnabled,
            walkingStabilizationIntensity = walkingStabilizationIntensity,
            antiShakeEnabled = antiShakeEnabled,
            antiShakeIntensity = antiShakeIntensity,
            videoBitrate = runCatching { VideoBitrate.valueOf(videoBitrateName) }
                .getOrDefault(VideoBitrate.MEDIUM),
            hdr10BitVideoEnabled = hdr10BitVideoEnabled,
            logProfileEnabled = logProfileEnabled,
            lutIntensity = lutIntensity
        )
    )
}
