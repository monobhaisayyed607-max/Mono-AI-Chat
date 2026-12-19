package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GlowIntensityMode
import com.example.ui.theme.LocalMonoGlassTokens
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun AssistantOverlay(
    isListening: Boolean,
    isProcessing: Boolean,
    hasMicPermission: Boolean,
    partialTranscript: String,
    finalTranscript: String,
    errorMessage: String?,
    rmsLevel: Float,
    glowOnTouchEnabled: Boolean,
    glowIntensityMode: GlowIntensityMode,
    onToggleListening: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onExpandToChat: (String?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val glass = LocalMonoGlassTokens.current
    val scope = rememberCoroutineScope()

    val enterProgress = remember { Animatable(0f) }
    val dockOffsetY = remember { Animatable(1f) }
    val dockScale = remember { Animatable(0.91f) }

    LaunchedEffect(Unit) {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        launch {
            enterProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            )
        }
        launch {
            dockOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 340f),
            )
        }
        launch {
            dockScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.76f, stiffness = 380f),
            )
        }
    }

    val animateDismiss: (() -> Unit) -> Unit = { after ->
        scope.launch {
            launch {
                enterProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                )
            }
            launch {
                dockScale.animateTo(
                    targetValue = 0.94f,
                    animationSpec = tween(durationMillis = 160),
                )
            }
            dockOffsetY.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
            )
            after()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "assistant_aurora_loop")
    val auroraAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "aurora_rotation",
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "aurora_pulse",
    )
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "voice_wave_phase",
    )

    val smoothedRms by animateFloatAsState(
        targetValue = if (isListening) rmsLevel.coerceIn(0.08f, 1f) else if (isProcessing) 0.42f else 0.05f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "smoothed_rms",
    )

    val auroraColors = remember(glass.orbPrimary, glass.orbSecondary, glass.orbTertiary, glass.auroraPink) {
        listOf(
            glass.orbPrimary,   // Blue
            glass.orbSecondary, // Cyan
            glass.orbTertiary,  // Purple
            glass.auroraPink,   // Pink
            glass.orbPrimary,   // Seamless wrap
        )
    }

    val dockShape = RoundedCornerShape(32.dp)
    val dismissInteraction = remember { MutableInteractionSource() }
    val activeTranscript = partialTranscript.ifBlank { finalTranscript }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.44f * enterProgress.value))
            .clickable(
                interactionSource = dismissInteraction,
                indication = null,
                onClick = { animateDismiss(onDismiss) },
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .graphicsLayer {
                    translationY = dockOffsetY.value * 280.dp.toPx()
                    scaleX = dockScale.value
                    scaleY = dockScale.value
                    alpha = enterProgress.value.coerceIn(0f, 1f)
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { /* consume taps inside dock */ },
                ),
        ) {
            // Outer animated multi-color aurora glow halo & sweeping border behind/around dock
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = if (isListening || isProcessing) {
                            (0.85f + 0.15f * smoothedRms) * glowPulse
                        } else {
                            0.62f * glowPulse
                        }
                    },
            ) {
                if (size.minDimension <= 0f) return@Canvas
                val corner = 34.dp.toPx()
                val strokeWidth = if (isListening) (3.0f + smoothedRms * 2.2f).dp.toPx() else 2.4.dp.toPx()
                val center = Offset(size.width / 2f, size.height / 2f)
                val ambientRadius = (size.maxDimension * 0.62f).coerceAtLeast(1f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glass.orbSecondary.copy(alpha = if (isListening) 0.42f else 0.24f),
                            glass.orbTertiary.copy(alpha = if (isListening) 0.30f else 0.16f),
                            glass.auroraPink.copy(alpha = if (isListening) 0.20f else 0.10f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = ambientRadius,
                    ),
                    radius = ambientRadius,
                    center = center,
                )

                rotate(degrees = auroraAngle, pivot = center) {
                    val sweep = Brush.sweepGradient(
                        colors = auroraColors,
                        center = center,
                    )
                    drawRoundRect(
                        brush = sweep,
                        topLeft = Offset(-strokeWidth * 0.35f, -strokeWidth * 0.35f),
                        size = Size(size.width + strokeWidth * 0.7f, size.height + strokeWidth * 0.7f),
                        cornerRadius = CornerRadius(corner, corner),
                        style = Stroke(width = strokeWidth),
                    )
                }
            }

            // Main 3D Liquid Glass floating card
            LiquidGlassSurface(
                shape = dockShape,
                elevation = 20.dp,
                isHighlighted = isListening || isProcessing,
                isDock = true,
                customBorderColor = glass.specularHighlight.copy(alpha = if (glass.isDark) 0.40f else 0.78f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(2.dp)
                    .testTag("assistant_overlay_card"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Subtle glass grab handle
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)),
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Header Row: AI spark badge + title + status + close
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            glass.orbPrimary,
                                            glass.orbSecondary,
                                            glass.orbTertiary,
                                        ),
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.assistant_overlay_title),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.2).sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = when {
                                    !hasMicPermission -> stringResource(R.string.assistant_overlay_permission_prompt)
                                    isListening -> stringResource(R.string.assistant_overlay_subtitle)
                                    isProcessing -> stringResource(R.string.status_processing)
                                    !errorMessage.isNullOrBlank() -> errorMessage
                                    else -> stringResource(R.string.assistant_overlay_ready_hint)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (!errorMessage.isNullOrBlank()) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        LiquidGlassIconButton(
                            onClick = { animateDismiss(onDismiss) },
                            glowOnTouchEnabled = glowOnTouchEnabled,
                            glowIntensityMode = glowIntensityMode,
                            modifier = Modifier.testTag("assistant_overlay_close_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.assistant_overlay_close),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Live transcript / listening wave display
                    AnimatedContent(
                        targetState = Triple(activeTranscript, isListening, hasMicPermission),
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                        label = "assistant_transcript_switch",
                        modifier = Modifier.fillMaxWidth(),
                    ) { (transcript, listeningNow, permissionGranted) ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (transcript.isNotBlank()) {
                                Text(
                                    text = transcript,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        lineHeight = 28.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            } else if (!permissionGranted) {
                                Text(
                                    text = stringResource(R.string.assistant_overlay_permission_prompt),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                Text(
                                    text = if (listeningNow) {
                                        stringResource(R.string.assistant_overlay_listening_hint)
                                    } else {
                                        stringResource(R.string.assistant_overlay_ready_hint)
                                    },
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            AuroraVoiceWaveBars(
                                isActive = listeningNow || isProcessing,
                                energy = smoothedRms,
                                phase = wavePhase,
                                colors = auroraColors,
                                modifier = Modifier
                                    .fillMaxWidth(0.68f)
                                    .height(34.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Action row: Allow Mic / Mic Toggle + Expand to full Mono AI Chat
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!hasMicPermission) {
                            LiquidGlassPressableSurface(
                                onClick = onRequestMicPermission,
                                shape = CircleShape,
                                elevation = 10.dp,
                                isHighlighted = true,
                                customFillBrush = Brush.linearGradient(
                                    colors = listOf(glass.orbPrimary, glass.orbSecondary),
                                ),
                                glowOnTouchEnabled = glowOnTouchEnabled,
                                glowIntensityMode = glowIntensityMode,
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("assistant_overlay_allow_mic_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Mic,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.assistant_overlay_allow_mic),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                    )
                                }
                            }
                        } else {
                            LiquidGlassPressableSurface(
                                onClick = onToggleListening,
                                shape = CircleShape,
                                elevation = 12.dp,
                                isHighlighted = isListening,
                                customFillBrush = if (isListening) {
                                    Brush.linearGradient(
                                        colors = listOf(
                                            glass.orbPrimary,
                                            glass.orbSecondary,
                                            glass.orbTertiary,
                                            glass.auroraPink,
                                        ),
                                    )
                                } else {
                                    null
                                },
                                customShadowColor = if (isListening) glass.orbSecondary else null,
                                glowOnTouchEnabled = glowOnTouchEnabled,
                                glowIntensityMode = glowIntensityMode,
                                modifier = Modifier
                                    .size(56.dp)
                                    .testTag("assistant_overlay_mic_button"),
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                                        contentDescription = if (isListening) {
                                            stringResource(R.string.action_stop_voice)
                                        } else {
                                            stringResource(R.string.action_start_voice)
                                        },
                                        tint = if (isListening) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }

                        LiquidGlassPressableSurface(
                            onClick = {
                                animateDismiss {
                                    onExpandToChat(activeTranscript.takeIf { it.isNotBlank() })
                                }
                            },
                            shape = CircleShape,
                            elevation = 8.dp,
                            glowOnTouchEnabled = glowOnTouchEnabled,
                            glowIntensityMode = glowIntensityMode,
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("assistant_overlay_expand_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(R.string.assistant_overlay_expand),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuroraVoiceWaveBars(
    isActive: Boolean,
    energy: Float,
    phase: Float,
    colors: List<Color>,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (size.minDimension <= 0f) return@Canvas
        val barCount = 7
        val spacing = size.width / (barCount + 1)
        val barWidth = 5.dp.toPx().coerceAtMost(spacing * 0.55f)
        val maxHeight = size.height
        val minHeight = 6.dp.toPx().coerceAtMost(maxHeight * 0.4f)
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val centerWeight = 1f - (kotlin.math.abs(i - (barCount - 1) / 2f) / ((barCount - 1) / 2f + 0.4f))
            val wave = if (isActive) {
                (0.35f + 0.65f * kotlin.math.abs(sin(phase + i * 0.72f))).coerceIn(0f, 1f)
            } else {
                0.18f + 0.08f * kotlin.math.abs(sin(phase * 0.5f + i * 0.6f))
            }
            val amplitude = if (isActive) {
                (minHeight + (maxHeight - minHeight) * wave * (0.45f + energy * 0.55f) * centerWeight)
            } else {
                minHeight + (maxHeight * 0.22f) * wave * centerWeight
            }.coerceIn(minHeight, maxHeight)

            val x = spacing * (i + 1) - barWidth / 2f
            val y = centerY - amplitude / 2f
            val colorIdx = i % (colors.size - 1)
            val barColor = colors[colorIdx].copy(alpha = if (isActive) 0.92f else 0.45f)
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, amplitude),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}
