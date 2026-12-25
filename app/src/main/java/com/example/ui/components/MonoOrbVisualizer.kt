package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.AssistantStatus
import com.example.ui.theme.LocalMonoGlassTokens
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private const val PARTICLE_COUNT = 60
private const val SHOCKWAVE_COUNT = 4
private const val ORB_SPECTRUM_BAR_COUNT = 15
private const val TWO_PI = (2.0 * PI).toFloat()

private class OrbParticle(
    var angle: Float = 0f,
    var angularVelocity: Float = 0f,
    var radiusScale: Float = 1f,
    var radialVelocity: Float = 0f,
    var sizeDp: Float = 2f,
    var life: Float = 1f,
    var decayRate: Float = 0.5f,
    var colorVariant: Int = 0, // 0 = cyan, 1 = blue, 2 = purple, 3 = coral
    var isOrbitalOnly: Boolean = false,
)

private class ShockwaveRing(
    var active: Boolean = false,
    var progress: Float = 0f,
    var strength: Float = 0.5f,
    var colorVariant: Int = 0,
)

private fun resetParticle(
    particle: OrbParticle,
    status: AssistantStatus,
    energy: Float,
    isBurstSpawn: Boolean,
) {
    particle.angle = Random.nextFloat() * TWO_PI
    val roll = Random.nextFloat()
    particle.colorVariant = when {
        roll < 0.34f -> 0
        roll < 0.64f -> 1
        roll < 0.86f -> 2
        else -> 3
    }

    when {
        isBurstSpawn && (status == AssistantStatus.LISTENING || status == AssistantStatus.SPEAKING) -> {
            particle.isOrbitalOnly = false
            particle.radiusScale = 1.02f + Random.nextFloat() * 0.08f
            particle.radialVelocity = (0.45f + energy * 0.95f) * (0.8f + Random.nextFloat() * 0.5f)
            particle.angularVelocity = (Random.nextFloat() - 0.5f) * 1.4f
            particle.sizeDp = 2.0f + energy * 2.4f + Random.nextFloat() * 1.2f
            particle.life = 1f
            particle.decayRate = 0.85f + Random.nextFloat() * 0.7f
        }
        status == AssistantStatus.THINKING -> {
            particle.isOrbitalOnly = true
            particle.radiusScale = 1.38f + Random.nextFloat() * 0.42f
            particle.radialVelocity = -(0.22f + Random.nextFloat() * 0.28f)
            particle.angularVelocity = (if (Random.nextBoolean()) 1f else -1f) * (1.2f + Random.nextFloat() * 1.4f)
            particle.sizeDp = 1.6f + Random.nextFloat() * 1.8f
            particle.life = 1f
            particle.decayRate = 0.55f + Random.nextFloat() * 0.4f
        }
        status == AssistantStatus.LISTENING || status == AssistantStatus.SPEAKING -> {
            val orbital = Random.nextFloat() < 0.35f
            particle.isOrbitalOnly = orbital
            if (orbital) {
                particle.radiusScale = 1.08f + Random.nextFloat() * 0.28f
                particle.radialVelocity = (Random.nextFloat() - 0.5f) * 0.08f
                particle.angularVelocity = (if (Random.nextBoolean()) 1f else -1f) * (0.8f + energy * 1.6f)
                particle.sizeDp = 1.6f + Random.nextFloat() * 1.8f
                particle.life = 1f
                particle.decayRate = 0.45f + Random.nextFloat() * 0.35f
            } else {
                particle.radiusScale = 0.98f + Random.nextFloat() * 0.14f
                particle.radialVelocity = 0.28f + energy * 0.75f + Random.nextFloat() * 0.25f
                particle.angularVelocity = (Random.nextFloat() - 0.5f) * 1.1f
                particle.sizeDp = 1.8f + energy * 2.0f + Random.nextFloat() * 1.2f
                particle.life = 1f
                particle.decayRate = 0.75f + Random.nextFloat() * 0.55f
            }
        }
        else -> {
            particle.isOrbitalOnly = true
            particle.radiusScale = 1.08f + Random.nextFloat() * 0.55f
            particle.radialVelocity = (Random.nextFloat() - 0.5f) * 0.04f
            particle.angularVelocity = (if (Random.nextBoolean()) 1f else -1f) * (0.18f + Random.nextFloat() * 0.35f)
            particle.sizeDp = 1.4f + Random.nextFloat() * 1.6f
            particle.life = 0.5f + Random.nextFloat() * 0.5f
            particle.decayRate = 0.22f + Random.nextFloat() * 0.22f
        }
    }
}

