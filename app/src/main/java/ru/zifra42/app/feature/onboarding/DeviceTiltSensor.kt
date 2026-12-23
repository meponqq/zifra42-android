package ru.zifra42.app.feature.onboarding

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sign
import kotlin.math.tanh

@Immutable
data class PhoneTilt(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
)

/**
 * Hardware tilt parallax reader for the 3D onboarding phone.
 * Prefers [Sensor.TYPE_GAME_ROTATION_VECTOR] (no magnetometer, drift-free for relative tilt)
 * and falls back to [Sensor.TYPE_GRAVITY]. Calibrates the user's neutral grip on activation.
 */
@Composable
fun rememberDeviceTilt(enabled: Boolean): State<PhoneTilt> {
    val tilt = remember { mutableStateOf(PhoneTilt()) }
    val inspection = LocalInspectionMode.current
    if (!enabled || inspection) {
        if (tilt.value != PhoneTilt()) tilt.value = PhoneTilt()
        return tilt
    }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(context, lifecycleOwner, enabled) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
        if (sensorManager == null || sensor == null) {
            tilt.value = PhoneTilt()
            return@DisposableEffect onDispose { }
        }

        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        var neutralPitch: Float? = null
        var neutralRoll: Float? = null
        var lastX = 0f
        var lastY = 0f
        var registered = false

        fun deadzoneDelta(value: Float, center: Float): Float {
            val delta = value - center
            val wrapped = atan2(kotlin.math.sin(delta), kotlin.math.cos(delta))
            val mag = (abs(wrapped) - 0.012f).coerceAtLeast(0f)
            return sign(wrapped) * mag
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event ?: return
                val pitch: Float
                val roll: Float
                if (event.sensor.type == Sensor.TYPE_GAME_ROTATION_VECTOR) {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    SensorManager.getOrientation(rotationMatrix, orientation)
                    pitch = orientation[1]
                    roll = orientation[2]
                } else {
                    val gx = event.values.getOrNull(0) ?: return
                    val gy = event.values.getOrNull(1) ?: return
                    val gz = event.values.getOrNull(2) ?: return
                    pitch = atan2(gy, gz)
                    roll = atan2(gx, gz)
                }
                if (!pitch.isFinite() || !roll.isFinite()) return
                val basePitch = neutralPitch ?: pitch.also { neutralPitch = it }
                val baseRoll = neutralRoll ?: roll.also { neutralRoll = it }
                val x = -0.095f * tanh(deadzoneDelta(pitch, basePitch) / 0.38f)
                val y = 0.165f * tanh(deadzoneDelta(roll, baseRoll) / 0.35f)
                if (abs(x - lastX) + abs(y - lastY) < 0.0025f) return
                lastX = x
                lastY = y
                tilt.value = PhoneTilt(x = x, y = y, z = y * 0.095f)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        fun register() {
            if (registered) return
            neutralPitch = null
            neutralRoll = null
            runCatching {
                registered = sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
            }
        }

        fun unregister() {
            if (!registered) return
            registered = false
            runCatching { sensorManager.unregisterListener(listener) }
        }

        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            register()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> register()
                Lifecycle.Event.ON_PAUSE -> {
                    unregister()
                    tilt.value = PhoneTilt()
                    lastX = 0f
                    lastY = 0f
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregister()
            tilt.value = PhoneTilt()
        }
    }
    return tilt
}
