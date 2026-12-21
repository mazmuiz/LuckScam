package com.fgcam.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.fgcam.app.data.local.entity.LutEntity
import com.fgcam.app.data.local.entity.PresetEntity
import com.fgcam.app.data.local.entity.LivePhotoEntity

@Database(
    entities = [PresetEntity::class, LutEntity::class, LivePhotoEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun presetDao(): PresetDao
    abstract fun lutDao(): LutDao
    abstract fun livePhotoDao(): LivePhotoDao
}
