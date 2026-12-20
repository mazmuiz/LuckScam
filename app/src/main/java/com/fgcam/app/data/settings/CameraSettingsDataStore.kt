package com.fgcam.app.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.fgcam.app.domain.model.AspectRatioMode
import com.fgcam.app.domain.model.CameraMode
import com.fgcam.app.domain.model.CameraSettings
import com.fgcam.app.domain.model.FlashMode
import com.fgcam.app.domain.model.NoiseLevel
import com.fgcam.app.domain.model.GridStyle
import com.fgcam.app.domain.model.VideoResolution
import com.fgcam.app.domain.model.TimerSeconds
import com.fgcam.app.domain.model.VideoBitrate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber

private val Context.fgCamDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "fgcam_prefs"
)

class CameraSettingsDataStore(private val context: Context) {

    private val mutex = Mutex()

    private object Keys {
        val MODE = stringPreferencesKey("mode")
        val HDR_ULTRA = booleanPreferencesKey("hdr_ultra")
        val EIS = booleanPreferencesKey("eis")
        val OIS = booleanPreferencesKey("ois")
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
        val FLASH = stringPreferencesKey("flash")
        val TIMER = intPreferencesKey("timer")
        val ZOOM = floatPreferencesKey("zoom")
        val SHARPENING = floatPreferencesKey("sharpening")
        val CAMERA_SHARPNESS = floatPreferencesKey("camera_sharpness")
        val NOISE_REDUCTION = stringPreferencesKey("noise_reduction")
        val ACTIVE_LUT_ID = longPreferencesKey("active_lut_id")
        val LUT_ENABLED = booleanPreferencesKey("lut_enabled")
        val LUT_INTENSITY = floatPreferencesKey("lut_intensity")
        val SMOOTH_ENABLED = booleanPreferencesKey("smooth_enabled")
        val SMOOTH_INTENSITY = floatPreferencesKey("smooth_intensity")
        val WALK_STAB = booleanPreferencesKey("walk_stab")
        val WALK_STAB_INTENSITY = floatPreferencesKey("walk_stab_intensity")
        val ANTI_SHAKE = booleanPreferencesKey("anti_shake")
        val ANTI_SHAKE_INTENSITY = floatPreferencesKey("anti_shake_intensity")
        val HORIZON_LEVEL = booleanPreferencesKey("horizon_level")
        val ZEBRA = booleanPreferencesKey("zebra")
        val GRID_STYLE = stringPreferencesKey("grid_style")
        val VIDEO_RES = stringPreferencesKey("video_res")
        val PHOTO_SIZE = stringPreferencesKey("photo_size")
        val VIDEO_BITRATE = stringPreferencesKey("video_bitrate")
        val HDR_10BIT = booleanPreferencesKey("hdr_10bit")
        val LOG_PROFILE = booleanPreferencesKey("log_profile")
        val HAPTIC = booleanPreferencesKey("haptic")
        val AUDIO_REC = booleanPreferencesKey("audio_rec")
        val GLASS_FRAME = booleanPreferencesKey("glass_frame")
        val PEAKING = booleanPreferencesKey("peaking")
        val VIDEO_FPS = intPreferencesKey("video_fps")
        val EXPOSURE_EV = floatPreferencesKey("exposure_ev")
        val CLARITY = floatPreferencesKey("clarity")
        val CONTRAST = floatPreferencesKey("contrast")
        val LIVE = booleanPreferencesKey("live")
        val LIVE_SECONDS = intPreferencesKey("live_seconds")
        val AI_BOKEH = booleanPreferencesKey("ai_bokeh")
        val BOKEH_STRENGTH = floatPreferencesKey("bokeh_strength")
        val PRO_ISO = intPreferencesKey("pro_iso")
        val PRO_SHUTTER_NS = longPreferencesKey("pro_shutter_ns")
        val PRO_WB_K = intPreferencesKey("pro_wb_k")
        val PRO_FOCUS = floatPreferencesKey("pro_focus")
        val THERMAL_THROTTLED = booleanPreferencesKey("thermal_throttled")
    }

    val settingsFlow: Flow<CameraSettings> = context.fgCamDataStore.data.map { prefs ->
        readCurrent(prefs)
    }

    suspend fun update(transform: (CameraSettings) -> CameraSettings) {
        mutex.withLock {
            context.fgCamDataStore.edit { prefs ->
                val current = readCurrent(prefs)
                val updated = transform(current)
                writeSettings(prefs, updated)
                Timber.v("Settings updated: mode=%s, zoom=%.2f", updated.mode, updated.zoomRatio)
            }
        }
    }