@Composable
fun MonoOrbVisualizer(
    status: AssistantStatus,
    audioEnergy: Float,
    partialTranscript: String,
    isMuted: Boolean,
    orbSize: Dp,
    onStopSpeaking: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current
    val lightState = LocalGlassLightVector.current
    val glowConfig = LocalGlassGlowConfig.current
    val view = LocalView.current
    val rippleScope = rememberCoroutineScope()
    val orbBlue = glass.orbPrimary
    val orbCyan = glass.orbSecondary
    val orbPurple = glass.orbTertiary
    val orbCoral = glass.orbCoral
    val orbCoreTint = glass.orbCoreTint

    var isOrbPressed by remember { mutableStateOf(false) }
    var orbTouchOffset by remember { mutableStateOf<Offset?>(null) }
    var orbRippleOrigin by remember { mutableStateOf(Offset.Zero) }
    val orbRipple = remember { Animatable(0f) }
    val orbHoldBloom = remember { Animatable(0f) }

    val orbPressScale by animateFloatAsState(
        targetValue = if (isOrbPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
        label = "orb_press_scale",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "mono_orb_anim")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = TWO_PI,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )
    val rotationDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "rotation",
    )
    val breath by infiniteTransition.animateFloat(
        initialValue = 0.93f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breath",
    )

    val targetEnergy = when (status) {
        AssistantStatus.LISTENING -> audioEnergy.coerceIn(0.12f, 1f)
        AssistantStatus.PROCESSING -> 0.42f
        AssistantStatus.SPEAKING -> audioEnergy.coerceIn(0.18f, 1f)
        AssistantStatus.THINKING -> 0.35f
        AssistantStatus.IDLE -> 0f
    }

    val animatedEnergy by animateFloatAsState(
        targetValue = targetEnergy,
        animationSpec = spring(stiffness = 420f),
        label = "energy_spring",
    )

    val listeningBlend by animateFloatAsState(
        targetValue = if (status == AssistantStatus.LISTENING) 1f else 0f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "listening_waveform_blend",
    )

    val accentColor by animateColorAsState(
        targetValue = when (status) {
            AssistantStatus.IDLE -> orbBlue
            AssistantStatus.LISTENING -> orbCyan
            AssistantStatus.PROCESSING -> orbBlue
            AssistantStatus.THINKING -> orbPurple
            AssistantStatus.SPEAKING -> orbCoral
        },
        animationSpec = tween(280),
        label = "accent_color",
    )

    val particles = remember {
        List(PARTICLE_COUNT) {
            OrbParticle().also { resetParticle(it, AssistantStatus.IDLE, 0f, isBurstSpawn = false) }
        }
    }
    val shockwaves = remember { List(SHOCKWAVE_COUNT) { ShockwaveRing() } }
    // Pre-allocated buffers for the 120Hz inner audio frequency spectrum (zero GC allocations)
    val freqEnvelope = remember { FloatArray(ORB_SPECTRUM_BAR_COUNT) { 0.12f } }
    val freqDisplayBars = remember { FloatArray(ORB_SPECTRUM_BAR_COUNT) { 0.12f } }
    val freqPhaseState = remember { floatArrayOf(0f) }
    val orbClipPath = remember { Path() }
    val ribbonUpperPath = remember { Path() }
    val ribbonLowerPath = remember { Path() }
    val wavePrimaryPath = remember { Path() }
    val waveSecondaryPath = remember { Path() }
    var frameTick by remember { mutableLongStateOf(0L) }

    val latestStatus by rememberUpdatedState(status)
    val latestEnergy by rememberUpdatedState(targetEnergy)

    LaunchedEffect(Unit) {
        var lastFrameNanos = 0L
        var prevEnergy = 0f
        var smoothedEnergy = 0f
        var lastShockwaveTimeMs = 0L
        var spectrumShiftAccum = 0f

        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastFrameNanos == 0L) {
                    0.016f
                } else {
                    ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                }
                lastFrameNanos = frameNanos

                val activeStatus = latestStatus
                val rawEnergy = latestEnergy
                val lerpRate = if (rawEnergy > smoothedEnergy) 18f else 7.2f
                smoothedEnergy += (rawEnergy - smoothedEnergy) * (lerpRate * dt).coerceAtMost(1f)

                val energyDelta = rawEnergy - prevEnergy
                prevEnergy = rawEnergy

                // Update rolling center-outward audio frequency spectrum for live LISTENING feedback
                val isListeningNow = activeStatus == AssistantStatus.LISTENING
                val specSpeed = if (isListeningNow) 7.4f + smoothedEnergy * 5.2f else 2.4f
                freqPhaseState[0] = (freqPhaseState[0] + dt * specSpeed) % (200f * PI.toFloat())
                val sp = freqPhaseState[0]

                spectrumShiftAccum += dt
                val shiftStep = if (isListeningNow) 0.034f else 0.085f
                if (spectrumShiftAccum >= shiftStep) {
                    spectrumShiftAccum = 0f
                    val mid = ORB_SPECTRUM_BAR_COUNT / 2
                    for (i in 0 until mid) {
                        freqEnvelope[i] = freqEnvelope[i + 1]
                    }
                    for (i in ORB_SPECTRUM_BAR_COUNT - 1 downTo mid + 1) {
                        freqEnvelope[i] = freqEnvelope[i - 1]
                    }
                    val harmonicFlutter = 0.68f + 0.32f * abs(sin(sp * 1.85f + smoothedEnergy * 3.6f))
                    freqEnvelope[mid] = if (isListeningNow) {
                        (smoothedEnergy * harmonicFlutter + 0.14f).coerceIn(0.14f, 1f)
                    } else {
                        0.10f + 0.06f * abs(sin(sp))
                    }
                }

                val centerIdx = (ORB_SPECTRUM_BAR_COUNT - 1) / 2f
                val maxIdxDist = centerIdx.coerceAtLeast(1f)
                val barLerp = (dt * 19f).coerceIn(0f, 1f)
                for (i in 0 until ORB_SPECTRUM_BAR_COUNT) {
                    val normDist = abs(i - centerIdx) / maxIdxDist
                    // Smooth bell dome matches the circular 3D orb interior
                    val domeWeight = (1f - normDist.pow(1.48f) * 0.72f).coerceIn(0.26f, 1f)
                    val targetBar = if (isListeningNow) {
                        val bandWave = 0.48f + 0.52f * abs(sin(sp * (1.1f + (i % 3) * 0.22f) + i * 0.74f))
                        val combined = freqEnvelope[i] * 0.64f + smoothedEnergy * bandWave * 0.46f + 0.08f
                        (combined * domeWeight).coerceIn(0.10f, 1f)
                    } else {
                        ((0.10f + 0.06f * sin(sp + i * 0.55f)) * domeWeight).coerceIn(0.06f, 0.24f)
                    }
                    freqDisplayBars[i] += (targetBar - freqDisplayBars[i]) * barLerp
                }

                val nowMs = frameNanos / 1_000_000L
                val isVocalActive = activeStatus == AssistantStatus.LISTENING ||
                    activeStatus == AssistantStatus.SPEAKING

                if (isVocalActive && (energyDelta > 0.14f || (smoothedEnergy > 0.56f && nowMs - lastShockwaveTimeMs > 460L))) {
                    if (nowMs - lastShockwaveTimeMs > 240L) {
                        lastShockwaveTimeMs = nowMs
                        val slot = shockwaves.firstOrNull { !it.active } ?: shockwaves[0]
                        slot.active = true
                        slot.progress = 0f
                        slot.strength = smoothedEnergy.coerceIn(0.35f, 1f)
                        slot.colorVariant = Random.nextInt(4)

                        var burstToSpawn = (4 + (smoothedEnergy * 6).toInt()).coerceAtMost(10)
                        for (p in particles) {
                            if (burstToSpawn <= 0) break
                            if (!p.isOrbitalOnly && (p.life < 0.35f || p.radiusScale > 1.45f)) {
                                resetParticle(p, activeStatus, smoothedEnergy, isBurstSpawn = true)
                                burstToSpawn--
                            }
                        }
                    }
                }

                for (ring in shockwaves) {
                    if (ring.active) {
                        ring.progress += dt * (1.25f + ring.strength * 0.65f)
                        if (ring.progress >= 1f) {
                            ring.active = false
                            ring.progress = 0f
                        }
                    }
                }

                val energySpeedFactor = if (isVocalActive) 1f + smoothedEnergy * 1.45f else 1f
                for (p in particles) {
                    p.angle = (p.angle + p.angularVelocity * energySpeedFactor * dt) % TWO_PI
                    p.radiusScale += p.radialVelocity * dt
                    p.life -= p.decayRate * dt

                    if (p.isOrbitalOnly) {
                        p.radiusScale = p.radiusScale.coerceIn(1.02f, 1.85f)
                    }

                    val expired = p.life <= 0f || p.radiusScale > 1.92f || p.radiusScale < 0.88f
                    if (expired) {
                        resetParticle(p, activeStatus, smoothedEnergy, isBurstSpawn = false)
                    }
                }

                frameTick = frameNanos
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(orbSize + 36.dp)
                .graphicsLayer {
                    scaleX = orbPressScale
                    scaleY = orbPressScale
                }
                .pointerInput(glowConfig.enabled) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        isOrbPressed = true
                        orbTouchOffset = down.position
                        orbRippleOrigin = down.position
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        val holdJob = rippleScope.launch {
                            orbHoldBloom.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                            )
                        }
                        if (glowConfig.enabled) {
                            rippleScope.launch {
                                orbRipple.snapTo(0f)
                                orbRipple.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
                                )
                            }
                        }
                        while (true) {
                            val event = awaitPointerEvent()
                            val pointer = event.changes.firstOrNull { it.id == down.id }
                            if (pointer == null || !pointer.pressed) break
                            orbTouchOffset = pointer.position
                        }
                        holdJob.cancel()
                        isOrbPressed = false
                        orbTouchOffset = null
                        rippleScope.launch {
                            orbHoldBloom.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
                            )
                        }
                    }
                }
                .testTag("mono_orb_visualizer"),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                @Suppress("UNUSED_VARIABLE")
                val tick = frameTick

                if (size.minDimension <= 0f) return@Canvas

                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = size.minDimension * 0.27f
                val activeRadius = when (status) {
                    AssistantStatus.IDLE -> baseRadius * breath
                    AssistantStatus.LISTENING -> baseRadius * (1f + animatedEnergy * 0.25f)
                    AssistantStatus.PROCESSING -> baseRadius * (0.98f + 0.05f * sin(phase * 2.4f))
                    AssistantStatus.THINKING -> baseRadius * (0.96f + 0.06f * sin(phase * 2f))
                    AssistantStatus.SPEAKING -> baseRadius * (1f + animatedEnergy * 0.22f + 0.04f * sin(phase * 3f))
                }

                // Multi-color ambient aura behind the 3D glass orb (blue, cyan, purple, coral)
                val haloAlpha = 0.26f + animatedEnergy * 0.26f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            orbCyan.copy(alpha = haloAlpha),
                            orbPurple.copy(alpha = haloAlpha * 0.65f),
                            orbCoral.copy(alpha = haloAlpha * 0.35f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = size.minDimension * 0.50f,
                    ),
                    radius = size.minDimension * 0.50f,
                    center = center,
                )

                // Multi-color shockwave rings
                for (ring in shockwaves) {
                    if (!ring.active) continue
                    val ringColor = when (ring.colorVariant) {
                        0 -> orbCyan
                        1 -> orbBlue
                        2 -> orbPurple
                        else -> orbCoral
                    }
                    val ringRadius = activeRadius + (baseRadius * 0.92f) * ring.progress
                    val ringAlpha = (1f - ring.progress) * (0.50f + ring.strength * 0.35f)
                    drawCircle(
                        color = ringColor.copy(alpha = ringAlpha.coerceIn(0f, 1f)),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = (1.6f + ring.strength * 2f).dp.toPx()),
                    )
                }

                // Multi-color orbital sparks & radial burst particles with glowing trails
                val isVocalActive = status == AssistantStatus.LISTENING || status == AssistantStatus.SPEAKING
                for (p in particles) {
                    val dist = activeRadius * p.radiusScale
                    val cosA = cos(p.angle)
                    val sinA = sin(p.angle)
                    val pos = Offset(center.x + cosA * dist, center.y + sinA * dist)

                    val baseAlpha = when (status) {
                        AssistantStatus.IDLE -> if (glass.isDark) 0.52f else 0.64f
                        AssistantStatus.PROCESSING -> 0.78f
                        AssistantStatus.THINKING -> 0.80f
                        AssistantStatus.LISTENING, AssistantStatus.SPEAKING -> 0.66f + animatedEnergy * 0.34f
                    }
                    val alpha = (p.life.coerceIn(0f, 1f) * baseAlpha).coerceIn(0f, 1f)
                    if (alpha <= 0.02f) continue

                    val particleColor = when (p.colorVariant) {
                        0 -> orbCyan
                        1 -> orbBlue
                        2 -> orbPurple
                        else -> orbCoral
                    }
                    val dotRadius = p.sizeDp.dp.toPx() * (0.85f + animatedEnergy * 0.35f)

                    if (isVocalActive && !p.isOrbitalOnly && p.radialVelocity > 0.2f) {
                        val trailLen = dotRadius * (2.2f + animatedEnergy * 3.8f)
                        val tailStart = Offset(pos.x - cosA * trailLen, pos.y - sinA * trailLen)
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(Color.Transparent, particleColor.copy(alpha = alpha * 0.85f)),
                                start = tailStart,
                                end = pos,
                            ),
                            start = tailStart,
                            end = pos,
                            strokeWidth = dotRadius * 0.9f,
                            cap = StrokeCap.Round,
                        )
                    }

                    drawCircle(
                        color = particleColor.copy(alpha = alpha * 0.35f),
                        radius = dotRadius * 2.1f,
                        center = pos,
                    )
                    drawCircle(
                        color = particleColor.copy(alpha = alpha),
                        radius = dotRadius,
                        center = pos,
                    )
                }

                // Compute dynamic light center from both gentle device tilt & live touch drag
                val light = lightState.value
                val liveTouch = orbTouchOffset
                val specOffsetX = if (liveTouch != null) {
                    (((liveTouch.x - center.x) / activeRadius.coerceAtLeast(1f)) * 0.42f + light.x * 0.28f)
                        .coerceIn(-0.62f, 0.62f)
                } else {
                    (light.x * 0.45f).coerceIn(-0.55f, 0.55f)
                }
                val specOffsetY = if (liveTouch != null) {
                    (((liveTouch.y - center.y) / activeRadius.coerceAtLeast(1f)) * 0.42f + light.y * 0.28f)
                        .coerceIn(-0.62f, 0.62f)
                } else {
                    (light.y * 0.45f).coerceIn(-0.55f, 0.55f)
                }
                val highlightCenter = Offset(
                    x = center.x + activeRadius * specOffsetX,
                    y = center.y + activeRadius * specOffsetY,
                )

                // 3D Liquid Glass Core Sphere with multi-color refraction shifting with tilt & touch
                val sphereGradient = if (glass.isDark) {
                    Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.22f + animatedEnergy * 0.10f),
                            orbPurple.copy(alpha = 0.44f + animatedEnergy * 0.18f),
                            orbBlue.copy(alpha = 0.48f + animatedEnergy * 0.18f),
                            orbCoreTint.copy(alpha = 0.94f),
                        ),
                        center = highlightCenter,
                        radius = activeRadius * 1.28f,
                    )
                } else {
                    Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.98f),
                            orbCyan.copy(alpha = 0.22f + animatedEnergy * 0.14f),
                            orbPurple.copy(alpha = 0.24f + animatedEnergy * 0.14f),
                            orbCoral.copy(alpha = 0.14f + animatedEnergy * 0.10f),
                        ),
                        center = highlightCenter,
                        radius = activeRadius * 1.38f,
                    )
                }
                drawCircle(
                    brush = sphereGradient,
                    radius = activeRadius,
                    center = center,
                )

                val holdBloom = orbHoldBloom.value.coerceIn(0f, 1f)
                // Crisp glossy inner crescent highlight tracking tilt/touch angle & hold bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(
                                alpha = ((if (glass.isDark) 0.40f else 0.72f) + holdBloom * 0.24f).coerceIn(0f, 0.96f),
                            ),
                            Color.Transparent,
                        ),
                        center = Offset(
                            x = center.x + activeRadius * (specOffsetX * 0.85f),
                            y = center.y + activeRadius * (specOffsetY * 0.85f),
                        ),
                        radius = activeRadius * (0.56f + holdBloom * 0.16f),
                    ),
                    radius = activeRadius * 0.94f,
                    center = center,
                )

                // Crisp 3D glass rim with directional top-left specular brilliance
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(
                                alpha = ((if (glass.isDark) 0.72f else 0.98f) + holdBloom * 0.16f).coerceIn(0f, 1f),
                            ),
                            orbCyan.copy(
                                alpha = ((if (glass.isDark) 0.42f else 0.52f) + holdBloom * 0.24f).coerceIn(0f, 0.92f),
                            ),
                            orbPurple.copy(
                                alpha = ((if (glass.isDark) 0.30f else 0.34f) + holdBloom * 0.20f).coerceIn(0f, 0.82f),
                            ),
                        ),
                        start = Offset(center.x - activeRadius, center.y - activeRadius),
                        end = Offset(center.x + activeRadius, center.y + activeRadius),
                    ),
                    radius = activeRadius,
                    center = center,
                    style = Stroke(width = (1.65f + holdBloom * 0.5f).dp.toPx()),
                )

                // Expanding multi-color aurora touch ripple wave on orb press
                val rip = orbRipple.value
                if (glowConfig.enabled && rip > 0f && rip < 1f) {
                    val intensityScale = when (glowConfig.intensityMode) {
                        com.example.data.GlowIntensityMode.REALISTIC -> 1.25f
                        com.example.data.GlowIntensityMode.NATURAL -> 1.0f
                        com.example.data.GlowIntensityMode.SOFT -> 0.65f
                    }
                    val ripAlpha = ((1f - rip) * 0.65f * intensityScale).coerceIn(0f, 1f)
                    val ripRadius = (activeRadius * 0.25f + activeRadius * 1.15f * rip).coerceAtLeast(1f)
                    val ripCenter = if (orbRippleOrigin == Offset.Zero) center else orbRippleOrigin
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color.White.copy(alpha = ripAlpha * 0.45f),
                                0.35f to orbCyan.copy(alpha = ripAlpha * 0.68f),
                                0.65f to orbPurple.copy(alpha = ripAlpha * 0.48f),
                                0.88f to orbCoral.copy(alpha = ripAlpha * 0.32f),
                                1.0f to Color.Transparent,
                            ),
                            center = ripCenter,
                            radius = ripRadius,
                        ),
                        radius = ripRadius,
                        center = ripCenter,
                    )
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                orbCyan.copy(alpha = ripAlpha * 0.85f),
                                orbBlue.copy(alpha = ripAlpha * 0.80f),
                                orbPurple.copy(alpha = ripAlpha * 0.85f),
                                orbCoral.copy(alpha = ripAlpha * 0.72f),
                                orbCyan.copy(alpha = ripAlpha * 0.85f),
                            ),
                            center = ripCenter,
                        ),
                        radius = ripRadius * 0.94f,
                        center = ripCenter,
                        style = Stroke(width = (2.2f * (1f - rip * 0.5f)).dp.toPx()),
                    )
                }

                // Rotating multi-color orbital neon arcs (blue -> cyan -> purple -> coral)
                val arcRadius = activeRadius * 1.13f
                val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
                val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
                val sweep = if (status == AssistantStatus.THINKING || status == AssistantStatus.PROCESSING) 124f else 96f
                val speedMult = when (status) {
                    AssistantStatus.PROCESSING -> 1.85f
                    AssistantStatus.THINKING -> 2.1f
                    AssistantStatus.LISTENING, AssistantStatus.SPEAKING -> 1f + animatedEnergy * 0.85f
                    AssistantStatus.IDLE -> 0.8f
                }

                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(Color.Transparent, orbCyan, orbBlue, orbPurple, Color.Transparent),
                        center = center,
                    ),
                    startAngle = rotationDeg * speedMult,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round),
                )

                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(Color.Transparent, orbPurple, orbCoral, orbCyan, Color.Transparent),
                        center = center,
                    ),
                    startAngle = rotationDeg * speedMult + 180f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round),
                )

                // Inner waveforms clipped cleanly inside the glowing 3D glass sphere
                orbClipPath.reset()
                orbClipPath.addOval(
                    Rect(
                        left = center.x - activeRadius * 0.94f,
                        top = center.y - activeRadius * 0.94f,
                        right = center.x + activeRadius * 0.94f,
                        bottom = center.y + activeRadius * 0.94f,
                    ),
                )

                clipPath(orbClipPath) {
                    val waveWidth = activeRadius * 1.48f
                    val startX = center.x - waveWidth / 2f

                    val multiWaveBrush = Brush.horizontalGradient(
                        colors = listOf(orbBlue, orbCyan, orbPurple, orbCoral, orbCyan),
                        startX = startX,
                        endX = startX + waveWidth,
                    )

                    // Smooth harmonic wave ribbons (always visible; cross-faded cleanly with spectrum bars)
                    val ribbonAlpha = (1f - listeningBlend * 0.35f).coerceIn(0.45f, 1f)
                    val steps = 42
                    val amplitude = when (status) {
                        AssistantStatus.IDLE -> activeRadius * 0.08f
                        AssistantStatus.LISTENING -> activeRadius * (0.14f + animatedEnergy * 0.38f)
                        AssistantStatus.PROCESSING -> activeRadius * 0.22f
                        AssistantStatus.THINKING -> activeRadius * 0.17f
                        AssistantStatus.SPEAKING -> activeRadius * (0.16f + animatedEnergy * 0.36f)
                    }

                    wavePrimaryPath.reset()
                    waveSecondaryPath.reset()
                    for (i in 0..steps) {
                        val t = i / steps.toFloat()
                        val x = startX + waveWidth * t
                        val envelope = sin(t * PI).toFloat()
                        val freqMult = when (status) {
                            AssistantStatus.SPEAKING -> 3.8f
                            AssistantStatus.LISTENING -> 3.2f
                            else -> 2.4f
                        }
                        val y1 = center.y + sin(t * PI * freqMult + phase * 2f).toFloat() * amplitude * envelope
                        val y2 = center.y + cos(t * PI * (freqMult * 0.85f) - phase * 2.2f).toFloat() * (amplitude * 0.68f) * envelope
                        if (i == 0) {
                            wavePrimaryPath.moveTo(x, y1)
                            waveSecondaryPath.moveTo(x, y2)
                        } else {
                            wavePrimaryPath.lineTo(x, y1)
                            waveSecondaryPath.lineTo(x, y2)
                        }
                    }

                    // Soft luminous under-glow behind primary waveform
                    drawPath(
                        path = wavePrimaryPath,
                        brush = multiWaveBrush,
                        alpha = (0.28f + animatedEnergy * 0.22f) * ribbonAlpha,
                        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawPath(
                        path = waveSecondaryPath,
                        color = orbPurple.copy(alpha = 0.62f * ribbonAlpha),
                        style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawPath(
                        path = wavePrimaryPath,
                        brush = multiWaveBrush,
                        alpha = ribbonAlpha,
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                    )

                    // Live animated multi-color audio frequency spectrum bars for LISTENING state
                    if (listeningBlend > 0.01f) {
                        val specWidth = activeRadius * 1.46f
                        val specStartX = center.x - specWidth / 2f
                        val slotW = specWidth / ORB_SPECTRUM_BAR_COUNT
                        val barW = (slotW * 0.56f).coerceIn(2.6.dp.toPx(), 6.2.dp.toPx())
                        val minBarH = 5.dp.toPx()
                        val maxBarH = activeRadius * 1.24f

                        // Delicate glowing center baseline filament
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    orbCyan.copy(alpha = 0.45f * listeningBlend),
                                    Color.White.copy(alpha = 0.65f * listeningBlend),
                                    orbPurple.copy(alpha = 0.45f * listeningBlend),
                                    Color.Transparent,
                                ),
                                startX = specStartX,
                                endX = specStartX + specWidth,
                            ),
                            start = Offset(specStartX, center.y),
                            end = Offset(specStartX + specWidth, center.y),
                            strokeWidth = 1.dp.toPx(),
                            cap = StrokeCap.Round,
                        )

                        // Mirrored smooth frequency envelope aurora ribbons
                        ribbonUpperPath.reset()
                        ribbonLowerPath.reset()
                        for (i in 0 until ORB_SPECTRUM_BAR_COUNT) {
                            val x = specStartX + slotW * i + slotW / 2f
                            val halfH = (minBarH + (maxBarH - minBarH) * freqDisplayBars[i]) * 0.50f * listeningBlend
                            val yTop = center.y - halfH
                            val yBot = center.y + halfH
                            if (i == 0) {
                                ribbonUpperPath.moveTo(x, yTop)
                                ribbonLowerPath.moveTo(x, yBot)
                            } else {
                                val prevX = specStartX + slotW * (i - 1) + slotW / 2f
                                val prevHalf = (minBarH + (maxBarH - minBarH) * freqDisplayBars[i - 1]) * 0.50f * listeningBlend
                                val midX = (prevX + x) / 2f
                                ribbonUpperPath.quadraticTo(prevX, center.y - prevHalf, midX, (center.y - prevHalf + yTop) / 2f)
                                ribbonLowerPath.quadraticTo(prevX, center.y + prevHalf, midX, (center.y + prevHalf + yBot) / 2f)
                            }
                        }
                        val envBrush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                orbBlue.copy(alpha = 0.52f * listeningBlend),
                                orbCyan.copy(alpha = 0.72f * listeningBlend),
                                orbPurple.copy(alpha = 0.65f * listeningBlend),
                                orbCoral.copy(alpha = 0.56f * listeningBlend),
                                Color.Transparent,
                            ),
                            startX = specStartX,
                            endX = specStartX + specWidth,
                        )
                        drawPath(
                            path = ribbonUpperPath,
                            brush = envBrush,
                            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawPath(
                            path = ribbonLowerPath,
                            brush = envBrush,
                            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
                        )

                        // Rounded multi-color frequency pill bars (blue -> cyan -> purple -> coral -> pink)
                        val barPalette = arrayOf(orbBlue, orbCyan, orbPurple, orbCoral, glass.auroraPink)
                        for (i in 0 until ORB_SPECTRUM_BAR_COUNT) {
                            val frac = freqDisplayBars[i].coerceIn(0f, 1f)
                            val barH = ((minBarH + (maxBarH - minBarH) * frac) * listeningBlend)
                                .coerceAtLeast(minBarH * listeningBlend)
                            val x = specStartX + slotW * i + (slotW - barW) / 2f
                            val y = center.y - barH / 2f
                            val c1 = barPalette[i % barPalette.size]
                            val c2 = barPalette[(i + 1) % barPalette.size]
                            val barAlpha = ((0.76f + frac * 0.24f) * listeningBlend).coerceIn(0f, 1f)

                            // Soft glow halo per active bar
                            if (frac > 0.30f) {
                                drawRoundRect(
                                    color = c1.copy(alpha = barAlpha * 0.24f),
                                    topLeft = Offset(x - barW * 0.35f, y - 2.dp.toPx()),
                                    size = Size(barW * 1.7f, barH + 4.dp.toPx()),
                                    cornerRadius = CornerRadius(barW, barW),
                                )
                            }

                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        c1.copy(alpha = barAlpha),
                                        c2.copy(alpha = barAlpha * 0.92f),
                                        c1.copy(alpha = barAlpha),
                                    ),
                                    startY = y,
                                    endY = y + barH,
                                ),
                                topLeft = Offset(x, y),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                            )

                            // Crisp white specular peak glint on active frequency crests
                            if (frac > 0.32f) {
                                val tipR = (barW * 0.30f).coerceAtLeast(1f)
                                val tipAlpha = (((frac - 0.28f) * 0.95f) * listeningBlend).coerceIn(0f, 0.85f)
                                drawCircle(
                                    color = Color.White.copy(alpha = tipAlpha),
                                    radius = tipR,
                                    center = Offset(x + barW / 2f, y + barW * 0.45f),
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            val statusLabel = when {
                status == AssistantStatus.LISTENING -> stringResource(R.string.status_listening)
                status == AssistantStatus.PROCESSING -> stringResource(R.string.status_processing)
                status == AssistantStatus.THINKING -> stringResource(R.string.status_thinking)
                status == AssistantStatus.SPEAKING -> stringResource(R.string.status_speaking)
                isMuted -> stringResource(R.string.status_muted)
                else -> stringResource(R.string.status_ready)
            }

            LiquidGlassSurface(
                shape = CircleShape,
                elevation = 9.dp,
                isHighlighted = status != AssistantStatus.IDLE,
                customBorderColor = glass.specularHighlight.copy(alpha = 0.88f),
                customShadowColor = accentColor,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Canvas(modifier = Modifier.size(8.dp)) {
                        drawCircle(color = accentColor)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            AnimatedVisibility(
                visible = status == AssistantStatus.SPEAKING,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
            ) {
                Row {
                    Spacer(modifier = Modifier.width(10.dp))
                    LiquidGlassPressableSurface(
                        onClick = onStopSpeaking,
                        shape = RoundedCornerShape(24.dp),
                        elevation = 10.dp,
                        isHighlighted = true,
                        customBorderColor = Color.White.copy(alpha = 0.88f),
                        customShadowColor = glass.orbCoral,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("stop_speaking_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Stop,
                                contentDescription = stringResource(R.string.action_stop_speaking),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_stop_speaking),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = status == AssistantStatus.LISTENING && partialTranscript.isNotBlank(),
        ) {
            Text(
                text = "“$partialTranscript”",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
            )
        }
    }
}
