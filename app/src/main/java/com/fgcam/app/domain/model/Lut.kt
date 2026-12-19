package com.fgcam.app.domain.model

data class Lut(
    val id: Long = 0L,
    val name: String,
    val cubeSize: Int,
    val domainMin: FloatArray = floatArrayOf(0f, 0f, 0f),
    val domainMax: FloatArray = floatArrayOf(1f, 1f, 1f),
    val data: FloatArray,
    val isBuiltIn: Boolean = false,
    val isEnabled: Boolean = false,
    val intensity: Float = 0.8f
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as Lut
        return id == other.id && name == other.name && cubeSize == other.cubeSize
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + name.hashCode()
        result = 31 * result + cubeSize
        return result
    }
}
