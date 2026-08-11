package com.stresstest.utility.stress

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import java.util.concurrent.atomic.AtomicInteger

class SensorStressModule(private val context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val activeSensors = mutableListOf<Sensor>()

    @Volatile var totalEventsProcessed: Long = 0L
        private set
    @Volatile var runningChecksum: Double = 0.0
        private set

    val registeredSensorsCount: Int
        get() = activeSensors.size

    fun start() {
        stop()
        totalEventsProcessed = 0L
        runningChecksum = 0.0

        val sensorList = sensorManager.getSensorList(Sensor.TYPE_ALL)
        for (sensor in sensorList) {
            var registered = false
            try {
                registered = sensorManager.registerListener(
                    this,
                    sensor,
                    SensorManager.SENSOR_DELAY_FASTEST
                )
            } catch (e: SecurityException) {
                // Fallback to SENSOR_DELAY_GAME if HIGH_SAMPLING_RATE_SENSORS restricted by OEM
                try {
                    registered = sensorManager.registerListener(
                        this,
                        sensor,
                        SensorManager.SENSOR_DELAY_GAME
                    )
                } catch (e2: Exception) {
                    e2.printStackTrace()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            if (registered) {
                activeSensors.add(sensor)
            }
        }
    }

    fun stop() {
        if (activeSensors.isNotEmpty()) {
            sensorManager.unregisterListener(this)
            activeSensors.clear()
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return

        totalEventsProcessed++
        
        // Perform non-trivial floating-point accumulator math to ensure OS/JVM doesn't optimize away
        var sum = 0.0
        for (i in 0 until event.values.size) {
            sum += event.values[i] * (i + 1.0)
        }
        runningChecksum += (sum * 0.001) + (event.timestamp % 1000)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op required by interface
    }
}
