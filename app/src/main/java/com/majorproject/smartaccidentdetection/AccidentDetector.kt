package com.majorproject.smartaccidentdetection

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import kotlin.math.abs
import kotlin.math.sqrt

class AccidentDetector(
    context: Context,
    private val onAccidentDetected: () -> Unit
) : SensorEventListener {

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    private var lastTriggerTime = 0L
    private val cooldownMs = 5000L

    private var lastMagnitude = SensorManager.GRAVITY_EARTH

    private var impactDetected = false
    private var rotationDetected = false
    private var lastImpactTime = 0L
    private val detectionWindow = 1500L

    fun start() {
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        gyroscope?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }

        Log.d("ACCIDENT", "Detector started")
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return

        val now = System.currentTimeMillis()

        if (now - lastTriggerTime < cooldownMs) return

        when (event.sensor.type) {

            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]

                val magnitude = sqrt(x * x + y * y + z * z)
                val delta = abs(magnitude - lastMagnitude)
                lastMagnitude = magnitude

                if (delta > 25f) {
                    impactDetected = true
                    lastImpactTime = now
                }
            }

            Sensor.TYPE_GYROSCOPE -> {
                val rotation = sqrt(
                    event.values[0] * event.values[0] +
                            event.values[1] * event.values[1] +
                            event.values[2] * event.values[2]
                )

                if (rotation > 6f) {
                    rotationDetected = true
                }
            }
        }

        if (impactDetected && rotationDetected) {

            if (now - lastImpactTime <= detectionWindow) {

                lastTriggerTime = now

                impactDetected = false
                rotationDetected = false

                Log.d("ACCIDENT", " ACCIDENT CONFIRMED")

                onAccidentDetected.invoke()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}