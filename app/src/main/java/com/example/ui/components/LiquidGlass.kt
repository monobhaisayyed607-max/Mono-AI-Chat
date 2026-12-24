package com.example.ui.components

import android.view.HapticFeedbackConstants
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.example.data.GlowIntensityMode
import com.example.ui.theme.LocalMonoGlassTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Shared MonoOS 7 Liquid Glass corner radii matching Mono Launcher v1.0.0.1 cards,
 * settings panels, ecosystem action cards, and capsule buttons.
 */
object MonoGlassRadii {
    val HeroCard: Dp = 28.dp
    val Card: Dp = 26.dp
    val CompactCard: Dp = 22.dp
    val Capsule: Dp = 26.dp
    val Button: Dp = 24.dp
    val Badge: Dp = 14.dp
}

@Composable
fun AuroraLiquidBackdrop(
    modifier: Modifier = Modifier,
    scrollOffsetPx: () -> Float = { 0f },
) {
    val glass = LocalMonoGlassTokens.current
    val infiniteTransition = rememberInfiniteTransition(label = "aurora_drift")
    val driftPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "aurora_phase",
    )

    val baseBrush = Brush.verticalGradient(
        colors = listOf(
            glass.backdropTop,
            glass.backdropMid,
            glass.backdropBottom,
        ),
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBrush),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val minDim = size.minDimension
            if (minDim <= 0f) return@Canvas
            val alphaScale = if (glass.isDark) 0.28f else 0.40f
            // Subtle vertical parallax drift synced to list scroll (zero recompositions)
            val parallax = (scrollOffsetPx() * 0.08f).coerceIn(-h * 0.22f, h * 0.22f)

            // 1. Sky blue aurora refraction field (top-left drift)
            val skyCenter = Offset(
                x = w * (0.20f + 0.14f * sin(driftPhase)),
                y = h * (0.15f + 0.08f * cos(driftPhase * 0.8f)) - parallax * 0.72f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glass.auroraSky.copy(alpha = alphaScale),
                        Color.Transparent,
                    ),
                    center = skyCenter,
                    radius = minDim * 0.76f,
                ),
                radius = minDim * 0.76f,
                center = skyCenter,
            )

            // 2. Electric cyan aurora orb (upper-right drift)
            val cyanCenter = Offset(
                x = w * (0.84f - 0.12f * cos(driftPhase * 0.9f)),
                y = h * (0.22f + 0.10f * sin(driftPhase * 1.1f)) - parallax * 0.95f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glass.auroraCyan.copy(alpha = alphaScale * 0.92f),
                        Color.Transparent,
                    ),
                    center = cyanCenter,
                    radius = minDim * 0.66f,
                ),
                radius = minDim * 0.66f,
                center = cyanCenter,
            )

            // 3. Soft violet/lavender aurora orb (mid-center refraction)
            val lavenderCenter = Offset(
                x = w * (0.34f + 0.22f * cos(driftPhase * 0.7f)),
                y = h * (0.50f + 0.10f * sin(driftPhase * 0.6f)) - parallax * 0.50f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glass.auroraLavender.copy(alpha = alphaScale * 0.90f),
                        Color.Transparent,
                    ),
                    center = lavenderCenter,
                    radius = minDim * 0.70f,
                ),
                radius = minDim * 0.70f,
                center = lavenderCenter,
            )

            // 4. Warm coral-peach aurora orb (lower-left drift)
            val peachCenter = Offset(
                x = w * (0.18f + 0.15f * sin(driftPhase + 1.4f)),
                y = h * (0.80f - 0.08f * cos(driftPhase)) + parallax * 0.60f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glass.auroraPeach.copy(alpha = alphaScale * 0.80f),
                        Color.Transparent,
                    ),
                    center = peachCenter,
                    radius = minDim * 0.62f,
                ),
                radius = minDim * 0.62f,
                center = peachCenter,
            )

            // 5. Soft pink aurora field (lower-right drift)
            val pinkCenter = Offset(
                x = w * (0.84f - 0.16f * sin(driftPhase * 0.8f + 2.1f)),
                y = h * (0.76f + 0.09f * cos(driftPhase * 0.9f)) + parallax * 0.82f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glass.auroraPink.copy(alpha = alphaScale * 0.82f),
                        Color.Transparent,
                    ),
                    center = pinkCenter,
                    radius = minDim * 0.66f,
                ),
                radius = minDim * 0.66f,
                center = pinkCenter,
            )

            // 6. Interactive shimmering floating particle dust / spark orbs
            val particlePositions = listOf(
                Offset(w * 0.25f, h * 0.35f),
                Offset(w * 0.70f, h * 0.20f),
                Offset(w * 0.85f, h * 0.60f),
                Offset(w * 0.30f, h * 0.75f),
                Offset(w * 0.55f, h * 0.45f),
            )
            particlePositions.forEachIndexed { idx, center ->
                val phaseOffset = driftPhase + idx * 1.25f
                val depthFactor = 0.35f + (idx % 3) * 0.25f
                val floatOffset = Offset(
                    x = center.x + 18f * sin(phaseOffset),
                    y = center.y + 24f * cos(phaseOffset * 0.8f) - parallax * depthFactor,
                )
                val pulseAlpha = (0.22f + 0.18f * kotlin.math.sin(phaseOffset * 2f)).coerceIn(0.05f, 0.45f)
                drawCircle(
                    color = Color.White.copy(alpha = pulseAlpha),
                    radius = (2.5f + (idx % 3) * 1.2f),
                    center = floatOffset,
                )
            }
        }
    }
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    elevation: Dp = 10.dp,
    isHighlighted: Boolean = false,
    isDock: Boolean = false,
    customFillBrush: Brush? = null,
    customBorderColor: Color? = null,
    customShadowColor: Color? = null,
    touchLightOffset: (() -> Offset?)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val glass = LocalMonoGlassTokens.current
    val lightState = LocalGlassLightVector.current
    val fillBrush = customFillBrush ?: Brush.verticalGradient(
        colors = listOf(
            if (isDock) glass.dockFillStart else glass.glassFillStart,
            if (isDock) glass.dockFillEnd else glass.glassFillEnd,
        ),
    )
    val borderColor = customBorderColor ?: if (isHighlighted) {
        glass.glassBorderActive
    } else {
        glass.glassBorder
    }
    val shadowTone = customShadowColor ?: glass.ambientShadow

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = shadowTone.copy(alpha = if (glass.isDark) 0.56f else 0.24f),
                spotColor = shadowTone.copy(alpha = if (glass.isDark) 0.72f else 0.34f),
            )
            .clip(shape)
            .background(fillBrush)
            .border(width = 0.85.dp, color = borderColor, shape = shape)
            .drawWithContent {
                if (size.minDimension <= 0f) {
                    drawContent()
                    return@drawWithContent
                }
                val outline = shape.createOutline(size, layoutDirection, this)
                val light = lightState.value
                val touchPt = touchLightOffset?.invoke()

                // Combine gentle device tilt with optional live finger/drag offset in [0f, 1f]
                val normX = if (touchPt != null) {
                    ((touchPt.x / size.width.coerceAtLeast(1f)) * 0.65f +
                        ((light.x + 1f) * 0.5f) * 0.35f).coerceIn(0f, 1f)
                } else {
                    ((light.x + 1f) * 0.5f).coerceIn(0.08f, 0.92f)
                }
                val normY = if (touchPt != null) {
                    ((touchPt.y / size.height.coerceAtLeast(1f)) * 0.65f +
                        ((light.y + 1f) * 0.5f) * 0.35f).coerceIn(0f, 1f)
                } else {
                    ((light.y + 1f) * 0.5f).coerceIn(0.08f, 0.92f)
                }

                // 1. Balanced frosted diagonal crystal lens sheen shifting with tilt & touch
                val sheenStartX = size.width * (normX - 0.55f)
                val sheenStartY = size.height * (normY - 0.65f)
                drawOutline(
                    outline = outline,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            glass.lensTintDiagonal.copy(alpha = if (glass.isDark) 0.24f else 0.44f),
                            glass.specularHighlight.copy(alpha = if (glass.isDark) 0.14f else 0.26f),
                            Color.Transparent,
                            glass.lensCausticBottom.copy(alpha = if (glass.isDark) 0.18f else 0.32f),
                        ),
                        start = Offset(sheenStartX, sheenStartY),
                        end = Offset(sheenStartX + size.width * 1.18f, sheenStartY + size.height * 1.18f),
                    ),
                )

                // 2. Subtle internal depth glow drifting smoothly beneath the top frost
                drawOutline(
                    outline = outline,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glass.innerGlow.copy(alpha = if (glass.isDark) 0.24f else 0.34f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * normX, size.height * (normY * 0.65f)),
                        radius = (size.maxDimension * 0.85f).coerceAtLeast(1f),
                    ),
                )

                drawContent()

                // 3. Dynamic diagonal glossy sheen band across the glass face
                val bandCenter = (normX * 0.65f + normY * 0.35f).coerceIn(0.08f, 0.92f)
                drawOutline(
                    outline = outline,
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            (bandCenter - 0.28f).coerceIn(0f, 1f) to Color.Transparent,
                            bandCenter to glass.specularHighlight.copy(
                                alpha = if (glass.isDark) 0.13f else 0.24f,
                            ),
                            (bandCenter + 0.28f).coerceIn(0f, 1f) to Color.Transparent,
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                )

                // 4. Crisp top-edge specular rim highlight (intensity shifts with light angle)
                val topRimBoost = (1.15f - normY * 0.45f).coerceIn(0.68f, 1.15f)
                drawOutline(
                    outline = outline,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            glass.specularHighlight.copy(
                                alpha = ((if (glass.isDark) 0.54f else 0.92f) * topRimBoost).coerceIn(0f, 1f),
                            ),
                            glass.lensRimCyan.copy(alpha = if (glass.isDark) 0.24f else 0.36f),
                            Color.Transparent,
                        ),
                        startY = 0f,
                        endY = size.height * 0.56f,
                    ),
                    style = Stroke(width = 1.35.dp.toPx()),
                )

                // 5. Crisp left-edge specular rim highlight for balanced 3D bevel clarity
                val leftRimBoost = (1.12f - normX * 0.48f).coerceIn(0.55f, 1.12f)
                drawOutline(
                    outline = outline,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            glass.specularHighlight.copy(
                                alpha = ((if (glass.isDark) 0.36f else 0.68f) * leftRimBoost).coerceIn(0f, 1f),
                            ),
                            glass.lensRimCyan.copy(alpha = if (glass.isDark) 0.14f else 0.22f),
                            Color.Transparent,
                        ),
                        startX = 0f,
                        endX = size.width * 0.44f,
                    ),
                    style = Stroke(width = 1.05.dp.toPx()),
                )

                // 6. Subtle lower-right caustic bounce rim for real 3D lens thickness
                drawOutline(
                    outline = outline,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            glass.lensCausticBottom.copy(alpha = if (glass.isDark) 0.30f else 0.48f),
                        ),
                        start = Offset(size.width * 0.45f, size.height * 0.55f),
                        end = Offset(size.width, size.height),
                    ),
                    style = Stroke(width = 0.9.dp.toPx()),
                )
            },
        content = content,
    )
}

