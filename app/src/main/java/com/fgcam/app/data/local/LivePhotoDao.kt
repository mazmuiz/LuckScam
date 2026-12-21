package com.fgcam.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.fgcam.app.data.local.entity.LivePhotoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LivePhotoDao {
    @Query("SELECT * FROM live_photos ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<LivePhotoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: LivePhotoEntity): Long

    @Query("UPDATE live_photos SET gifPath = :gifPath WHERE id = :id")
    suspend fun setGifPath(id: Long, gifPath: String?)

    @Query("DELETE FROM live_photos WHERE id = :id")
    suspend fun delete(id: Long)
}
