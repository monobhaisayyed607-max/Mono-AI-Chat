package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.AssistantStatus
import com.example.ui.theme.LocalMonoGlassTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val PARTICLE_COUNT = 60
private const val SHOCKWAVE_COUNT = 4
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
    val orbBlue = glass.orbPrimary
    val orbCyan = glass.orbSecondary
    val orbPurple = glass.orbTertiary
    val orbCoral = glass.orbCoral
    val orbCoreTint = glass.orbCoreTint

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
    var frameTick by remember { mutableLongStateOf(0L) }

    val latestStatus by rememberUpdatedState(status)
    val latestEnergy by rememberUpdatedState(targetEnergy)

    LaunchedEffect(Unit) {
        var lastFrameNanos = 0L
        var prevEnergy = 0f
        var smoothedEnergy = 0f
        var lastShockwaveTimeMs = 0L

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
                val lerpRate = if (rawEnergy > smoothedEnergy) 16f else 7f
                smoothedEnergy += (rawEnergy - smoothedEnergy) * (lerpRate * dt).coerceAtMost(1f)

                val energyDelta = rawEnergy - prevEnergy
                prevEnergy = rawEnergy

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
            modifier = Modifier.size(orbSize + 36.dp),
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

                // 3D Liquid Glass Core Sphere with multi-color refraction
                val sphereGradient = if (glass.isDark) {
                    Brush.radialGradient(
                        colors = listOf(
                            orbPurple.copy(alpha = 0.42f + animatedEnergy * 0.18f),
                            orbBlue.copy(alpha = 0.46f + animatedEnergy * 0.18f),
                            orbCoreTint.copy(alpha = 0.94f),
                        ),
                        center = center - Offset(activeRadius * 0.28f, activeRadius * 0.28f),
                        radius = activeRadius * 1.25f,
                    )
                } else {
                    Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.96f),
                            orbCyan.copy(alpha = 0.20f + animatedEnergy * 0.14f),
                            orbPurple.copy(alpha = 0.24f + animatedEnergy * 0.14f),
                            orbCoral.copy(alpha = 0.14f + animatedEnergy * 0.10f),
                        ),
                        center = center - Offset(activeRadius * 0.30f, activeRadius * 0.30f),
                        radius = activeRadius * 1.35f,
                    )
                }
                drawCircle(
                    brush = sphereGradient,
                    radius = activeRadius,
                    center = center,
                )

                // Crisp 3D glass rim
                drawCircle(
                    color = if (glass.isDark) {
                        orbCyan.copy(alpha = 0.42f)
                    } else {
                        Color.White.copy(alpha = 0.94f)
                    },
                    radius = activeRadius,
                    center = center,
                    style = Stroke(width = 1.6.dp.toPx()),
                )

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

                // Inner dual-harmonic multi-color waveform inside the orb
                val waveWidth = activeRadius * 1.38f
                val startX = center.x - waveWidth / 2f
                val steps = 40
                val amplitude = when (status) {
                    AssistantStatus.IDLE -> activeRadius * 0.08f
                    AssistantStatus.LISTENING -> activeRadius * (0.14f + animatedEnergy * 0.38f)
                    AssistantStatus.PROCESSING -> activeRadius * 0.22f
                    AssistantStatus.THINKING -> activeRadius * 0.17f
                    AssistantStatus.SPEAKING -> activeRadius * (0.16f + animatedEnergy * 0.36f)
                }

                val pathPrimary = Path()
                val pathSecondary = Path()
                for (i in 0..steps) {
                    val t = i / steps.toFloat()
                    val x = startX + waveWidth * t
                    val envelope = sin(t * PI).toFloat()
                    val freqMult = if (status == AssistantStatus.SPEAKING) 3.8f else 2.4f
                    val y1 = center.y + sin(t * PI * freqMult + phase * 2f).toFloat() * amplitude * envelope
                    val y2 = center.y + cos(t * PI * (freqMult * 0.85f) - phase * 2.2f).toFloat() * (amplitude * 0.65f) * envelope
                    if (i == 0) {
                        pathPrimary.moveTo(x, y1)
                        pathSecondary.moveTo(x, y2)
                    } else {
                        pathPrimary.lineTo(x, y1)
                        pathSecondary.lineTo(x, y2)
                    }
                }

                val multiWaveBrush = Brush.horizontalGradient(
                    colors = listOf(orbBlue, orbCyan, orbPurple, orbCoral),
                    startX = startX,
                    endX = startX + waveWidth,
                )
                drawPath(
                    path = pathSecondary,
                    color = orbPurple.copy(alpha = 0.65f),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
                )
                drawPath(
                    path = pathPrimary,
                    brush = multiWaveBrush,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round),
                )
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