@Composable
fun LiquidGlassPressableSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    elevation: Dp = 8.dp,
    isHighlighted: Boolean = false,
    customFillBrush: Brush? = null,
    customBorderColor: Color? = null,
    customShadowColor: Color? = null,
    glowOnTouchEnabled: Boolean? = null,
    glowIntensityMode: GlowIntensityMode? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val view = LocalView.current
    val glass = LocalMonoGlassTokens.current
    val glowConfig = LocalGlassGlowConfig.current
    val effectiveGlowEnabled = glowOnTouchEnabled ?: glowConfig.enabled
    val effectiveGlowMode = glowIntensityMode ?: glowConfig.intensityMode
    val coroutineScope = rememberCoroutineScope()

    var isPressed by remember { mutableStateOf(false) }
    var touchOffset by remember { mutableStateOf<Offset?>(null) }
    var rippleOrigin by remember { mutableStateOf(Offset.Zero) }
    val glowProgress = remember { Animatable(0f) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.952f else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 520f),
        label = "glass_press_scale",
    )
    val pressFlare by animateFloatAsState(
        targetValue = if (isPressed) 0.14f else 0f,
        animationSpec = tween(durationMillis = if (isPressed) 90 else 220),
        label = "glass_press_flare",
    )

    val maxAlpha = when (effectiveGlowMode) {
        GlowIntensityMode.REALISTIC -> 0.56f
        GlowIntensityMode.NATURAL -> 0.40f
        GlowIntensityMode.SOFT -> 0.24f
    }
    val radiusMultiplier = when (effectiveGlowMode) {
        GlowIntensityMode.REALISTIC -> 1.42f
        GlowIntensityMode.NATURAL -> 1.08f
        GlowIntensityMode.SOFT -> 0.80f
    }

    LiquidGlassSurface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .pointerInput(onClick, effectiveGlowEnabled) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downPos = down.position
                    isPressed = true
                    touchOffset = downPos
                    rippleOrigin = downPos

                    if (effectiveGlowEnabled) {
                        coroutineScope.launch {
                            glowProgress.snapTo(0f)
                            glowProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(
                                    durationMillis = 480,
                                    easing = FastOutSlowInEasing,
                                ),
                            )
                        }
                    }

                    var cancelled = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val pointer = event.changes.firstOrNull { it.id == down.id }
                        if (pointer == null) {
                            cancelled = true
                            break
                        }
                        if (!pointer.pressed) {
                            val totalDrag = (pointer.position - downPos).getDistance()
                            if (totalDrag > touchSlop * 2.5f || pointer.isConsumed) {
                                cancelled = true
                            }
                            break
                        }
                        // Shift specular highlight live as finger moves over glass
                        touchOffset = pointer.position
                        if ((pointer.position - downPos).getDistance() > touchSlop * 1.8f && pointer.isConsumed) {
                            cancelled = true
                            break
                        }
                    }

                    isPressed = false
                    touchOffset = null

                    if (!cancelled) {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onClick()
                    }
                }
            }
            .drawWithContent {
                drawContent()
                val outline = shape.createOutline(size, layoutDirection, this)
                if (pressFlare > 0.004f) {
                    drawOutline(
                        outline = outline,
                        color = glass.specularHighlight.copy(alpha = pressFlare),
                    )
                }
                if (effectiveGlowEnabled && glowProgress.value > 0f && glowProgress.value < 1f) {
                    val progress = glowProgress.value
                    val fade = (1f - progress) * (1f - progress * 0.35f)
                    val alpha = (maxAlpha * fade).coerceIn(0f, 1f)
                    val maxRadius = (size.maxDimension * 0.96f * radiusMultiplier).coerceAtLeast(1f)
                    val waveRadius = (maxRadius * (0.14f + 0.86f * progress)).coerceAtLeast(1f)
                    val center = if (rippleOrigin == Offset.Zero) {
                        Offset(size.width / 2f, size.height / 2f)
                    } else {
                        rippleOrigin
                    }
                    // Multi-color aurora touch ripple wave matching active light/dark theme
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to glass.specularHighlight.copy(alpha = alpha * 0.55f),
                                0.28f to glass.orbSecondary.copy(alpha = alpha * 0.82f),
                                0.58f to glass.orbPrimary.copy(alpha = alpha * 0.56f),
                                0.82f to glass.orbTertiary.copy(alpha = alpha * 0.42f),
                                0.94f to glass.orbCoral.copy(alpha = alpha * 0.26f),
                                1.0f to Color.Transparent,
                            ),
                            center = center,
                            radius = waveRadius,
                        ),
                        radius = waveRadius,
                        center = center,
                    )
                    // Delicate expanding crest ring for liquid wave definition
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                glass.orbSecondary.copy(alpha = alpha * 0.72f),
                                glass.orbPrimary.copy(alpha = alpha * 0.65f),
                                glass.orbTertiary.copy(alpha = alpha * 0.72f),
                                glass.orbCoral.copy(alpha = alpha * 0.60f),
                                glass.orbSecondary.copy(alpha = alpha * 0.72f),
                            ),
                            center = center,
                        ),
                        radius = waveRadius * 0.92f,
                        center = center,
                        style = Stroke(width = (1.6f * (1f - progress * 0.55f)).dp.toPx()),
                    )
                }
            },
        shape = shape,
        elevation = elevation,
        isHighlighted = isHighlighted,
        customFillBrush = customFillBrush,
        customBorderColor = customBorderColor,
        customShadowColor = customShadowColor,
        touchLightOffset = { touchOffset },
        content = content,
    )
}

