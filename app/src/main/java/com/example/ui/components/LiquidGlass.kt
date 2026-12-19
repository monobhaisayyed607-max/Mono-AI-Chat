package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.GlowIntensityMode
import com.example.ui.theme.LocalMonoGlassTokens
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AuroraLiquidBackdrop(
    modifier: Modifier = Modifier,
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

            // 1. Sky blue aurora refraction field (top-left drift)
            val skyCenter = Offset(
                x = w * (0.20f + 0.14f * sin(driftPhase)),
                y = h * (0.15f + 0.08f * cos(driftPhase * 0.8f)),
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
                y = h * (0.22f + 0.10f * sin(driftPhase * 1.1f)),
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
                y = h * (0.50f + 0.10f * sin(driftPhase * 0.6f)),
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
                y = h * (0.80f - 0.08f * cos(driftPhase)),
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
                y = h * (0.76f + 0.09f * cos(driftPhase * 0.9f)),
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
                val floatOffset = Offset(
                    x = center.x + 18f * kotlin.math.sin(phaseOffset),
                    y = center.y + 24f * kotlin.math.cos(phaseOffset * 0.8f),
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
    content: @Composable BoxScope.() -> Unit,
) {
    val glass = LocalMonoGlassTokens.current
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
                ambientColor = shadowTone.copy(alpha = if (glass.isDark) 0.58f else 0.28f),
                spotColor = shadowTone.copy(alpha = if (glass.isDark) 0.72f else 0.34f),
            )
            .clip(shape)
            .background(fillBrush)
            .border(width = 1.dp, color = borderColor, shape = shape)
            .drawWithContent {
                if (size.minDimension <= 0f) {
                    drawContent()
                    return@drawWithContent
                }
                val outline = shape.createOutline(size, layoutDirection, this)

                // 1. Diagonal 3D crystal lens sheen + internal radial refraction highlight
                drawOutline(
                    outline = outline,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            glass.lensTintDiagonal.copy(alpha = if (glass.isDark) 0.28f else 0.52f),
                            Color.Transparent,
                            glass.lensCausticBottom.copy(alpha = if (glass.isDark) 0.22f else 0.38f),
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                )
                drawOutline(
                    outline = outline,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glass.innerGlow.copy(alpha = if (glass.isDark) 0.26f else 0.38f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.22f, size.height * 0.14f),
                        radius = (size.maxDimension * 0.88f).coerceAtLeast(1f),
                    ),
                )

                drawContent()

                // 2. Glossy top-edge white/cyan specular reflection fading toward the bottom
                drawOutline(
                    outline = outline,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            glass.specularHighlight.copy(alpha = if (glass.isDark) 0.58f else 0.96f),
                            glass.lensRimCyan.copy(alpha = if (glass.isDark) 0.28f else 0.42f),
                            Color.Transparent,
                        ),
                        startY = 0f,
                        endY = size.height * 0.58f,
                    ),
                    style = Stroke(width = 1.4.dp.toPx()),
                )

                // 3. Subtle lower-edge caustic bounce rim for real 3D lens thickness
                drawOutline(
                    outline = outline,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            glass.lensCausticBottom.copy(alpha = if (glass.isDark) 0.34f else 0.56f),
                        ),
                        startY = size.height * 0.68f,
                        endY = size.height,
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
    glowOnTouchEnabled: Boolean = true,
    glowIntensityMode: GlowIntensityMode = GlowIntensityMode.NATURAL,
    content: @Composable BoxScope.() -> Unit,
) {
    val view = LocalView.current
    val glass = LocalMonoGlassTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    var touchOffset by remember { mutableStateOf(Offset.Zero) }
    val glowProgress = remember { Animatable(0f) }

    LaunchedEffect(isPressed) {
        if (isPressed && glowOnTouchEnabled) {
            glowProgress.snapTo(0f)
            glowProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 380, easing = LinearEasing),
            )
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.948f else 1f,
        animationSpec = spring(dampingRatio = 0.54f, stiffness = 540f),
        label = "glass_press_scale",
    )
    val pressFlare by animateFloatAsState(
        targetValue = if (isPressed) 0.14f else 0f,
        animationSpec = tween(durationMillis = 140),
        label = "glass_press_flare",
    )

    val maxAlpha = when (glowIntensityMode) {
        GlowIntensityMode.REALISTIC -> 0.58f
        GlowIntensityMode.NATURAL -> 0.38f
        GlowIntensityMode.SOFT -> 0.22f
    }
    val radiusMultiplier = when (glowIntensityMode) {
        GlowIntensityMode.REALISTIC -> 1.45f
        GlowIntensityMode.NATURAL -> 1.0f
        GlowIntensityMode.SOFT -> 0.75f
    }

    LiquidGlassSurface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { offset ->
                        touchOffset = offset
                        try {
                            awaitRelease()
                        } catch (_: Exception) {}
                    },
                    onTap = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onClick()
                    }
                )
            }
            .drawWithContent {
                drawContent()
                if (pressFlare > 0.005f) {
                    val outline = shape.createOutline(size, layoutDirection, this)
                    drawOutline(
                        outline = outline,
                        color = glass.specularHighlight.copy(alpha = pressFlare),
                    )
                }
                if (glowOnTouchEnabled && glowProgress.value > 0f && glowProgress.value < 1f) {
                    val progress = glowProgress.value
                    val alpha = (maxAlpha * (1f - progress)).coerceIn(0f, 1f)
                    val radius = (size.maxDimension * 0.95f * progress * radiusMultiplier).coerceAtLeast(1f)
                    val center = if (touchOffset == Offset.Zero) {
                        Offset(size.width / 2f, size.height / 2f)
                    } else {
                        touchOffset
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glass.specularHighlight.copy(alpha = alpha),
                                glass.lensRimCyan.copy(alpha = alpha * 0.7f),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = radius,
                        ),
                        radius = radius,
                        center = center,
                    )
                }
            },
        shape = shape,
        elevation = elevation,
        isHighlighted = isHighlighted,
        customFillBrush = customFillBrush,
        customBorderColor = customBorderColor,
        customShadowColor = customShadowColor,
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
    glowOnTouchEnabled: Boolean = true,
    glowIntensityMode: GlowIntensityMode = GlowIntensityMode.NATURAL,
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

@Composable
fun Modifier.scrollDepthEffect(
    listState: LazyListState,
    itemKey: Any,
): Modifier {
    val depth by remember(listState, itemKey) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == itemKey }
                ?: return@derivedStateOf 1f
            val viewportHeight = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset)
                .toFloat()
                .coerceAtLeast(1f)
            val itemCenter = itemInfo.offset + itemInfo.size / 2f
            val viewportCenter = layoutInfo.viewportStartOffset + viewportHeight / 2f
            val normalizedDistance = (abs(itemCenter - viewportCenter) / (viewportHeight * 0.65f))
                .coerceIn(0f, 1f)
            1f - (normalizedDistance * normalizedDistance) * 0.032f
        }
    }

    return this.graphicsLayer {
        scaleX = depth
        scaleY = depth
        alpha = 0.88f + ((depth - 0.968f) / 0.032f).coerceIn(0f, 1f) * 0.12f
    }
}