    suspend fun applyAtomicSettings(newSettings: CameraSettings) {
        mutex.withLock {
            context.fgCamDataStore.edit { prefs ->
                writeSettings(prefs, newSettings)
            }
        }
    }

    private fun readCurrent(prefs: androidx.datastore.preferences.core.Preferences): CameraSettings {
        val mode = prefs[Keys.MODE]?.let { runCatching { CameraMode.valueOf(it) }.getOrNull() }
            ?: CameraMode.FOTO
        val aspectRatio = prefs[Keys.ASPECT_RATIO]?.let {
            runCatching { AspectRatioMode.valueOf(it) }.getOrNull()
        } ?: AspectRatioMode.RATIO_4_3
        val flash = prefs[Keys.FLASH]?.let {
            runCatching { FlashMode.valueOf(it) }.getOrNull()
        } ?: FlashMode.OFF
        val timer = TimerSeconds.entries.firstOrNull { it.seconds == (prefs[Keys.TIMER] ?: 0) }
            ?: TimerSeconds.OFF
        val noise = prefs[Keys.NOISE_REDUCTION]?.let {
            runCatching { NoiseLevel.valueOf(it) }.getOrNull()
        } ?: NoiseLevel.MEDIUM
        val bitrate = prefs[Keys.VIDEO_BITRATE]?.let {
            runCatching { VideoBitrate.valueOf(it) }.getOrNull()
        } ?: VideoBitrate.MEDIUM

        return CameraSettings(
            mode = mode,
            hdrUltraEnabled = prefs[Keys.HDR_ULTRA] ?: false,
            eisEnabled = prefs[Keys.EIS] ?: true,
            oisEnabled = prefs[Keys.OIS] ?: true,
            aspectRatio = aspectRatio,
            flashMode = flash,
            timerSeconds = timer,
            zoomRatio = prefs[Keys.ZOOM] ?: 1.0f,
            sharpeningAmount = prefs[Keys.SHARPENING] ?: 0.52f,
            cameraSharpness = prefs[Keys.CAMERA_SHARPNESS] ?: 0.62f,
            noiseReduction = noise,
            activeLutId = prefs[Keys.ACTIVE_LUT_ID],
            lutEnabled = prefs[Keys.LUT_ENABLED] ?: false,
            lutIntensity = prefs[Keys.LUT_INTENSITY] ?: 0.8f,
            smoothEnabled = prefs[Keys.SMOOTH_ENABLED] ?: true,
            smoothIntensity = prefs[Keys.SMOOTH_INTENSITY] ?: 0.28f,
            walkingStabilizationEnabled = prefs[Keys.WALK_STAB] ?: false,
            walkingStabilizationIntensity = prefs[Keys.WALK_STAB_INTENSITY] ?: 0.5f,
            antiShakeEnabled = prefs[Keys.ANTI_SHAKE] ?: false,
            antiShakeIntensity = prefs[Keys.ANTI_SHAKE_INTENSITY] ?: 0.5f,
            horizonLevelEnabled = prefs[Keys.HORIZON_LEVEL] ?: true,
            zebraEnabled = prefs[Keys.ZEBRA] ?: false,
            gridStyle = prefs[Keys.GRID_STYLE]?.let { runCatching { GridStyle.valueOf(it) }.getOrNull() }
                ?: GridStyle.THIRDS,
            videoResolution = prefs[Keys.VIDEO_RES]?.let { runCatching { VideoResolution.valueOf(it) }.getOrNull() }
                ?: VideoResolution.FHD_1080,
            photoSize = prefs[Keys.PHOTO_SIZE] ?: "",
            videoBitrate = bitrate,
            hdr10BitVideoEnabled = prefs[Keys.HDR_10BIT] ?: true,
            logProfileEnabled = prefs[Keys.LOG_PROFILE] ?: false,
            hapticEnabled = prefs[Keys.HAPTIC] ?: true,
            audioRecordingEnabled = prefs[Keys.AUDIO_REC] ?: true,
            glassFrameEnabled = prefs[Keys.GLASS_FRAME] ?: false,
            peakingEnabled = prefs[Keys.PEAKING] ?: false,
            videoFps = prefs[Keys.VIDEO_FPS] ?: 30,
            exposureEv = prefs[Keys.EXPOSURE_EV] ?: 0f,
            clarityAmount = prefs[Keys.CLARITY] ?: 0.12f,
            contrastAmount = prefs[Keys.CONTRAST] ?: 0f,
            liveEnabled = prefs[Keys.LIVE] ?: false,
            liveSeconds = (prefs[Keys.LIVE_SECONDS] ?: 6).let { if (it in listOf(3, 6, 10)) it else 6 },
            aiBokehEnabled = prefs[Keys.AI_BOKEH] ?: true,
            bokehStrength = prefs[Keys.BOKEH_STRENGTH] ?: 0.65f,
            proIso = prefs[Keys.PRO_ISO] ?: 400,
            proShutterNs = prefs[Keys.PRO_SHUTTER_NS] ?: 16_666_667L,
            proWhiteBalanceK = prefs[Keys.PRO_WB_K] ?: 5500,
            proFocusDistance = prefs[Keys.PRO_FOCUS] ?: 0.5f,
            thermalThrottled = prefs[Keys.THERMAL_THROTTLED] ?: false
        )
    }

