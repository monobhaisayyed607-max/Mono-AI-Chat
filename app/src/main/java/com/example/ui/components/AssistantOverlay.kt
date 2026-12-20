package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.R
import com.example.data.GlowIntensityMode
import com.example.data.VoiceLanguage
import com.example.ui.theme.LocalMonoGlassTokens
import kotlinx.coroutines.launch
import kotlin.math.abs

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
    selectedLanguage: VoiceLanguage,
    onSelectLanguage: (VoiceLanguage) -> Unit,
    onToggleListening: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onExpandToChat: (String?) -> Unit,
    onSubmitText: (String) -> Unit = onExpandToChat,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val glass = LocalMonoGlassTokens.current
    val surfaceBg = MaterialTheme.colorScheme.background
    val scope = rememberCoroutineScope()

    var typedQuery by rememberSaveable { mutableStateOf("") }
    var isExiting by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }

    // 3D Liquid Glass rise-in & morphing animatables
    val enterProgress = remember { Animatable(0f) }
    val edgeFlash = remember { Animatable(0f) }
    val dockOffsetY = remember { Animatable(1.06f) }
    val dockScale = remember { Animatable(0.90f) }
    val dockTiltX = remember { Animatable(12f) }
    val expandProgress = remember { Animatable(0f) }
    val specularSweep = remember { Animatable(-0.6f) }

    val activeTranscript = partialTranscript.ifBlank { finalTranscript }

    val launchSpringSpec = remember {
        spring<Float>(dampingRatio = 0.78f, stiffness = 280f)
    }
    val reverseSpringSpec = remember {
        spring<Float>(dampingRatio = 0.82f, stiffness = 320f)
    }

    LaunchedEffect(Unit) {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        launch {
            enterProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
            )
        }
        launch {
            edgeFlash.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            )
            edgeFlash.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            )
        }
        launch {
            dockOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = launchSpringSpec,
            )
        }
        launch {
            dockScale.animateTo(
                targetValue = 1f,
                animationSpec = launchSpringSpec,
            )
        }
        launch {
            dockTiltX.animateTo(
                targetValue = 0f,
                animationSpec = launchSpringSpec,
            )
        }
        launch {
            specularSweep.animateTo(
                targetValue = 1.6f,
                animationSpec = tween(durationMillis = 760, easing = FastOutSlowInEasing),
            )
        }
    }

    val animateDismiss: (() -> Unit) -> Unit = { after ->
        if (!isExiting) {
            isExiting = true
            scope.launch {
                val startDragDp = with(density) { dragOffsetPx.toDp() }
                if (startDragDp.value != 0f) {
                    dragOffsetPx = 0f
                }
                launch {
                    enterProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                    )
                }
                launch {
                    dockScale.animateTo(
                        targetValue = 0.90f,
                        animationSpec = reverseSpringSpec,
                    )
                }
                launch {
                    dockTiltX.animateTo(
                        targetValue = 12f,
                        animationSpec = reverseSpringSpec,
                    )
                }
                dockOffsetY.animateTo(
                    targetValue = 1.06f,
                    animationSpec = reverseSpringSpec,
                )
                after()
            }
        }
    }

    val animateExpandToChat: ((String?) -> Unit, String?) -> Unit = { callback, payload ->
        if (!isExiting) {
            isExiting = true
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            scope.launch {
                launch {
                    dockTiltX.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
                    )
                }
                launch {
                    dockScale.animateTo(
                        targetValue = 1.06f,
                        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
                    )
                }
                expandProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 290, easing = FastOutSlowInEasing),
                )
                callback(payload)
            }
        }
    }

    BackHandler(enabled = !isExiting) {
        animateDismiss(onDismiss)
    }

    // Continuous 120Hz aurora loop
    val infiniteTransition = rememberInfiniteTransition(label = "assistant_aurora_loop")
    val auroraAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isListening) 2600 else 4800,
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "aurora_rotation",
    )
    val edgeGlowAngle by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "edge_aurora_rotation",
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "aurora_pulse",
    )
    val bottomWaveShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bottom_wave_shift",
    )

    val smoothedRms by animateFloatAsState(
        targetValue = if (isListening) {
            rmsLevel.coerceIn(0.10f, 1f)
        } else if (isProcessing) {
            0.46f
        } else {
            0.06f
        },
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "smoothed_rms",
    )

    val dragExpandPreview = with(density) {
        (-dragOffsetPx / 180.dp.toPx()).coerceIn(0f, 0.55f)
    }
    val visualExpand = maxOf(expandProgress.value, dragExpandPreview).coerceIn(0f, 1f)

    val handleWidth by animateFloatAsState(
        targetValue = if (isDragging || visualExpand > 0.08f) 62f else 42f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "grab_handle_width",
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

    val dockShape = RoundedCornerShape(lerp(32.dp, 20.dp, visualExpand))
    val dismissInteraction = remember { MutableInteractionSource() }
    val velocityTracker = remember { VelocityTracker() }

    val expandThresholdPx = with(density) { 88.dp.toPx() }
    val dismissThresholdPx = with(density) { 96.dp.toPx() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Color.Black.copy(
                    alpha = (0.46f * enterProgress.value + 0.16f * visualExpand).coerceIn(0f, 0.68f),
                ),
            )
            .clickable(
                interactionSource = dismissInteraction,
                indication = null,
                onClick = { animateDismiss(onDismiss) },
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // 1. Full-screen animated colorful aurora edge glow & pulsing bottom bloom
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val baseAlpha = enterProgress.value * glowPulse
                    val boost = if (isListening || isProcessing) 0.18f + 0.18f * smoothedRms else 0f
                    val flashBoost = edgeFlash.value * 0.28f
                    alpha = (baseAlpha * (0.78f + boost) + flashBoost + 0.22f * visualExpand).coerceIn(0f, 1f)
                },
        ) {
            if (size.minDimension <= 0f) return@Canvas
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h / 2f)

            // Soft bottom-edge aurora wash rising beneath the floating dock
            val bloomHeight = h * (0.34f + 0.08f * smoothedRms + 0.28f * visualExpand)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        glass.orbTertiary.copy(alpha = 0.10f + 0.10f * smoothedRms),
                        glass.orbPrimary.copy(alpha = 0.20f + 0.14f * smoothedRms),
                        glass.orbSecondary.copy(alpha = 0.26f + 0.16f * smoothedRms),
                        glass.auroraPink.copy(alpha = 0.24f + 0.14f * smoothedRms),
                    ),
                    startY = h - bloomHeight,
                    endY = h,
                ),
                topLeft = Offset(0f, h - bloomHeight),
                size = Size(w, bloomHeight),
            )

            // Dual shifting radial aurora pools hugging the bottom left & right corners
            val leftPoolCenter = Offset(
                x = lerp(w * 0.16f, w * 0.34f, bottomWaveShift),
                y = h * 0.99f,
            )
            val rightPoolCenter = Offset(
                x = lerp(w * 0.84f, w * 0.66f, bottomWaveShift),
                y = h * 0.99f,
            )
            val poolRadius = (w * (0.58f + 0.10f * smoothedRms)).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glass.orbPrimary.copy(alpha = 0.34f),
                        glass.orbSecondary.copy(alpha = 0.20f),
                        Color.Transparent,
                    ),
                    center = leftPoolCenter,
                    radius = poolRadius,
                ),
                radius = poolRadius,
                center = leftPoolCenter,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glass.auroraPink.copy(alpha = 0.30f),
                        glass.orbTertiary.copy(alpha = 0.18f),
                        Color.Transparent,
                    ),
                    center = rightPoolCenter,
                    radius = poolRadius,
                ),
                radius = poolRadius,
                center = rightPoolCenter,
            )

            // Crisp full-screen viewport aurora border ring (iPhone side-button assist flash style)
            val flashExtraDp = edgeFlash.value * 3.5f
            val outerStroke = ((if (isListening) 6f else 4f) + flashExtraDp).dp.toPx()
            val innerHalo = ((if (isListening) 18f else 12f) + flashExtraDp * 2.4f).dp.toPx()
            val screenCorner = 38.dp.toPx()

            val outerEdgePath = Path().apply {
                fillType = PathFillType.EvenOdd
                addRoundRect(
                    RoundRect(
                        rect = Rect(0f, 0f, w, h),
                        cornerRadius = CornerRadius(screenCorner, screenCorner),
                    ),
                )
                addRoundRect(
                    RoundRect(
                        rect = Rect(
                            outerStroke,
                            outerStroke,
                            (w - outerStroke).coerceAtLeast(outerStroke),
                            (h - outerStroke).coerceAtLeast(outerStroke),
                        ),
                        cornerRadius = CornerRadius(
                            (screenCorner - outerStroke).coerceAtLeast(0f),
                            (screenCorner - outerStroke).coerceAtLeast(0f),
                        ),
                    ),
                )
            }
            val softHaloPath = Path().apply {
                fillType = PathFillType.EvenOdd
                addRoundRect(
                    RoundRect(
                        rect = Rect(0f, 0f, w, h),
                        cornerRadius = CornerRadius(screenCorner, screenCorner),
                    ),
                )
                addRoundRect(
                    RoundRect(
                        rect = Rect(
                            innerHalo,
                            innerHalo,
                            (w - innerHalo).coerceAtLeast(innerHalo),
                            (h - innerHalo).coerceAtLeast(innerHalo),
                        ),
                        cornerRadius = CornerRadius(
                            (screenCorner - innerHalo).coerceAtLeast(0f),
                            (screenCorner - innerHalo).coerceAtLeast(0f),
                        ),
                    ),
                )
            }

            clipPath(softHaloPath) {
                rotate(degrees = edgeGlowAngle, pivot = center) {
                    drawCircle(
                        brush = Brush.sweepGradient(colors = auroraColors, center = center),
                        radius = size.maxDimension * 0.9f,
                        center = center,
                        alpha = if (isListening) 0.30f else 0.16f,
                    )
                }
            }
            clipPath(outerEdgePath) {
                rotate(degrees = edgeGlowAngle, pivot = center) {
                    drawCircle(
                        brush = Brush.sweepGradient(colors = auroraColors, center = center),
                        radius = size.maxDimension * 0.9f,
                        center = center,
                        alpha = if (isListening) 0.92f else 0.56f,
                    )
                }
            }
        }

        // 2. Seamless full-screen morph layer when expanding upward into Mono AI Chat
        if (visualExpand > 0.01f) {
            val expandT = expandProgress.value.coerceIn(0f, 1f)
            val morphCorner = lerp(34.dp, 0.dp, expandT)
            val sheetScaleY = lerp(0.42f, 1f, expandT)
            val sheetScaleX = lerp(0.92f, 1f, expandT)
            val sheetAlpha = if (expandT > 0f) {
                (0.28f + 0.72f * expandT).coerceIn(0f, 1f)
            } else {
                (dragExpandPreview * 0.55f).coerceIn(0f, 0.38f)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        scaleX = if (expandT > 0f) sheetScaleX else 1f
                        scaleY = if (expandT > 0f) sheetScaleY else 0.45f + dragExpandPreview * 0.4f
                        alpha = sheetAlpha
                    }
                    .clip(RoundedCornerShape(topStart = morphCorner, topEnd = morphCorner))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                surfaceBg.copy(alpha = if (expandT > 0.55f) 1f else 0.92f),
                                surfaceBg.copy(alpha = if (expandT > 0.3f) 0.98f else 0.88f),
                            ),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (expandT > 0.15f) {
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                val iconScale = lerp(0.75f, 1.05f, expandT)
                                scaleX = iconScale
                                scaleY = iconScale
                                alpha = ((expandT - 0.15f) / 0.55f).coerceIn(0f, 1f)
                            }
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        glass.orbPrimary,
                                        glass.orbSecondary,
                                        glass.orbTertiary,
                                        glass.auroraPink,
                                    ),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
            }
        }

        // Subtle "Release to open chat" cue while swiping upward
        if (dragExpandPreview > 0.12f && expandProgress.value == 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 56.dp)
                    .graphicsLayer {
                        alpha = ((dragExpandPreview - 0.12f) / 0.25f).coerceIn(0f, 1f)
                        translationY = (1f - dragExpandPreview) * 14.dp.toPx()
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                glass.orbPrimary.copy(alpha = 0.86f),
                                glass.orbTertiary.copy(alpha = 0.86f),
                            ),
                        ),
                    )
                    .padding(horizontal = 18.dp, vertical = 9.dp),
            ) {
                Text(
                    text = stringResource(R.string.assistant_overlay_expand),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                )
            }
        }

        // 3. Main 3D Liquid Glass Floating Dock
        val dockContentAlpha = (enterProgress.value * (1f - expandProgress.value * 1.45f)).coerceIn(0f, 1f)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .graphicsLayer {
                    val baseOffsetY = dockOffsetY.value * 310.dp.toPx()
                    val dragShift = if (expandProgress.value > 0f) {
                        -expandProgress.value * 140.dp.toPx()
                    } else {
                        dragOffsetPx * if (dragOffsetPx < 0f) 0.72f else 0.92f
                    }
                    val dragScaleBoost = if (dragOffsetPx < 0f) {
                        1f + dragExpandPreview * 0.04f
                    } else {
                        1f - (dragOffsetPx / 900f).coerceIn(0f, 0.08f)
                    }
                    val dragTilt = (dragOffsetPx / 26f).coerceIn(-6f, 12f)

                    transformOrigin = TransformOrigin(0.5f, 1f)
                    cameraDistance = 14f * density.density
                    translationY = baseOffsetY + dragShift
                    scaleX = (dockScale.value * dragScaleBoost).coerceIn(0.82f, 1.08f)
                    scaleY = (dockScale.value * dragScaleBoost).coerceIn(0.82f, 1.08f)
                    rotationX = dockTiltX.value + dragTilt
                    alpha = dockContentAlpha
                }
                .pointerInput(isExiting) {
                    if (isExiting) return@pointerInput
                    detectVerticalDragGestures(
                        onDragStart = {
                            isDragging = true
                            velocityTracker.resetTracking()
                        },
                        onDragEnd = {
                            isDragging = false
                            val velocityY = velocityTracker.calculateVelocity().y
                            val shouldExpand = dragOffsetPx < -expandThresholdPx || velocityY < -1150f
                            val shouldDismiss = dragOffsetPx > dismissThresholdPx || velocityY > 1150f
                            when {
                                shouldExpand -> {
                                    animateExpandToChat(
                                        onExpandToChat,
                                        activeTranscript.takeIf { it.isNotBlank() },
                                    )
                                }
                                shouldDismiss -> {
                                    animateDismiss(onDismiss)
                                }
                                else -> {
                                    val startOffset = dragOffsetPx
                                    scope.launch {
                                        Animatable(startOffset).animateTo(
                                            targetValue = 0f,
                                            animationSpec = launchSpringSpec,
                                        ) {
                                            dragOffsetPx = value
                                        }
                                    }
                                }
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                            val startOffset = dragOffsetPx
                            scope.launch {
                                Animatable(startOffset).animateTo(
                                    targetValue = 0f,
                                    animationSpec = launchSpringSpec,
                                ) {
                                    dragOffsetPx = value
                                }
                            }
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            dragOffsetPx = (dragOffsetPx + dragAmount).coerceIn(-260f, 340f)
                        },
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { /* consume taps inside dock */ },
                ),
        ) {
            // Outer animated multi-color glowing border locked flush to the rounded card perimeter
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        val stateAlpha = if (isListening || isProcessing) {
                            0.94f + 0.06f * smoothedRms
                        } else {
                            0.66f
                        }
                        alpha = (stateAlpha * glowPulse).coerceIn(0f, 1f)
                    },
            ) {
                if (size.minDimension <= 0f) return@Canvas
                val w = size.width
                val h = size.height
                val center = Offset(w / 2f, h / 2f)
                val corner = lerp(32.dp, 20.dp, visualExpand).toPx()
                val ringWidth = if (isListening) (3.4f + smoothedRms * 2.4f).dp.toPx() else 2.2.dp.toPx()
                val maxRadius = (size.maxDimension * 0.78f).coerceAtLeast(1f)

                // Soft multi-color halo radiating outward from behind the dock
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glass.orbSecondary.copy(alpha = if (isListening) 0.44f else 0.22f),
                            glass.orbTertiary.copy(alpha = if (isListening) 0.34f else 0.16f),
                            glass.auroraPink.copy(alpha = if (isListening) 0.24f else 0.11f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = maxRadius,
                    ),
                    radius = maxRadius,
                    center = center,
                )

                // Stationary rounded-rect border ring clipped strictly so only the aurora gradient rotates
                val outerPad = 1.dp.toPx()
                val ringPath = Path().apply {
                    fillType = PathFillType.EvenOdd
                    addRoundRect(
                        RoundRect(
                            rect = Rect(-outerPad, -outerPad, w + outerPad, h + outerPad),
                            cornerRadius = CornerRadius(corner + outerPad, corner + outerPad),
                        ),
                    )
                    addRoundRect(
                        RoundRect(
                            rect = Rect(
                                ringWidth,
                                ringWidth,
                                (w - ringWidth).coerceAtLeast(ringWidth),
                                (h - ringWidth).coerceAtLeast(ringWidth),
                            ),
                            cornerRadius = CornerRadius(
                                (corner - ringWidth).coerceAtLeast(0f),
                                (corner - ringWidth).coerceAtLeast(0f),
                            ),
                        ),
                    )
                }

                // Soft outer stroke aura while listening
                if (isListening || isProcessing) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                glass.orbPrimary.copy(alpha = 0.32f + 0.18f * smoothedRms),
                                glass.orbSecondary.copy(alpha = 0.36f + 0.18f * smoothedRms),
                                glass.orbTertiary.copy(alpha = 0.32f + 0.18f * smoothedRms),
                                glass.auroraPink.copy(alpha = 0.30f + 0.18f * smoothedRms),
                            ),
                        ),
                        topLeft = Offset(-3.dp.toPx(), -3.dp.toPx()),
                        size = Size(w + 6.dp.toPx(), h + 6.dp.toPx()),
                        cornerRadius = CornerRadius(corner + 3.dp.toPx(), corner + 3.dp.toPx()),
                        style = Stroke(width = (5f + smoothedRms * 3f).dp.toPx()),
                    )
                }

                clipPath(ringPath) {
                    rotate(degrees = auroraAngle, pivot = center) {
                        drawCircle(
                            brush = Brush.sweepGradient(colors = auroraColors, center = center),
                            radius = maxRadius,
                            center = center,
                        )
                    }
                }
            }

            // Main 3D Liquid Glass floating card with soft elevation shadow
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(2.5.dp)
                    .shadow(
                        elevation = 24.dp,
                        shape = dockShape,
                        ambientColor = if (isListening) glass.orbSecondary else glass.orbPrimary,
                        spotColor = if (isListening) glass.auroraPink else glass.orbTertiary,
                    ),
            ) {
                LiquidGlassSurface(
                    shape = dockShape,
                    elevation = 20.dp,
                    isHighlighted = isListening || isProcessing,
                    isDock = true,
                    customBorderColor = glass.specularHighlight.copy(
                        alpha = if (glass.isDark) 0.44f else 0.82f,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("assistant_overlay_card"),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        // One-shot diagonal specular glass sweep on open
                        if (specularSweep.value < 1.5f) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val sweepX = size.width * specularSweep.value
                                val bandWidth = size.width * 0.42f
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = if (glass.isDark) 0.14f else 0.34f),
                                            Color.Transparent,
                                        ),
                                        start = Offset(sweepX - bandWidth, 0f),
                                        end = Offset(sweepX + bandWidth, size.height),
                                    ),
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // Interactive liquid glass grab handle
                            Box(
                                modifier = Modifier
                                    .width(handleWidth.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isDragging || visualExpand > 0.08f) {
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    glass.orbPrimary,
                                                    glass.orbSecondary,
                                                    glass.orbTertiary,
                                                ),
                                            )
                                        } else {
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.34f),
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
                                                ),
                                            )
                                        },
                                    ),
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
                                                    glass.auroraPink,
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

                                    val waveMode = when {
                                        listeningNow -> WaveformMode.LISTENING
                                        isProcessing -> WaveformMode.PROCESSING
                                        else -> WaveformMode.IDLE
                                    }
                                    ReactiveAudioWaveformVisualizer(
                                        energy = smoothedRms,
                                        mode = waveMode,
                                        barCount = 19,
                                        showRibbons = true,
                                        showAmbientGlow = true,
                                        modifier = Modifier
                                            .fillMaxWidth(0.84f)
                                            .height(48.dp)
                                            .testTag("assistant_overlay_waveform"),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Instant voice output language selector (Hindi / Hinglish / English)
                            val hindiLabel = stringResource(R.string.lang_short_hindi)
                            val hinglishLabel = stringResource(R.string.lang_short_hinglish)
                            val englishLabel = stringResource(R.string.lang_short_english)
                            val languageOptions = remember(hindiLabel, hinglishLabel, englishLabel) {
                                listOf(
                                    LiquidGlassSegmentOption(
                                        value = VoiceLanguage.HINDI,
                                        label = hindiLabel,
                                        testTag = "overlay_lang_hindi",
                                    ),
                                    LiquidGlassSegmentOption(
                                        value = VoiceLanguage.HINGLISH,
                                        label = hinglishLabel,
                                        testTag = "overlay_lang_hinglish",
                                    ),
                                    LiquidGlassSegmentOption(
                                        value = VoiceLanguage.ENGLISH,
                                        label = englishLabel,
                                        testTag = "overlay_lang_english",
                                    ),
                                )
                            }

                            LiquidGlassSegmentedCapsule(
                                options = languageOptions,
                                selectedValue = selectedLanguage,
                                onSelect = onSelectLanguage,
                                capsuleHeight = 48.dp,
                                cornerRadius = 24.dp,
                                lensColors = listOf(glass.orbPrimary, glass.orbSecondary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("assistant_overlay_language_selector"),
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Compact text input inside the floating dock
                            val submitTypedQuery = {
                                val clean = typedQuery.trim()
                                if (clean.isNotEmpty()) {
                                    typedQuery = ""
                                    animateExpandToChat({ text -> if (!text.isNullOrBlank()) onSubmitText(text) }, clean)
                                }
                            }
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(26.dp),
                                elevation = 6.dp,
                                isHighlighted = typedQuery.isNotBlank(),
                                customBorderColor = if (typedQuery.isNotBlank()) {
                                    glass.orbSecondary.copy(alpha = 0.72f)
                                } else {
                                    glass.specularHighlight.copy(alpha = if (glass.isDark) 0.35f else 0.72f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("assistant_overlay_input_surface"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TextField(
                                        value = typedQuery,
                                        onValueChange = { typedQuery = it },
                                        placeholder = {
                                            Text(
                                                text = stringResource(R.string.assistant_overlay_input_placeholder),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                        keyboardActions = KeyboardActions(onSend = { submitTypedQuery() }),
                                        colors = TextFieldDefaults.colors(
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedContainerColor = Color.Transparent,
                                            focusedIndicatorColor = Color.Transparent,
                                            unfocusedIndicatorColor = Color.Transparent,
                                            cursorColor = glass.orbSecondary,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("assistant_overlay_text_input"),
                                    )

                                    LiquidGlassPressableSurface(
                                        onClick = {
                                            if (typedQuery.isNotBlank()) {
                                                submitTypedQuery()
                                            } else {
                                                val fallbackPrompt = activeTranscript.trim()
                                                if (fallbackPrompt.isNotEmpty()) {
                                                    animateExpandToChat({ text -> if (!text.isNullOrBlank()) onSubmitText(text) }, fallbackPrompt)
                                                }
                                            }
                                        },
                                        shape = CircleShape,
                                        elevation = 6.dp,
                                        isHighlighted = typedQuery.isNotBlank() || activeTranscript.isNotBlank(),
                                        customFillBrush = if (typedQuery.isNotBlank() || activeTranscript.isNotBlank()) {
                                            Brush.linearGradient(
                                                colors = listOf(glass.orbPrimary, glass.orbSecondary),
                                            )
                                        } else {
                                            null
                                        },
                                        glowOnTouchEnabled = glowOnTouchEnabled,
                                        glowIntensityMode = glowIntensityMode,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("assistant_overlay_send_button"),
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Send,
                                                contentDescription = stringResource(R.string.assistant_overlay_send),
                                                tint = if (typedQuery.isNotBlank() || activeTranscript.isNotBlank()) {
                                                    Color.White
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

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
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .padding(horizontal = 20.dp),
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
                                        animateExpandToChat(
                                            onExpandToChat,
                                            activeTranscript.takeIf { it.isNotBlank() },
                                        )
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
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .padding(horizontal = 20.dp),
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
    }
}
