package com.example.prayer

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.location.Location
import android.location.LocationManager
import android.view.Display
import android.view.Surface
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class CompassReading(
    val azimuthDeg: Float,
    val hasSensor: Boolean,
    val needsCalibration: Boolean
)

class QiblaSensorManager(private val context: Context) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val displayManager = context.getSystemService(DisplayManager::class.java)

    val compassFlow: Flow<CompassReading> = callbackFlow {
        val rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationVector == null && (accelerometer == null || magnetometer == null)) {
            trySend(CompassReading(0f, hasSensor = false, needsCalibration = false))
            awaitClose { }
            return@callbackFlow
        }

        val accelReading = FloatArray(3)
        val magnetReading = FloatArray(3)
        var hasAccel = false
        var hasMagnet = false
        val rotationMatrix = FloatArray(9)
        val remappedMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)
        var smoothedAzimuth = 0f
        var initialized = false
        var needsCalibration = false

        fun emitAzimuthFromMatrix(matrix: FloatArray) {
            val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
            when (rotation) {
                Surface.ROTATION_90 -> SensorManager.remapCoordinateSystem(
                    matrix, SensorManager.AXIS_Y, SensorManager.AXIS_MINUS_X, remappedMatrix
                )
                Surface.ROTATION_180 -> SensorManager.remapCoordinateSystem(
                    matrix, SensorManager.AXIS_MINUS_X, SensorManager.AXIS_MINUS_Y, remappedMatrix
                )
                Surface.ROTATION_270 -> SensorManager.remapCoordinateSystem(
                    matrix, SensorManager.AXIS_MINUS_Y, SensorManager.AXIS_X, remappedMatrix
                )
                else -> System.arraycopy(matrix, 0, remappedMatrix, 0, 9)
            }

            SensorManager.getOrientation(remappedMatrix, orientationAngles)
            val rawDeg = ((Math.toDegrees(orientationAngles[0].toDouble()).toFloat() + 360f) % 360f)
            if (!initialized) {
                smoothedAzimuth = rawDeg
                initialized = true
            } else {
                var delta = rawDeg - smoothedAzimuth
                while (delta > 180f) delta -= 360f
                while (delta < -180f) delta += 360f
                smoothedAzimuth = (smoothedAzimuth + delta * 0.18f + 360f) % 360f
            }
            trySend(CompassReading(smoothedAzimuth, hasSensor = true, needsCalibration = needsCalibration))
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        emitAzimuthFromMatrix(rotationMatrix)
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, accelReading, 0, 3)
                        hasAccel = true
                        if (hasMagnet) {
                            if (SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magnetReading)) {
                                emitAzimuthFromMatrix(rotationMatrix)
                            }
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, magnetReading, 0, 3)
                        hasMagnet = true
                        if (hasAccel) {
                            if (SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magnetReading)) {
                                emitAzimuthFromMatrix(rotationMatrix)
                            }
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    needsCalibration = accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
                        accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW
                }
            }
        }

        if (rotationVector != null) {
            sensorManager.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_UI)
        } else {
            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
            sensorManager.registerListener(listener, magnetometer, SensorManager.SENSOR_DELAY_UI)
        }

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }

    @SuppressLint("MissingPermission")
    fun getLastKnownLocation(): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: Location? = null
        for (provider in providers) {
            try {
                if (lm.isProviderEnabled(provider)) {
                    val loc = lm.getLastKnownLocation(provider) ?: continue
                    if (best == null || loc.accuracy < best.accuracy) {
                        best = loc
                    }
                }
            } catch (_: SecurityException) {
            }
        }
        return best
    }
}
