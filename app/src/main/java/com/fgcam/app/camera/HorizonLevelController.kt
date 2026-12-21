package com.fgcam.app.camera

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Choreographer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.atan2
import kotlin.math.sqrt

data class HorizonState(
    val rollDegrees: Float = 0f,
    val deviationDegrees: Float = 0f,
    val isAvailable: Boolean = true
)

class HorizonLevelController(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    private var latestRollDeg = 0f
    private var lastTimestampNs = 0L
    private var isListening = false

    private val _horizonState = MutableStateFlow(
        HorizonState(isAvailable = accelSensor != null || gyroSensor != null)
    )
    val horizonState: StateFlow<HorizonState> = _horizonState.asStateFlow()

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isListening) return
            val normalizedRoll = ((latestRollDeg % 360f) + 360f) % 360f
            val nearZero = if (normalizedRoll > 180f) normalizedRoll - 360f else normalizedRoll
            val deviation = kotlin.math.abs(nearZero)
            _horizonState.value = HorizonState(
                rollDegrees = normalizedRoll,
                deviationDegrees = deviation,
                isAvailable = true
            )
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    fun start() {
        if (isListening) return
        val sm = sensorManager ?: return
        isListening = true
        lastTimestampNs = 0L
        accelSensor?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        gyroSensor?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    fun stop() {
        if (!isListening) return
        isListening = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val ax = event.values[0]
                val ay = event.values[1]
                val az = event.values[2]
                val accelRoll = Math.toDegrees(atan2(ax.toDouble(), sqrt((ay * ay + az * az).toDouble()))).toFloat()
                if (lastTimestampNs == 0L) {
                    latestRollDeg = accelRoll
                } else {
                    latestRollDeg = 0.92f * latestRollDeg + 0.08f * accelRoll
                }
            }
            Sensor.TYPE_GYROSCOPE -> {
                if (lastTimestampNs != 0L) {
                    val dt = (event.timestamp - lastTimestampNs) * 1e-9f
                    if (dt in 0.0001f..0.25f) {
                        val gzDeg = Math.toDegrees(event.values[2].toDouble()).toFloat()
                        latestRollDeg += gzDeg * dt
                    }
                }
                lastTimestampNs = event.timestamp
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
