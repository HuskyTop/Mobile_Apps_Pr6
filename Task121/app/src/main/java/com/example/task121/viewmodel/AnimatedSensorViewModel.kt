package com.example.task121.viewmodel

import android.app.Application
import android.hardware.SensorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.task121.data.model.AnimatedDashboardSettings
import com.example.task121.data.model.AnimatedSensorDashboardState
import com.example.task121.data.model.AnimationResponseMode
import com.example.task121.data.model.DashboardColorTheme
import com.example.task121.data.model.FocusedSensorChannel
import com.example.task121.data.model.HorizonCalibration
import com.example.task121.data.model.MultiSensorSample
import com.example.task121.data.sensor.HardwareMotionSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// ViewModel orchestrating multi-layered StateFlow reactivity across sensors, animations, and settings
class AnimatedSensorViewModel(application: Application) : AndroidViewModel(application) {

    private val motionSource = HardwareMotionSource(application)

    private val _simulatedSample = MutableStateFlow<MultiSensorSample?>(null)
    private val _settings = MutableStateFlow(AnimatedDashboardSettings())
    private val _calibration = MutableStateFlow(HorizonCalibration())
    private val _focusedChannel = MutableStateFlow(FocusedSensorChannel.COMBINED)
    private val _isSimulationActive = MutableStateFlow(false)

    private val _accelHistory = MutableStateFlow<List<Float>>(emptyList())
    private val _gyroHistory = MutableStateFlow<List<Float>>(emptyList())

    private var simJob: Job? = null
    private var lastHistoryUpdateMs = 0L

    // Merges hardware StateFlow with interactive/simulated overrides
    private val activeSampleFlow: StateFlow<MultiSensorSample> = combine(
        motionSource.sensorFlow,
        _simulatedSample
    ) { hardware, override ->
        val current = override ?: hardware
        appendHistoryPoint(current)
        current
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MultiSensorSample()
    )

