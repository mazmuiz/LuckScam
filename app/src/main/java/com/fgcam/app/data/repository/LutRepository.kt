package com.fgcam.app.data.repository

import android.content.Context
import android.net.Uri
import com.fgcam.app.R
import com.fgcam.app.data.local.LutDao
import com.fgcam.app.data.local.entity.LutEntity
import com.fgcam.app.domain.model.Lut
import com.fgcam.app.processing.LutLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder

class LutRepository(
    private val context: Context,
    private val lutDao: LutDao,
    private val lutLoader: LutLoader
) {
    fun observeLuts(): Flow<List<Lut>> = lutDao.observeLuts().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun getLutById(id: Long): Lut? = withContext(Dispatchers.IO) {
        lutDao.getById(id)?.toDomain()
    }

    suspend fun ensureBuiltInLutsSeeded() = withContext(Dispatchers.IO) {
        if (lutDao.count() > 0) return@withContext
        val builtIns = listOf(
            "Cinematic" to R.raw.cinematic,
            "Vintage" to R.raw.vintage,
            "Film" to R.raw.film,
            "Mono" to R.raw.mono,
            "Natural" to R.raw.natural,
            "Rec709" to R.raw.rec709
        )
        for ((name, resId) in builtIns) {
            context.resources.openRawResource(resId).use { input ->
                val lut = lutLoader.parseCubeStream(name, input, isBuiltIn = true)
                if (lut != null) {
                    lutDao.upsert(lut.toEntity())
                }
            }
        }
    }

    suspend fun importFromUri(uri: Uri): Result<Lut> = withContext(Dispatchers.IO) {
        runCatching {
            val displayName = uri.lastPathSegment
                ?.substringAfterLast('/')
                ?.substringBeforeLast('.')
                ?.ifBlank { "Custom LUT" }
                ?: "Custom LUT"
            val lut = context.contentResolver.openInputStream(uri)?.use { stream ->
                lutLoader.parseCubeStream(displayName, stream, isBuiltIn = false)
            } ?: error("Tidak dapat membuka file LUT")
            val id = lutDao.upsert(lut.toEntity())
            lut.copy(id = id)
        }
    }

    suspend fun setLutState(id: Long, enabled: Boolean, intensity: Float) = withContext(Dispatchers.IO) {
        lutDao.updateState(id, enabled, intensity.coerceIn(0f, 1f))
    }

    suspend fun deleteLut(lut: Lut) = withContext(Dispatchers.IO) {
        if (!lut.isBuiltIn) {
            lutDao.delete(lut.toEntity())
        }
    }

    private fun Lut.toEntity(): LutEntity {
        val buf = ByteBuffer.allocate(data.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (v in data) buf.putFloat(v)
        return LutEntity(
            id = id,
            name = name,
            cubeSize = cubeSize,
            isBuiltIn = isBuiltIn,
            isEnabled = isEnabled,
            intensity = intensity,
            dataBlob = buf.array()
        )
    }

    private fun LutEntity.toDomain(): Lut {
        val floatCount = dataBlob.size / 4
        val floats = FloatArray(floatCount)
        val buf = ByteBuffer.wrap(dataBlob).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until floatCount) {
            floats[i] = buf.float
        }
        return Lut(
            id = id,
            name = name,
            cubeSize = cubeSize,
            data = floats,
            isBuiltIn = isBuiltIn,
            isEnabled = isEnabled,
            intensity = intensity
        )
    }
}
