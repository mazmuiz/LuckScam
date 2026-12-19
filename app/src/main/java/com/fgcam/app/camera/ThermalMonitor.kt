package com.fgcam.app.camera

import android.content.Context
import android.os.Build
import android.os.PowerManager
import com.fgcam.app.data.settings.CameraSettingsDataStore
import com.fgcam.app.domain.model.ThermalLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import timber.log.Timber

class ThermalMonitor(
    private val context: Context,
    private val settingsDataStore: CameraSettingsDataStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null

    private val _thermalLevel = MutableStateFlow(ThermalLevel.NOMINAL)
    val thermalLevel: StateFlow<ThermalLevel> = _thermalLevel.asStateFlow()

    fun startMonitoring() {
        if (monitorJob?.isActive == true) return
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        monitorJob = scope.launch {
            while (isActive) {
                val level = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && powerManager != null) {
                    when (powerManager.currentThermalStatus) {
                        PowerManager.THERMAL_STATUS_MODERATE -> ThermalLevel.MODERATE
                        PowerManager.THERMAL_STATUS_SEVERE,
                        PowerManager.THERMAL_STATUS_CRITICAL,
                        PowerManager.THERMAL_STATUS_EMERGENCY,
                        PowerManager.THERMAL_STATUS_SHUTDOWN -> ThermalLevel.CRITICAL
                        else -> ThermalLevel.NOMINAL
                    }
                } else {
                    ThermalLevel.NOMINAL
                }

                if (level != _thermalLevel.value) {
                    _thermalLevel.value = level
                    val throttled = level != ThermalLevel.NOMINAL
                    Timber.w("Thermal status changed to %s (throttled=%s)", level, throttled)
                    settingsDataStore.update { s ->
                        s.copy(
                            thermalThrottled = throttled,
                            lutEnabled = if (throttled) false else s.lutEnabled,
                            noiseReduction = if (throttled) s.noiseReduction.reducedByOne() else s.noiseReduction
                        )
                    }
                }
                delay(3000L)
            }
        }
    }

    fun stopMonitoring() {
        monitorJob?.cancel()
        monitorJob = null
    }
}
