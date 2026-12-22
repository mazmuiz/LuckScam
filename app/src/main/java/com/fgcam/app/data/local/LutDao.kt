package com.fgcam.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.fgcam.app.data.local.entity.LutEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LutDao {
    @Query("SELECT * FROM luts ORDER BY isBuiltIn DESC, name ASC")
    fun observeLuts(): Flow<List<LutEntity>>

    @Query("SELECT * FROM luts WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): LutEntity?

    @Query("SELECT COUNT(*) FROM luts")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(lut: LutEntity): Long

    @Query("UPDATE luts SET isEnabled = :enabled, intensity = :intensity WHERE id = :id")
    suspend fun updateState(id: Long, enabled: Boolean, intensity: Float)

    @Delete
    suspend fun delete(lut: LutEntity)
}
