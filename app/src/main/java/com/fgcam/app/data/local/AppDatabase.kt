package com.fgcam.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.fgcam.app.data.local.entity.LutEntity
import com.fgcam.app.data.local.entity.PresetEntity

@Database(
    entities = [PresetEntity::class, LutEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun presetDao(): PresetDao
    abstract fun lutDao(): LutDao
}
