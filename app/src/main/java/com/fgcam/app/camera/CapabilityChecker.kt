package com.fgcam.app.camera

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.util.Range
import com.fgcam.app.domain.usecase.CheckFeatureSupportUseCase
import com.fgcam.app.domain.usecase.FeatureSupportReport

class CapabilityChecker(
    private val context: Context,
    private val checkFeatureSupportUseCase: CheckFeatureSupportUseCase
) {
    fun inspect(lensFacing: Int = CameraCharacteristics.LENS_FACING_BACK): FeatureSupportReport =
        checkFeatureSupportUseCase.execute(lensFacing)

    /** Ukuran output JPEG yang benar-benar didukung kamera, urut dari terbesar. */
    fun photoJpegSizes(lensFacing: Int = CameraCharacteristics.LENS_FACING_BACK): List<android.util.Size> {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return emptyList()
        val id = manager.cameraIdList.firstOrNull {
            manager.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) == lensFacing
        } ?: return emptyList()
        val map = manager.getCameraCharacteristics(id)
            .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP) ?: return emptyList()
        return map.getOutputSizes(android.graphics.ImageFormat.JPEG)
            ?.distinct()
            ?.sortedByDescending { it.width.toLong() * it.height }
            ?: emptyList()
    }

    fun supports24Fps(lensFacing: Int = CameraCharacteristics.LENS_FACING_BACK): Boolean {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
        val id = manager.cameraIdList.firstOrNull {
            manager.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) == lensFacing
        } ?: return false
        val ranges = manager.getCameraCharacteristics(id)
            .get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES) ?: emptyArray<Range<Int>>()
        return ranges.any { it.lower <= 24 && it.upper >= 24 }
    }
}
