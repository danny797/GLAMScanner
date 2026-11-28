package com.coafina.glamscanner.utils

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.*
import kotlin.math.atan2
import kotlin.math.sqrt

data class CameraLevelState(
    val pitchAngle: Float = 0f,             // Inclinación adelante/atrás
    val rollAngle: Float = 0f,              // Inclinación lateral (0° = nivelado)
    val isHorizontallyLevel: Boolean = true,// true si rollAngle está entre -3° y +3°
    val currentHeading: Float = 0f,         // Dirección horizontal 0..360°
    val relativeHeading: Float = 0f,        // Grados girados respecto a la foto 1 (0..360°)
    val hasReferenceHeading: Boolean = false
)

/**
 * Nivelador físico y brújula de giro relativo de alta precisión.
 * Usa Game Rotation Vector (giroscopio + acelerómetro sin perturbación magnética)
 * para rastrear el giro angular exacto (0° a 360°) mientras el usuario rodea el objeto.
 */
class OrientationSensorHelper(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    // Sensor de rotación suave (sin saltos magnéticos)
    private val rotationSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
        ?: sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    // Sensor de gravedad
    private val gravitySensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
        ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    var referenceHeading by mutableStateOf<Float?>(null)
    var targetPitch by mutableStateOf<Float?>(null)

    private val _levelState = mutableStateOf(CameraLevelState())
    val levelState: State<CameraLevelState> = _levelState

    private val rotationMatrix = FloatArray(9)
    private val smoothGravity = FloatArray(3) { 0f }
    private var hasGravityInitialized = false

    private var currentHeadingVal = 0f

    fun startListening() {
        rotationSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        gravitySensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun stopListening() {
        sensorManager.unregisterListener(this)
    }

    fun calibrateCurrentAsHeadingZero() {
        referenceHeading = currentHeadingVal
    }

    fun resetHeadingReference() {
        referenceHeading = null
    }

    fun setReferencePitch(pitch: Float) {
        targetPitch = pitch
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return

        if (event.sensor.type == Sensor.TYPE_GAME_ROTATION_VECTOR || event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)

            // Proyección del vector hacia adelante de la cámara (eje -Z del dispositivo) sobre el plano de tierra horizontal
            val camDirX = -rotationMatrix[2]
            val camDirY = -rotationMatrix[5]

            // Cálculo del ángulo horizontal azimutal continuo (0..360°)
            val headingRad = atan2(camDirX.toDouble(), camDirY.toDouble())
            currentHeadingVal = ((Math.toDegrees(headingRad) + 360.0) % 360.0).toFloat()

            updateState()
        } else if (event.sensor.type == Sensor.TYPE_GRAVITY || event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            val alpha = if (!hasGravityInitialized) 0f else 0.82f
            smoothGravity[0] = alpha * smoothGravity[0] + (1f - alpha) * event.values[0]
            smoothGravity[1] = alpha * smoothGravity[1] + (1f - alpha) * event.values[1]
            smoothGravity[2] = alpha * smoothGravity[2] + (1f - alpha) * event.values[2]
            hasGravityInitialized = true

            updateState()
        }
    }

    private fun updateState() {
        val gx = smoothGravity[0]
        val gy = smoothGravity[1]
        val gz = smoothGravity[2]

        // Inclinación lateral (roll)
        val normYandZ = sqrt((gy * gy + gz * gz).toDouble()).toFloat().coerceAtLeast(0.001f)
        val rollDeg = Math.toDegrees(atan2(-gx.toDouble(), normYandZ.toDouble())).toFloat()

        // Inclinación hacia adelante / hacia la mesa (pitch)
        val pitchDeg = Math.toDegrees(atan2(gz.toDouble(), gy.toDouble().coerceAtLeast(0.001))).toFloat()

        val isLevel = kotlin.math.abs(rollDeg) <= 3.5f

        // Giro relativo respecto a la foto 1 (0° a 360°)
        val relHeading = if (referenceHeading != null) {
            ((currentHeadingVal - referenceHeading!! + 360f) % 360f)
        } else {
            0f
        }

        _levelState.value = CameraLevelState(
            pitchAngle = pitchDeg,
            rollAngle = rollDeg,
            isHorizontallyLevel = isLevel,
            currentHeading = currentHeadingVal,
            relativeHeading = relHeading,
            hasReferenceHeading = referenceHeading != null
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}

@Composable
fun rememberOrientationSensor(context: Context): OrientationSensorHelper {
    val helper = remember { OrientationSensorHelper(context) }
    DisposableEffect(Unit) {
        helper.startListening()
        onDispose {
            helper.stopListening()
        }
    }
    return helper
}
