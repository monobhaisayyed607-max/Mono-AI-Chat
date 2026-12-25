package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalMonoGlassTokens
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

enum class WaveformMode {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING,
}

/**
 * Real-time 120Hz reactive audio waveform visualizer with rolling envelope propagation,
 * dual luminous aurora Bezier ribbons, dynamic glow bloom, and specular glass pill bars.
 */
@Composable
fun ReactiveAudioWaveformVisualizer(
    energy: Float,
    mode: WaveformMode,
    modifier: Modifier = Modifier,
    barCount: Int = 19,
    showRibbons: Boolean = true,
    showAmbientGlow: Boolean = true,
) {
    val glass = LocalMonoGlassTokens.current
    val safeBarCount = barCount.coerceAtLeast(5)
    val latestEnergy by rememberUpdatedState(energy.coerceIn(0f, 1f))
    val latestMode by rememberUpdatedState(mode)

    // Pre-allocated state buffers to avoid per-frame allocations at 120Hz
    val envelope = remember(safeBarCount) { FloatArray(safeBarCount) { 0.08f } }
    val displayBars = remember(safeBarCount) { FloatArray(safeBarCount) { 0.08f } }
    val upperPath = remember { Path() }
    val lowerPath = remember { Path() }

    val phaseState = remember { floatArrayOf(0f) }
    val smoothEnergyState = remember { floatArrayOf(0.08f) }
    val shiftAccumState = remember { floatArrayOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) {
                    1f / 60f
                } else {
                    ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                }
                lastNanos = frameNanos

                val currentMode = latestMode
                val targetEnergy = when (currentMode) {
                    WaveformMode.LISTENING -> latestEnergy.coerceIn(0.08f, 1f)
                    WaveformMode.SPEAKING -> (latestEnergy * 0.92f + 0.14f).coerceIn(0.14f, 1f)
                    WaveformMode.PROCESSING -> 0.42f
                    WaveformMode.IDLE -> 0.06f
                }

                // Asymmetric attack/release makes voice spikes snappy and decay silky smooth
                val currentSmooth = smoothEnergyState[0]
                val lerpRate = if (targetEnergy > currentSmooth) 18f else 7.5f
                val alpha = (dt * lerpRate).coerceIn(0f, 1f)
                val nextSmooth = currentSmooth + (targetEnergy - currentSmooth) * alpha
                smoothEnergyState[0] = nextSmooth

                val phaseSpeed = when (currentMode) {
                    WaveformMode.LISTENING -> 6.8f + nextSmooth * 4.2f
                    WaveformMode.SPEAKING -> 7.4f + nextSmooth * 3.8f
                    WaveformMode.PROCESSING -> 5.6f
                    WaveformMode.IDLE -> 1.8f
                }
                phaseState[0] = (phaseState[0] + dt * phaseSpeed) % (200f * PI.toFloat())
                val phase = phaseState[0]

                // Shift the rolling envelope outward from the center ~24 times per second when active
                val shiftInterval = when (currentMode) {
                    WaveformMode.LISTENING, WaveformMode.SPEAKING -> 0.038f
                    WaveformMode.PROCESSING -> 0.055f
                    WaveformMode.IDLE -> 0.095f
                }
                shiftAccumState[0] += dt
                if (shiftAccumState[0] >= shiftInterval) {
                    shiftAccumState[0] = 0f
                    val mid = safeBarCount / 2
                    for (i in 0 until mid) {
                        envelope[i] = envelope[i + 1]
                    }
                    for (i in safeBarCount - 1 downTo mid + 1) {
                        envelope[i] = envelope[i - 1]
                    }
                    val flutter = 0.72f + 0.28f * sin(phase * 1.9f + nextSmooth * 4.0f)
                    envelope[mid] = when (currentMode) {
                        WaveformMode.LISTENING -> (nextSmooth * flutter).coerceIn(0.08f, 1f)
                        WaveformMode.SPEAKING -> (nextSmooth * (0.68f + 0.32f * abs(sin(phase * 1.4f)))).coerceIn(0.12f, 1f)
                        WaveformMode.PROCESSING -> 0.28f + 0.26f * abs(sin(phase * 0.9f))
                        WaveformMode.IDLE -> 0.07f + 0.04f * abs(sin(phase * 0.7f))
                    }
                }

                // Compute smooth per-bar heights combining rolling history + harmonic shimmer + bell curve
                val centerIndex = (safeBarCount - 1) / 2f
                val maxDist = centerIndex.coerceAtLeast(1f)
                val barLerp = (dt * 16f).coerceIn(0f, 1f)
                for (i in 0 until safeBarCount) {
                    val normDist = abs(i - centerIndex) / maxDist
                    val bellWeight = (1f - normDist.pow(1.65f) * 0.72f).coerceIn(0.28f, 1f)
                    val targetHeight = when (currentMode) {
                        WaveformMode.LISTENING -> {
                            val harmonic = 0.58f + 0.42f * abs(sin(phase + i * 0.62f))
                            val ripple = envelope[i] * 0.74f + nextSmooth * harmonic * 0.38f
                            (ripple * bellWeight).coerceIn(0.08f, 1f)
                        }
                        WaveformMode.SPEAKING -> {
                            val harmonic = 0.52f + 0.48f * abs(sin(phase * 1.15f + i * 0.78f))
                            val ripple = envelope[i] * 0.68f + nextSmooth * harmonic * 0.42f
                            (ripple * bellWeight).coerceIn(0.10f, 1f)
                        }
                        WaveformMode.PROCESSING -> {
                            val waveX = i.toFloat() / (safeBarCount - 1).coerceAtLeast(1)
                            val sweep = abs(sin((waveX * 3.8f) - phase * 0.65f))
                            ((0.18f + sweep * 0.62f) * bellWeight).coerceIn(0.12f, 0.88f)
                        }
                        WaveformMode.IDLE -> {
                            val breathe = 0.5f + 0.5f * sin(phase + i * 0.48f)
                            ((0.10f + breathe * 0.14f) * bellWeight).coerceIn(0.08f, 0.32f)
                        }
                    }
                    displayBars[i] += (targetHeight - displayBars[i]) * barLerp
                }

                frameTick = frameNanos
            }
        }
    }

    val primaryColor = when (mode) {
        WaveformMode.SPEAKING -> glass.orbCoral
        WaveformMode.PROCESSING -> glass.orbTertiary
        WaveformMode.LISTENING, WaveformMode.IDLE -> glass.orbPrimary
    }
    val secondaryColor = when (mode) {
        WaveformMode.SPEAKING -> glass.auroraPink
        WaveformMode.PROCESSING -> glass.orbSecondary
        WaveformMode.LISTENING, WaveformMode.IDLE -> glass.orbSecondary
    }
    val tertiaryColor = glass.orbTertiary
    val pinkColor = glass.auroraPink

    val horizontalColors = remember(primaryColor, secondaryColor, tertiaryColor, pinkColor) {
        listOf(primaryColor, secondaryColor, tertiaryColor, pinkColor, secondaryColor)
    }

    Canvas(modifier = modifier) {
        @Suppress("UNUSED_VARIABLE")
        val tick = frameTick
        if (size.minDimension <= 0f) return@Canvas

        val w = size.width
        val h = size.height
        val centerY = h / 2f
        val smoothEnergy = smoothEnergyState[0]
        val isActive = mode == WaveformMode.LISTENING || mode == WaveformMode.SPEAKING

        // 1. Dynamic ambient glow bloom behind the center of the active waveform
        if (showAmbientGlow) {
            val glowAlpha = when (mode) {
                WaveformMode.LISTENING -> 0.18f + smoothEnergy * 0.30f
                WaveformMode.SPEAKING -> 0.16f + smoothEnergy * 0.28f
                WaveformMode.PROCESSING -> 0.18f
                WaveformMode.IDLE -> 0.08f
            }
            val glowRadius = (w * (0.28f + smoothEnergy * 0.18f)).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        secondaryColor.copy(alpha = glowAlpha),
                        tertiaryColor.copy(alpha = glowAlpha * 0.55f),
                        Color.Transparent,
                    ),
                    center = Offset(w / 2f, centerY),
                    radius = glowRadius,
                ),
                radius = glowRadius,
                center = Offset(w / 2f, centerY),
            )
        }

        // 2. Subtle horizontal baseline glass filament
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    glass.specularHighlight.copy(alpha = if (glass.isDark) 0.24f else 0.42f),
                    secondaryColor.copy(alpha = if (isActive) 0.38f else 0.18f),
                    glass.specularHighlight.copy(alpha = if (glass.isDark) 0.24f else 0.42f),
                    Color.Transparent,
                ),
            ),
            start = Offset(0f, centerY),
            end = Offset(w, centerY),
            strokeWidth = 1.dp.toPx(),
            cap = StrokeCap.Round,
        )

        val slotWidth = w / safeBarCount
        val barWidth = (slotWidth * 0.54f).coerceIn(2.2.dp.toPx(), 6.dp.toPx())
        val minBarHeight = 4.dp.toPx().coerceAtMost(h * 0.34f)
        val maxBarHeight = h * 0.96f

        // 3. Mirrored luminous Bezier aurora ribbons threading behind the bars
        if (showRibbons && (isActive || mode == WaveformMode.PROCESSING)) {
            upperPath.reset()
            lowerPath.reset()

            for (i in 0 until safeBarCount) {
                val x = slotWidth * i + slotWidth / 2f
                val halfAmp = (minBarHeight + (maxBarHeight - minBarHeight) * displayBars[i]) * 0.42f
                val yTop = centerY - halfAmp
                val yBottom = centerY + halfAmp
                if (i == 0) {
                    upperPath.moveTo(x, yTop)
                    lowerPath.moveTo(x, yBottom)
                } else {
                    val prevX = slotWidth * (i - 1) + slotWidth / 2f
                    val prevHalf = (minBarHeight + (maxBarHeight - minBarHeight) * displayBars[i - 1]) * 0.42f
                    val midX = (prevX + x) / 2f
                    upperPath.quadraticTo(prevX, centerY - prevHalf, midX, (centerY - prevHalf + yTop) / 2f)
                    lowerPath.quadraticTo(prevX, centerY + prevHalf, midX, (centerY + prevHalf + yBottom) / 2f)
                }
            }

            val ribbonBrush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    primaryColor.copy(alpha = (0.58f + smoothEnergy * 0.24f).coerceIn(0f, 0.92f)),
                    secondaryColor.copy(alpha = (0.64f + smoothEnergy * 0.24f).coerceIn(0f, 0.96f)),
                    tertiaryColor.copy(alpha = (0.60f + smoothEnergy * 0.22f).coerceIn(0f, 0.94f)),
                    pinkColor.copy(alpha = (0.56f + smoothEnergy * 0.22f).coerceIn(0f, 0.90f)),
                    Color.Transparent,
                ),
            )
            val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            drawPath(path = upperPath, brush = ribbonBrush, style = stroke)
            drawPath(path = lowerPath, brush = ribbonBrush, style = stroke)
        }

        // 4. Rounded multi-color glass pill bars with top specular cap highlights
        for (i in 0 until safeBarCount) {
            val frac = displayBars[i].coerceIn(0f, 1f)
            val barHeight = (minBarHeight + (maxBarHeight - minBarHeight) * frac)
                .coerceIn(minBarHeight, maxBarHeight)
            val x = slotWidth * i + (slotWidth - barWidth) / 2f
            val y = centerY - barHeight / 2f
            val colorIdx = i % horizontalColors.size
            val nextIdx = (colorIdx + 1) % horizontalColors.size
            val barAlpha = when (mode) {
                WaveformMode.LISTENING -> 0.88f + frac * 0.12f
                WaveformMode.SPEAKING -> 0.90f + frac * 0.10f
                WaveformMode.PROCESSING -> 0.76f + frac * 0.24f
                WaveformMode.IDLE -> 0.56f + frac * 0.22f
            }.coerceIn(0.45f, 1f)

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        horizontalColors[colorIdx].copy(alpha = barAlpha),
                        horizontalColors[nextIdx].copy(alpha = barAlpha * 0.90f),
                        horizontalColors[colorIdx].copy(alpha = barAlpha),
                    ),
                    startY = y,
                    endY = y + barHeight,
                ),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )

            // Crisp white specular tip glint on louder active bars
            if (isActive && frac > 0.34f) {
                val capRadius = (barWidth * 0.32f).coerceAtLeast(1f)
                drawCircle(
                    color = Color.White.copy(alpha = ((frac - 0.30f) * 0.85f).coerceIn(0f, 0.72f)),
                    radius = capRadius,
                    center = Offset(x + barWidth / 2f, y + barWidth * 0.48f),
                )
            }
        }
    }
}
