package com.novaxr.os.vr

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.atan2
import kotlin.math.sqrt

data class HeadOrientation(
    val yawDeg: Float = 0f,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val isUsingFallback: Boolean = false,
    val trackingActive: Boolean = false
)

/**
 * 3DoF Head Tracker using Android Sensor APIs.
 * Prioritizes TYPE_GAME_ROTATION_VECTOR / TYPE_ROTATION_VECTOR,
 * falling back to Gyroscope + Accelerometer complementary fusion.
 * Note: Smartphone sensors provide 3DoF rotational tracking only (no 6DoF positional tracking).
 */
class VrSensorTracker(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val gyroSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val accelSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val _orientation = MutableStateFlow(HeadOrientation())
    val orientation: StateFlow<HeadOrientation> = _orientation.asStateFlow()

    private var rawYaw = 0f
    private var rawPitch = 0f
    private var rawRoll = 0f

    private var yawOffset = 0f
    private var pitchOffset = 0f

    private var smoothedYaw = 0f
    private var smoothedPitch = 0f
    private var smoothedRoll = 0f

    var sensitivity: Float = 1.0f
    var smoothingFactor: Float = 0.22f // Lower = smoother, higher = snappier

    private var lastGyroTimestampNs: Long = 0L
    private var accelPitch = 0f
    private var accelRoll = 0f
    private var isStarted = false

    fun hasSensors(): Boolean = rotationSensor != null || gyroSensor != null || accelSensor != null

    fun start() {
        if (isStarted) return
        isStarted = true
        lastGyroTimestampNs = 0L
        if (rotationSensor != null) {
            sensorManager.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_GAME)
            _orientation.value = _orientation.value.copy(trackingActive = true, isUsingFallback = false)
        } else {
            gyroSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
            accelSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
            _orientation.value = _orientation.value.copy(
                trackingActive = (gyroSensor != null || accelSensor != null),
                isUsingFallback = true
            )
        }
    }

    fun stop() {
        if (!isStarted) return
        isStarted = false
        sensorManager.unregisterListener(this)
        _orientation.value = _orientation.value.copy(trackingActive = false)
    }

    fun recenter() {
        yawOffset = rawYaw
        pitchOffset = rawPitch
        smoothedYaw = 0f
        smoothedPitch = 0f
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_GAME_ROTATION_VECTOR, Sensor.TYPE_ROTATION_VECTOR -> {
                val rotMatrix = FloatArray(9)
                val remapped = FloatArray(9)
                val angles = FloatArray(3)
                SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                // Landscape VR orientation remap (phone held horizontally in VR Box)
                SensorManager.remapCoordinateSystem(
                    rotMatrix,
                    SensorManager.AXIS_X,
                    SensorManager.AXIS_Z,
                    remapped
                )
                SensorManager.getOrientation(remapped, angles)

                rawYaw = Math.toDegrees(angles[0].toDouble()).toFloat()
                rawPitch = Math.toDegrees(angles[1].toDouble()).toFloat()
                rawRoll = Math.toDegrees(angles[2].toDouble()).toFloat()
                publishSmoothed()
            }
            Sensor.TYPE_ACCELEROMETER -> {
                val ax = event.values[0]
                val ay = event.values[1]
                val az = event.values[2]
                val norm = sqrt(ax * ax + ay * ay + az * az).coerceAtLeast(0.01f)
                accelPitch = Math.toDegrees(atan2(-ax.toDouble(), norm.toDouble())).toFloat()
                accelRoll = Math.toDegrees(atan2(ay.toDouble(), az.toDouble())).toFloat()
                if (gyroSensor == null) {
                    rawPitch = accelPitch
                    rawRoll = accelRoll
                    publishSmoothed()
                }
            }
            Sensor.TYPE_GYROSCOPE -> {
                if (lastGyroTimestampNs != 0L) {
                    val dt = (event.timestamp - lastGyroTimestampNs) * 1e-9f
                    if (dt in 0f..0.2f) {
                        val dYaw = Math.toDegrees(event.values[1].toDouble()).toFloat() * dt
                        val dPitch = Math.toDegrees(event.values[0].toDouble()).toFloat() * dt
                        val dRoll = Math.toDegrees(event.values[2].toDouble()).toFloat() * dt
                        rawYaw = wrapAngle(rawYaw - dYaw)
                        rawPitch = (0.96f * (rawPitch + dPitch) + 0.04f * accelPitch).coerceIn(-85f, 85f)
                        rawRoll = 0.96f * (rawRoll + dRoll) + 0.04f * accelRoll
                        publishSmoothed()
                    }
                }
                lastGyroTimestampNs = event.timestamp
            }
        }
    }

    private fun publishSmoothed() {
        val relYaw = wrapAngle(rawYaw - yawOffset) * sensitivity
        val relPitch = ((rawPitch - pitchOffset) * sensitivity).coerceIn(-80f, 80f)
        val relRoll = rawRoll

        val alpha = smoothingFactor.coerceIn(0.05f, 1.0f)
        smoothedYaw = lerpAngle(smoothedYaw, relYaw, alpha)
        smoothedPitch = smoothedPitch + alpha * (relPitch - smoothedPitch)
        smoothedRoll = smoothedRoll + alpha * (relRoll - smoothedRoll)

        _orientation.value = _orientation.value.copy(
            yawDeg = smoothedYaw,
            pitchDeg = smoothedPitch,
            rollDeg = smoothedRoll
        )
    }

    private fun wrapAngle(deg: Float): Float {
        var a = deg % 360f
        if (a > 180f) a -= 360f
        if (a < -180f) a += 360f
        return a
    }

    private fun lerpAngle(current: Float, target: Float, t: Float): Float {
        val diff = wrapAngle(target - current)
        return wrapAngle(current + diff * t)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