    // Reactive UI state combining sensor vectors, calibration, scale, focus, and rolling buffers
    val uiState: StateFlow<AnimatedSensorDashboardState> = combine(
        activeSampleFlow,
        _settings,
        _calibration,
        _focusedChannel,
        _accelHistory,
        _gyroHistory,
        _isSimulationActive
    ) { values ->
        val sample = values[0] as MultiSensorSample
        val settings = values[1] as AnimatedDashboardSettings
        val cal = values[2] as HorizonCalibration
        val focus = values[3] as FocusedSensorChannel
        @Suppress("UNCHECKED_CAST")
        val accelHist = values[4] as List<Float>
        @Suppress("UNCHECKED_CAST")
        val gyroHist = values[5] as List<Float>
        val simActive = values[6] as Boolean

        // Compute Roll and Pitch angles in degrees from Accelerometer components
        val rawRoll = Math.toDegrees(
            atan2(sample.accelX.toDouble(), sqrt((sample.accelY * sample.accelY + sample.accelZ * sample.accelZ).toDouble()))
        ).toFloat()
        val rawPitch = Math.toDegrees(
            atan2(sample.accelY.toDouble(), sqrt((sample.accelX * sample.accelX + sample.accelZ * sample.accelZ).toDouble()))
        ).toFloat()

        val roll = rawRoll - cal.rollZeroDeg
        val pitch = rawPitch - cal.pitchZeroDeg
        val totalTilt = hypot(roll.toDouble(), pitch.toDouble()).toFloat().coerceIn(0f, 90f)
        val tiltRatio = (totalTilt / 60f).coerceIn(0f, 1f)

        val accelMag = sqrt(
            sample.accelX * sample.accelX +
                    sample.accelY * sample.accelY +
                    sample.accelZ * sample.accelZ
        )
        val gyroMag = sqrt(
            sample.gyroX * sample.gyroX +
                    sample.gyroY * sample.gyroY +
                    sample.gyroZ * sample.gyroZ
        )

        val heading = computeCompassHeading(sample)

        // Apply user-configured scale multiplier to 2D vector displacements
        val scale = settings.scaleMultiplier
        val bubbleX = ((-roll / 45f) * scale).coerceIn(-1f, 1f)
        val bubbleY = ((pitch / 45f) * scale).coerceIn(-1f, 1f)
        val gyroVecX = ((sample.gyroY / 3.8f) * scale).coerceIn(-1f, 1f)
        val gyroVecY = ((-sample.gyroX / 3.8f) * scale).coerceIn(-1f, 1f)

        AnimatedSensorDashboardState(
            sample = sample,
            settings = settings,
            focusedChannel = focus,
            rollDeg = (roll * 10f).roundToInt() / 10f,
            pitchDeg = (pitch * 10f).roundToInt() / 10f,
            tiltAngleDeg = (totalTilt * 10f).roundToInt() / 10f,
            tiltIntensityRatio = tiltRatio,
            accelMagnitude = (accelMag * 100f).roundToInt() / 100f,
            gyroMagnitude = (gyroMag * 100f).roundToInt() / 100f,
            headingDeg = (heading * 10f).roundToInt() / 10f,
            cardinalLabel = headingToCardinal(heading),
            bubbleNormX = bubbleX,
            bubbleNormY = bubbleY,
            gyroNormX = gyroVecX,
            gyroNormY = gyroVecY,
            accelHistory = accelHist,
            gyroHistory = gyroHist,
            isSimulationActive = simActive
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AnimatedSensorDashboardState()
    )

    fun startSensors() {
        motionSource.register()
    }

    fun stopSensors() {
        motionSource.unregister()
    }

    fun onThemeSelected(theme: DashboardColorTheme) {
        _settings.value = _settings.value.copy(theme = theme)
    }

    fun onScaleChanged(scale: Float) {
        _settings.value = _settings.value.copy(scaleMultiplier = scale.coerceIn(0.5f, 2.5f))
    }

    fun onAnimationModeSelected(mode: AnimationResponseMode) {
        _settings.value = _settings.value.copy(animationMode = mode)
    }

    fun onFocusChannelSelected(channel: FocusedSensorChannel) {
        _focusedChannel.value = if (_focusedChannel.value == channel) {
            FocusedSensorChannel.COMBINED
        } else {
            channel
        }
    }

    fun toggleAccelVector() {
        _settings.value = _settings.value.copy(
            showAccelerometerVector = !_settings.value.showAccelerometerVector
        )
    }

    fun toggleGyroVector() {
        _settings.value = _settings.value.copy(
            showGyroscopeVector = !_settings.value.showGyroscopeVector
        )
    }

    fun toggleCompassRing() {
        _settings.value = _settings.value.copy(
            showCompassRing = !_settings.value.showCompassRing
        )
    }

    // Calibrates current device tilt angle as zero reference point
    fun calibrateZero() {
        val s = activeSampleFlow.value
        val curRoll = Math.toDegrees(
            atan2(s.accelX.toDouble(), sqrt((s.accelY * s.accelY + s.accelZ * s.accelZ).toDouble()))
        ).toFloat()
        val curPitch = Math.toDegrees(
            atan2(s.accelY.toDouble(), sqrt((s.accelX * s.accelX + s.accelZ * s.accelZ).toDouble()))
        ).toFloat()
        _calibration.value = HorizonCalibration(pitchZeroDeg = curPitch, rollZeroDeg = curRoll)
    }

    fun resetCalibration() {
        _calibration.value = HorizonCalibration()
    }

    // Interactive touch-drag gesture allowing user to tilt the horizon directly on screen
    fun onManualHorizonDrag(normX: Float, normY: Float) {
        if (_isSimulationActive.value) return
        val cx = normX.coerceIn(-1f, 1f)
        val cy = normY.coerceIn(-1f, 1f)

        val ax = -cx * 7.5f
        val ay = cy * 7.5f
        val az = sqrt((9.81f * 9.81f - ax * ax - ay * ay).coerceAtLeast(15f))

        val gx = -cy * 2.5f
        val gy = cx * 2.5f
        val gz = (cx + cy) * 1.1f

        val headingRad = atan2(cx.toDouble(), (-cy).toDouble())
        _simulatedSample.value = MultiSensorSample(
            accelX = ax,
            accelY = ay,
            accelZ = az,
            gyroX = gx,
            gyroY = gy,
            gyroZ = gz,
            magX = (34.0 * sin(headingRad)).toFloat(),
            magY = (34.0 * cos(headingRad)).toFloat(),
            magZ = -40f
        )
    }

    // Continuous harmonic motion generator for testing multi-sensor animations on emulators
    fun toggleSimulation(enabled: Boolean) {
        _isSimulationActive.value = enabled
        simJob?.cancel()
        if (!enabled) {
            _simulatedSample.value = null
            return
        }

        simJob = viewModelScope.launch {
            var phase = 0.0
            while (isActive) {
                phase += 0.11
                val ax = (5.2 * sin(phase)).toFloat()
                val ay = (4.1 * cos(phase * 0.8)).toFloat()
                val az = sqrt((9.81f * 9.81f - ax * ax - ay * ay).coerceAtLeast(22f))

                val gx = (2.1 * cos(phase * 1.15)).toFloat()
                val gy = (1.7 * sin(phase * 0.95)).toFloat()
                val gz = (1.3 * sin(phase * 0.65)).toFloat()

                val azimuthRad = phase * 0.5
                _simulatedSample.value = MultiSensorSample(
                    accelX = ax,
                    accelY = ay,
                    accelZ = az,
                    gyroX = gx,
                    gyroY = gy,
                    gyroZ = gz,
                    magX = (35.0 * sin(azimuthRad)).toFloat(),
                    magY = (35.0 * cos(azimuthRad)).toFloat(),
                    magZ = -41f
                )
                delay(55L)
            }
        }
    }

    private fun appendHistoryPoint(sample: MultiSensorSample) {
        val now = System.currentTimeMillis()
        if (now - lastHistoryUpdateMs < 110L) return
        lastHistoryUpdateMs = now

        val aMag = sqrt(sample.accelX * sample.accelX + sample.accelY * sample.accelY + sample.accelZ * sample.accelZ)
        val gMag = sqrt(sample.gyroX * sample.gyroX + sample.gyroY * sample.gyroY + sample.gyroZ * sample.gyroZ)

        _accelHistory.value = (_accelHistory.value + aMag).takeLast(36)
        _gyroHistory.value = (_gyroHistory.value + gMag).takeLast(36)
    }

    private fun computeCompassHeading(sample: MultiSensorSample): Float {
        val rotMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        val gravity = floatArrayOf(sample.accelX, sample.accelY, sample.accelZ)
        val geomag = floatArrayOf(sample.magX, sample.magY, sample.magZ)

        return if (SensorManager.getRotationMatrix(rotMatrix, null, gravity, geomag)) {
            SensorManager.getOrientation(rotMatrix, orientation)
            val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
            (deg + 360f) % 360f
        } else {
            val deg = Math.toDegrees(atan2(sample.magX.toDouble(), sample.magY.toDouble())).toFloat()
            (deg + 360f) % 360f
        }
    }

    private fun headingToCardinal(deg: Float): String {
        val dirs = listOf("Пн", "Пн-Сх", "Сх", "Пд-Сх", "Пд", "Пд-Зх", "Зх", "Пн-Зх")
        val idx = (((deg + 22.5f) % 360f) / 45f).toInt()
        return dirs[idx.coerceIn(0, 7)]
    }

    override fun onCleared() {
        simJob?.cancel()
        motionSource.unregister()
        super.onCleared()
    }
}