@Composable
fun LiquidGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    customFillBrush: Brush? = null,
    customBorderColor: Color? = null,
    glowOnTouchEnabled: Boolean? = null,
    glowIntensityMode: GlowIntensityMode? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    LiquidGlassPressableSurface(
        onClick = onClick,
        shape = CircleShape,
        elevation = 8.dp,
        isHighlighted = isHighlighted,
        customFillBrush = customFillBrush,
        customBorderColor = customBorderColor,
        glowOnTouchEnabled = glowOnTouchEnabled,
        glowIntensityMode = glowIntensityMode,
        modifier = modifier.size(48.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

/**
 * Computes a continuous cumulative scroll offset in pixels from a LazyListState
 * without forcing layout recompositions (safe to read inside Canvas / graphicsLayer).
 */
fun LazyListState.estimatedScrollOffsetPx(): Float {
    val first = firstVisibleItemIndex
    val offset = firstVisibleItemScrollOffset
    val avgSize = layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 180
    return (first * avgSize + offset).toFloat()
}

/**
 * 120Hz elastic spring overscroll bounce matching Mono Launcher v1.0.0.1 physics.
 * Provides silky resistance when dragging past top/bottom bounds and snaps back cleanly.
 */
@Composable
fun Modifier.liquidOverscrollBounce(
    maxStretchPx: Float = 132f,
): Modifier {
    val scope = rememberCoroutineScope()
    val rawOverscroll = remember { mutableFloatStateOf(0f) }
    val springOffset = remember { Animatable(0f) }

    val connection = remember(maxStretchPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val current = rawOverscroll.floatValue
                if (source == NestedScrollSource.UserInput && current != 0f) {
                    val opposing = (current > 0f && available.y < 0f) || (current < 0f && available.y > 0f)
                    if (opposing) {
                        val next = current + available.y
                        val consumedY = if ((current > 0f && next < 0f) || (current < 0f && next > 0f)) {
                            rawOverscroll.floatValue = 0f
                            -current
                        } else {
                            rawOverscroll.floatValue = next
                            available.y
                        }
                        val visual = (tanh((rawOverscroll.floatValue / (maxStretchPx * 2.4f)).toDouble()) * maxStretchPx).toFloat()
                        scope.launch { springOffset.snapTo(visual) }
                        return Offset(0f, consumedY)
                    }
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) {
                    rawOverscroll.floatValue = (rawOverscroll.floatValue + available.y)
                        .coerceIn(-maxStretchPx * 3.5f, maxStretchPx * 3.5f)
                    val visual = (tanh((rawOverscroll.floatValue / (maxStretchPx * 2.4f)).toDouble()) * maxStretchPx).toFloat()
                    scope.launch { springOffset.snapTo(visual) }
                    return available
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                rawOverscroll.floatValue = 0f
                if (abs(available.y) > 220f) {
                    val kick = (available.y * 0.045f).coerceIn(-maxStretchPx * 0.42f, maxStretchPx * 0.42f)
                    springOffset.animateTo(
                        targetValue = kick,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 900f),
                    )
                }
                springOffset.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.70f, stiffness = 310f),
                )
                return super.onPostFling(consumed, available)
            }
        }
    }

    return this
        .nestedScroll(connection)
        .graphicsLayer {
            translationY = springOffset.value
        }
}

