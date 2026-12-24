package com.talhaates.droprush.motion

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import android.view.Surface
import com.talhaates.droprush.core.TiltAxis
import com.talhaates.droprush.core.TiltBaseline
import kotlin.math.sqrt

/**
 * Android tilt & motion sensor controller with exact iOS CoreMotion parity:
 * - Uses TYPE_GRAVITY + TYPE_LINEAR_ACCELERATION when available, with automatic
 *   low-pass TYPE_ACCELEROMETER fallback for low-end devices without a gyroscope.
 * - Converts Android reaction-acceleration (m/s²) to iOS CoreMotion gravity vector (g):
 *   iosGravityX = -androidGx / 9.80665, iosGravityY = -androidGy / 9.80665.
 * - Maps Android Display rotation to TiltAxis and auto-recenters on orientation change.
 */
class TiltController(context: Context) : SensorEventListener {
    private val sensorManager = context.applicationContext
        .getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val gravitySensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
    private val linearAccelSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    private val accelSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val usesFusedSensors: Boolean = gravitySensor != null

    val isAvailable: Boolean = gravitySensor != null || accelSensor != null

    private var active: Boolean = false
    private var baseline = TiltBaseline()
    private var axis: TiltAxis = TiltAxis.UPRIGHT

    @Volatile
    var sensitivity: Double = 1.0

    @Volatile
    var gravityX: Double? = null
        private set

    // Latest sensor readings protected by simple volatiles
    @Volatile
    private var rawGx: Double = 0.0
    @Volatile
    private var rawGy: Double = -GRAVITY_EARTH
    @Volatile
    private var rawLinearMag: Double = 0.0
    @Volatile
    private var lastSampleUptimeMs: Long = 0L
    private var lastConsumedUptimeMs: Long = 0L

    // Low-pass filter state for accelerometer-only fallback
    private var lpInitialized: Boolean = false
    private var lpGx: Double = 0.0
    private var lpGy: Double = GRAVITY_EARTH
    private var lpGz: Double = 0.0

    fun resume() {
        val sm = sensorManager ?: return
        if (active || !isAvailable) return
        active = true
        lastSampleUptimeMs = 0L
        lastConsumedUptimeMs = 0L
        lpInitialized = false
        if (usesFusedSensors) {
            sm.registerListener(this, gravitySensor, SensorManager.SENSOR_DELAY_GAME)
            if (linearAccelSensor != null) {
                sm.registerListener(this, linearAccelSensor, SensorManager.SENSOR_DELAY_GAME)
            }
        } else if (accelSensor != null) {
            sm.registerListener(this, accelSensor, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun suspend() {
        if (!active) return
        active = false
        gravityX = null
        lastSampleUptimeMs = 0L
        lastConsumedUptimeMs = 0L
        sensorManager?.unregisterListener(this)
    }

    fun recenter() {
        baseline = TiltBaseline()
        gravityX = null
    }

    /**
     * Called once per frame on the simulation loop with the current Display rotation
     * (`Surface.ROTATION_0`, `ROTATION_90`, `ROTATION_180`, `ROTATION_270`).
     */
    fun update(displayRotation: Int) {
        val nowMs = SystemClock.uptimeMillis()
        val sampleMs = lastSampleUptimeMs
        if (!active || sampleMs == 0L || nowMs - sampleMs >= 250L) {
            gravityX = null
            return
        }
        if (sampleMs == lastConsumedUptimeMs) return
        lastConsumedUptimeMs = sampleMs

        val nextAxis = when (displayRotation) {
            Surface.ROTATION_0 -> TiltAxis.UPRIGHT
            Surface.ROTATION_180 -> TiltAxis.INVERTED
            Surface.ROTATION_90 -> TiltAxis.HOME_RIGHT
            Surface.ROTATION_270 -> TiltAxis.HOME_LEFT
            else -> axis
        }
        if (nextAxis != axis) {
            axis = nextAxis
            recenter()
        }

        val iosGx = -rawGx / GRAVITY_EARTH
        val iosGy = -rawGy / GRAVITY_EARTH
        val magG = rawLinearMag / GRAVITY_EARTH
        val x = axis.horizontal(x = iosGx, y = iosGy)
        if (!magG.isFinite() || !x.isFinite()) {
            gravityX = null
            return
        }
        baseline.observe(gravityX = x, acceleration = magG)
        gravityX = baseline.offset(gravityX = x, sensitivity = sensitivity)
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_GRAVITY -> {
                rawGx = event.values[0].toDouble()
                rawGy = event.values[1].toDouble()
                lastSampleUptimeMs = SystemClock.uptimeMillis()
            }
            Sensor.TYPE_LINEAR_ACCELERATION -> {
                val ax = event.values[0].toDouble()
                val ay = event.values[1].toDouble()
                val az = event.values[2].toDouble()
                rawLinearMag = sqrt(ax * ax + ay * ay + az * az)
            }
            Sensor.TYPE_ACCELEROMETER -> {
                if (usesFusedSensors) return
                val ax = event.values[0].toDouble()
                val ay = event.values[1].toDouble()
                val az = event.values[2].toDouble()
                if (!lpInitialized) {
                    lpGx = ax
                    lpGy = ay
                    lpGz = az
                    lpInitialized = true
                } else {
                    val alpha = 0.8
                    lpGx = alpha * lpGx + (1.0 - alpha) * ax
                    lpGy = alpha * lpGy + (1.0 - alpha) * ay
                    lpGz = alpha * lpGz + (1.0 - alpha) * az
                }
                rawGx = lpGx
                rawGy = lpGy
                val lx = ax - lpGx
                val ly = ay - lpGy
                val lz = az - lpGz
                rawLinearMag = sqrt(lx * lx + ly * ly + lz * lz)
                lastSampleUptimeMs = SystemClock.uptimeMillis()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op
    }

    companion object {
        const val GRAVITY_EARTH: Double = 9.80665
    }
}
