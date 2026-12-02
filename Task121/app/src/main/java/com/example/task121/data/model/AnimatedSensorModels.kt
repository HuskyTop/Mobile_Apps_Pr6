package com.example.task121.data.model

import androidx.compose.ui.graphics.Color

// User-selectable color themes for vectors, circular gauges, and intensity transitions
enum class DashboardColorTheme(
    val title: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val calmColor: Color,
    val warningColor: Color,
    val criticalColor: Color
) {
    COBALT(
        title = "Кобальт",
        primaryColor = Color(0xFF0277BD),
        secondaryColor = Color(0xFF00ACC1),
        calmColor = Color(0xFF0288D1),
        warningColor = Color(0xFFEF6C00),
        criticalColor = Color(0xFFD32F2F)
    ),
    FOREST(
        title = "Смарагд",
        primaryColor = Color(0xFF2E7D32),
        secondaryColor = Color(0xFF26A69A),
        calmColor = Color(0xFF2E7D32),
        warningColor = Color(0xFFF9A825),
        criticalColor = Color(0xFFC62828)
    ),
    SUNSET(
        title = "Бурштин",
        primaryColor = Color(0xFFE65100),
        secondaryColor = Color(0xFFFFA000),
        calmColor = Color(0xFFEF6C00),
        warningColor = Color(0xFFAD1457),
        criticalColor = Color(0xFFB71C1C)
    ),
    INDIGO(
        title = "Індиго",
        primaryColor = Color(0xFF4527A0),
        secondaryColor = Color(0xFF7E57C2),
        calmColor = Color(0xFF5E35B1),
        warningColor = Color(0xFFE65100),
        criticalColor = Color(0xFFC62828)
    )
}

// Configurable spring physics presets controlling animation smoothness and responsiveness
enum class AnimationResponseMode(
    val title: String,
    val dampingRatio: Float,
    val stiffness: Float
) {
    SMOOTH("Плавна", 0.85f, 180f),
    BALANCED("Збалансована", 0.70f, 380f),
    SNAPPY("Миттєва", 0.58f, 750f)
}

// Synchronized focus target linking the compass, circular gauges, and waveform graph
enum class FocusedSensorChannel(val title: String) {
    COMBINED("Усі сенсори"),
    ACCELEROMETER("Акселерометр"),
    GYROSCOPE("Гіроскоп")
}

// Simultaneous raw readings collected from hardware sensors
data class MultiSensorSample(
    val accelX: Float = 0f,
    val accelY: Float = 0f,
    val accelZ: Float = 9.81f,
    val gyroX: Float = 0f,
    val gyroY: Float = 0f,
    val gyroZ: Float = 0f,
    val magX: Float = 0f,
    val magY: Float = 26f,
    val magZ: Float = -42f,
    val hasHardwareSensors: Boolean = false
)

// User customization settings for colors, vector scale, animation physics, and visible layers
data class AnimatedDashboardSettings(
    val theme: DashboardColorTheme = DashboardColorTheme.COBALT,
    val scaleMultiplier: Float = 1.25f,
    val animationMode: AnimationResponseMode = AnimationResponseMode.BALANCED,
    val showAccelerometerVector: Boolean = true,
    val showGyroscopeVector: Boolean = true,
    val showCompassRing: Boolean = true
)

// Zero-point calibration offsets for pitch and roll angles
data class HorizonCalibration(
    val pitchZeroDeg: Float = 0f,
    val rollZeroDeg: Float = 0f
)

// Complete reactive state exposed via StateFlow to Jetpack Compose UI
data class AnimatedSensorDashboardState(
    val sample: MultiSensorSample = MultiSensorSample(),
    val settings: AnimatedDashboardSettings = AnimatedDashboardSettings(),
    val focusedChannel: FocusedSensorChannel = FocusedSensorChannel.COMBINED,
    val rollDeg: Float = 0f,
    val pitchDeg: Float = 0f,
    val tiltAngleDeg: Float = 0f,
    val tiltIntensityRatio: Float = 0f,
    val accelMagnitude: Float = 9.81f,
    val gyroMagnitude: Float = 0f,
    val headingDeg: Float = 0f,
    val cardinalLabel: String = "Пн",
    val bubbleNormX: Float = 0f,
    val bubbleNormY: Float = 0f,
    val gyroNormX: Float = 0f,
    val gyroNormY: Float = 0f,
    val accelHistory: List<Float> = emptyList(),
    val gyroHistory: List<Float> = emptyList(),
    val isSimulationActive: Boolean = false
)