/**
 * Staggered 120Hz spring fade/scale/rise reveal for glass cards and prompt chips.
 */
@Composable
fun Modifier.staggeredGlassReveal(
    index: Int = 0,
    revealKey: Any? = Unit,
): Modifier {
    val progress = remember(revealKey) { Animatable(0f) }
    val alphaAnim = remember(revealKey) { Animatable(0f) }

    LaunchedEffect(revealKey) {
        val delayMs = (index * 38L).coerceAtMost(210L)
        if (delayMs > 0L) delay(delayMs)
        launch {
            alphaAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            )
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 330f),
        )
    }

    return this.graphicsLayer {
        val p = progress.value
        alpha = alphaAnim.value
        val scale = 0.945f + p * 0.055f
        scaleX = scale
        scaleY = scale
        translationY = (1f - p) * 26f
    }
}

@Composable
fun Modifier.scrollDepthEffect(
    listState: LazyListState,
    itemKey: Any,
): Modifier {
    val depthState = remember(listState, itemKey) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == itemKey }
                ?: return@derivedStateOf 0f
            val viewportHeight = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset)
                .toFloat()
                .coerceAtLeast(1f)
            val itemCenter = itemInfo.offset + itemInfo.size / 2f
            val viewportCenter = layoutInfo.viewportStartOffset + viewportHeight / 2f
            ((itemCenter - viewportCenter) / (viewportHeight * 0.68f)).coerceIn(-1f, 1f)
        }
    }

    return this.graphicsLayer {
        val signedDist = depthState.value
        val dist = abs(signedDist)
        val eased = dist * dist
        val scale = 1f - eased * 0.036f
        scaleX = scale
        scaleY = scale
        alpha = (1f - eased * 0.14f).coerceIn(0.84f, 1f)
        // Subtle parallax shift toward viewport center for 3D floating card depth
        translationY = -signedDist * eased * 14f
    }
}
