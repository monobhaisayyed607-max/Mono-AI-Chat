package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.GlowIntensityMode
import kotlin.math.abs

@Immutable
data class GlassGlowConfig(
    val enabled: Boolean = true,
    val intensityMode: GlowIntensityMode = GlowIntensityMode.NATURAL,
)

val LocalGlassGlowConfig = compositionLocalOf { GlassGlowConfig() }

/**
 * Normalized light source vector in [-1f, 1f] used to shift specular glass reflections
 * smoothly as the user tilts their phone or drags across a glass surface.
 */
@Immutable
data class GlassLightVector(
    val x: Float = DEFAULT_LIGHT_X,
    val y: Float = DEFAULT_LIGHT_Y,
) {
    companion object {
        const val DEFAULT_LIGHT_X = -0.35f
        const val DEFAULT_LIGHT_Y = -0.45f
    }
}

private val DefaultGlassLightState: State<GlassLightVector> = mutableStateOf(GlassLightVector())

/**
 * Provides a State<GlassLightVector> so Canvas/drawWithContent blocks can read `.value`
 * exclusively in the draw phase—delivering 60/90/120Hz shifting specular reflections with
 * zero layout or composable recompositions.
 */
val LocalGlassLightVector = compositionLocalOf<State<GlassLightVector>> { DefaultGlassLightState }

@Composable
fun ProvideGlassLightVector(
    glowOnTouchEnabled: Boolean = true,
    glowIntensityMode: GlowIntensityMode = GlowIntensityMode.NATURAL,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val lightState = remember { mutableStateOf(GlassLightVector()) }

    DisposableEffect(context, lifecycleOwner) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || sensor == null) {
            return@DisposableEffect onDispose {}
        }

        var smoothedX = GlassLightVector.DEFAULT_LIGHT_X
        var smoothedY = GlassLightVector.DEFAULT_LIGHT_Y
        var isRegistered = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rawX = event.values[0]
                val rawY = event.values[1]
                val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
                    ?: Surface.ROTATION_0

                val (mappedX, mappedY) = when (rotation) {
                    Surface.ROTATION_90 -> -rawY to rawX
                    Surface.ROTATION_180 -> -rawX to -rawY
                    Surface.ROTATION_270 -> rawY to -rawX
                    else -> rawX to rawY
                }

                // Normalize around a comfortable ~42° handheld reading angle so the resting
                // screen keeps a crisp upper-left studio highlight and responds naturally to tilts.
                val targetX = (GlassLightVector.DEFAULT_LIGHT_X + (mappedX / 7.2f)).coerceIn(-1f, 1f)
                val targetY = (GlassLightVector.DEFAULT_LIGHT_Y + ((mappedY - 6.2f) / 7.2f)).coerceIn(-1f, 1f)

                // Low-pass smoothing for liquid, jitter-free reflections.
                val alpha = 0.10f
                smoothedX += (targetX - smoothedX) * alpha
                smoothedY += (targetY - smoothedY) * alpha

                val current = lightState.value
                if (abs(smoothedX - current.x) > 0.004f || abs(smoothedY - current.y) > 0.004f) {
                    lightState.value = GlassLightVector(x = smoothedX, y = smoothedY)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        fun registerSensor() {
            if (!isRegistered) {
                sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
                isRegistered = true
            }
        }

        fun unregisterSensor() {
            if (isRegistered) {
                sensorManager.unregisterListener(listener)
                isRegistered = false
            }
        }

        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            registerSensor()
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> registerSensor()
                Lifecycle.Event.ON_PAUSE -> unregisterSensor()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregisterSensor()
        }
    }

    val glowConfig = remember(glowOnTouchEnabled, glowIntensityMode) {
        GlassGlowConfig(enabled = glowOnTouchEnabled, intensityMode = glowIntensityMode)
    }

    CompositionLocalProvider(
        LocalGlassLightVector provides lightState,
        LocalGlassGlowConfig provides glowConfig,
    ) {
        content()
    }
}
