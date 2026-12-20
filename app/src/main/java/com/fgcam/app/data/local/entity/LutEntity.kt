package com.fgcam.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "luts")
data class LutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val cubeSize: Int,
    val isBuiltIn: Boolean,
    val isEnabled: Boolean,
    val intensity: Float,
    val dataBlob: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as LutEntity
        return id == other.id && name == other.name && cubeSize == other.cubeSize
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + name.hashCode()
        result = 31 * result + cubeSize
        return result
    }
}