    private fun writeSettings(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        s: CameraSettings
    ) {
        prefs[Keys.MODE] = s.mode.name
        prefs[Keys.HDR_ULTRA] = s.hdrUltraEnabled
        prefs[Keys.EIS] = s.eisEnabled
        prefs[Keys.OIS] = s.oisEnabled
        prefs[Keys.ASPECT_RATIO] = s.aspectRatio.name
        prefs[Keys.FLASH] = s.flashMode.name
        prefs[Keys.TIMER] = s.timerSeconds.seconds
        prefs[Keys.ZOOM] = s.zoomRatio
        prefs[Keys.SHARPENING] = s.sharpeningAmount
        prefs[Keys.CAMERA_SHARPNESS] = s.cameraSharpness
        prefs[Keys.NOISE_REDUCTION] = s.noiseReduction.name
        if (s.activeLutId != null) {
            prefs[Keys.ACTIVE_LUT_ID] = s.activeLutId
        } else {
            prefs.remove(Keys.ACTIVE_LUT_ID)
        }
        prefs[Keys.LUT_ENABLED] = s.lutEnabled
        prefs[Keys.LUT_INTENSITY] = s.lutIntensity
        prefs[Keys.SMOOTH_ENABLED] = s.smoothEnabled
        prefs[Keys.SMOOTH_INTENSITY] = s.smoothIntensity
        prefs[Keys.WALK_STAB] = s.walkingStabilizationEnabled
        prefs[Keys.WALK_STAB_INTENSITY] = s.walkingStabilizationIntensity
        prefs[Keys.ANTI_SHAKE] = s.antiShakeEnabled
        prefs[Keys.ANTI_SHAKE_INTENSITY] = s.antiShakeIntensity
        prefs[Keys.HORIZON_LEVEL] = s.horizonLevelEnabled
        prefs[Keys.ZEBRA] = s.zebraEnabled
        prefs[Keys.GRID_STYLE] = s.gridStyle.name
        prefs[Keys.VIDEO_RES] = s.videoResolution.name
        prefs[Keys.PHOTO_SIZE] = s.photoSize
        prefs[Keys.VIDEO_BITRATE] = s.videoBitrate.name
        prefs[Keys.HDR_10BIT] = s.hdr10BitVideoEnabled
        prefs[Keys.LOG_PROFILE] = s.logProfileEnabled
        prefs[Keys.HAPTIC] = s.hapticEnabled
        prefs[Keys.AUDIO_REC] = s.audioRecordingEnabled
        prefs[Keys.GLASS_FRAME] = s.glassFrameEnabled
        prefs[Keys.PEAKING] = s.peakingEnabled
        prefs[Keys.VIDEO_FPS] = s.videoFps
        prefs[Keys.EXPOSURE_EV] = s.exposureEv
        prefs[Keys.CLARITY] = s.clarityAmount
        prefs[Keys.CONTRAST] = s.contrastAmount
        prefs[Keys.LIVE] = s.liveEnabled
        prefs[Keys.LIVE_SECONDS] = s.liveSeconds
        prefs[Keys.AI_BOKEH] = s.aiBokehEnabled
        prefs[Keys.BOKEH_STRENGTH] = s.bokehStrength
        prefs[Keys.PRO_ISO] = s.proIso
        prefs[Keys.PRO_SHUTTER_NS] = s.proShutterNs
        prefs[Keys.PRO_WB_K] = s.proWhiteBalanceK
        prefs[Keys.PRO_FOCUS] = s.proFocusDistance
        prefs[Keys.THERMAL_THROTTLED] = s.thermalThrottled
    }
}
