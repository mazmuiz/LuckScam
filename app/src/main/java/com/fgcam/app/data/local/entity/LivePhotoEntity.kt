package com.fgcam.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "live_photos")
data class LivePhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val jpgPath: String,
    val mp4Path: String,
    val gifPath: String? = null,
    val lutName: String? = null,
    val durationMs: Long = 5_000L,
    val timestamp: Long = System.currentTimeMillis()
)
