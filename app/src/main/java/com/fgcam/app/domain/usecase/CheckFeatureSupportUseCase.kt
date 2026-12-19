package com.fgcam.app.domain.usecase

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.os.Build

data class FeatureSupportReport(
    val hasCamera: Boolean,
    val eisSupported: Boolean,
    val oisSupported: Boolean,
    val supportsHevcMain10: Boolean,
    val supportsHdr10Metadata: Boolean
)

class CheckFeatureSupportUseCase(private val context: Context) {

    fun execute(lensFacing: Int = CameraCharacteristics.LENS_FACING_BACK): FeatureSupportReport {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        val cameraId = cameraManager?.cameraIdList?.firstOrNull { id ->
            val chars = cameraManager.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.LENS_FACING) == lensFacing
        }

        val chars = cameraId?.let { cameraManager.getCameraCharacteristics(it) }
        val eisSupported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && chars != null) {
            val modes = chars.get(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES) ?: IntArray(0)
            modes.contains(CameraCharacteristics.CONTROL_VIDEO_STABILIZATION_MODE_ON)
        } else {
            chars != null
        }

        val oisSupported = chars?.let {
            val modes = it.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)
                ?: IntArray(0)
            modes.contains(CameraCharacteristics.LENS_OPTICAL_STABILIZATION_MODE_ON)
        } ?: false

        var hevcMain10 = false
        val codecList = MediaCodecList(MediaCodecList.REGULAR_CODECS)
        for (info in codecList.codecInfos) {
            if (!info.isEncoder) continue
            for (type in info.supportedTypes) {
                if (type.equals("video/hevc", ignoreCase = true)) {
                    val caps = info.getCapabilitiesForType(type)
                    for (profileLevel in caps.profileLevels) {
                        if (profileLevel.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10 ||
                            profileLevel.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10
                        ) {
                            hevcMain10 = true
                        }
                    }
                }
            }
        }

        return FeatureSupportReport(
            hasCamera = cameraId != null,
            eisSupported = eisSupported,
            oisSupported = oisSupported,
            supportsHevcMain10 = hevcMain10,
            supportsHdr10Metadata = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && hevcMain10
        )
    }
}
