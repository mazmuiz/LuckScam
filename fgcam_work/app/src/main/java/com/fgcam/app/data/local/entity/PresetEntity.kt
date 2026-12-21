package com.fgcam.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "presets")
data class PresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val isBuiltIn: Boolean,
    val modeName: String,
    val hdrUltraEnabled: Boolean,
    val eisEnabled: Boolean,
    val oisEnabled: Boolean,
    val sharpeningAmount: Float,
    val cameraSharpness: Float,
    val noiseReductionName: String,
    val walkingStabilizationEnabled: Boolean,
    val walkingStabilizationIntensity: Float,
    val antiShakeEnabled: Boolean,
    val antiShakeIntensity: Float,
    val videoBitrateName: String,
    val hdr10BitVideoEnabled: Boolean,
    val logProfileEnabled: Boolean,
    val lutIntensity: Float
)
