package com.fgcam.app.processing

import com.fgcam.app.domain.model.Lut
import java.io.InputStream
import java.util.Locale

class LutLoader {

    fun parseCubeStream(name: String, inputStream: InputStream, isBuiltIn: Boolean = false): Lut? {
        var lutSize = 0
        val domainMin = floatArrayOf(0f, 0f, 0f)
        val domainMax = floatArrayOf(1f, 1f, 1f)
        val entries = ArrayList<Float>(17 * 17 * 17 * 3)

        inputStream.bufferedReader().useLines { lines ->
            for (rawLine in lines) {
                val line = rawLine.trim()
                if (line.isEmpty() || line.startsWith("#")) continue

                val upper = line.uppercase(Locale.ROOT)
                when {
                    upper.startsWith("TITLE") -> Unit
                    upper.startsWith("LUT_3D_SIZE") -> {
                        val sizePart = line.split(Regex("\\s+")).getOrNull(1)
                        lutSize = sizePart?.toIntOrNull() ?: 0
                    }
                    upper.startsWith("DOMAIN_MIN") -> {
                        val parts = line.split(Regex("\\s+"))
                        if (parts.size >= 4) {
                            domainMin[0] = parts[1].toFloatOrNull() ?: 0f
                            domainMin[1] = parts[2].toFloatOrNull() ?: 0f
                            domainMin[2] = parts[3].toFloatOrNull() ?: 0f
                        }
                    }
                    upper.startsWith("DOMAIN_MAX") -> {
                        val parts = line.split(Regex("\\s+"))
                        if (parts.size >= 4) {
                            domainMax[0] = parts[1].toFloatOrNull() ?: 1f
                            domainMax[1] = parts[2].toFloatOrNull() ?: 1f
                            domainMax[2] = parts[3].toFloatOrNull() ?: 1f
                        }
                    }
                    else -> {
                        val parts = line.split(Regex("\\s+"))
                        if (parts.size >= 3) {
                            val r = parts[0].toFloatOrNull()
                            val g = parts[1].toFloatOrNull()
                            val b = parts[2].toFloatOrNull()
                            if (r != null && g != null && b != null) {
                                entries.add(r)
                                entries.add(g)
                                entries.add(b)
                            }
                        }
                    }
                }
            }
        }

        if (lutSize !in listOf(17, 33, 65)) return null
        val expectedFloats = lutSize * lutSize * lutSize * 3
        if (entries.size < expectedFloats) return null

        return Lut(
            name = name,
            cubeSize = lutSize,
            domainMin = domainMin,
            domainMax = domainMax,
            data = entries.subList(0, expectedFloats).toFloatArray(),
            isBuiltIn = isBuiltIn,
            isEnabled = false,
            intensity = 0.8f
        )
    }
}
