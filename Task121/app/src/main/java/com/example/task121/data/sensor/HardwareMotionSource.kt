package com.example.task121.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.task121.data.model.MultiSensorSample
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// Subscribes to Accelerometer, Gyroscope, and Magnetometer and publishes updates via StateFlow
class HardwareMotionSource(context: Context) : SensorEventListener {

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val accelSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val magSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val _sensorFlow = MutableStateFlow(
        MultiSensorSample(
            hasHardwareSensors = (accelSensor != null || gyroSensor != null)
        )
    )
    val sensorFlow: StateFlow<MultiSensorSample> = _sensorFlow.asStateFlow()

    fun register() {
        accelSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        gyroSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        magSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun unregister() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val valid = event ?: return
        when (valid.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                _sensorFlow.update {
                    it.copy(
                        accelX = valid.values.getOrElse(0) { 0f },
                        accelY = valid.values.getOrElse(1) { 0f },
                        accelZ = valid.values.getOrElse(2) { 9.81f },
                        hasHardwareSensors = true
                    )
                }
            }

            Sensor.TYPE_GYROSCOPE -> {
                _sensorFlow.update {
                    it.copy(
                        gyroX = valid.values.getOrElse(0) { 0f },
                        gyroY = valid.values.getOrElse(1) { 0f },
                        gyroZ = valid.values.getOrElse(2) { 0f },
                        hasHardwareSensors = true
                    )
                }
            }

            Sensor.TYPE_MAGNETIC_FIELD -> {
                _sensorFlow.update {
                    it.copy(
                        magX = valid.values.getOrElse(0) { 0f },
                        magY = valid.values.getOrElse(1) { 0f },
                        magZ = valid.values.getOrElse(2) { 0f },
                        hasHardwareSensors = true
                    )
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}