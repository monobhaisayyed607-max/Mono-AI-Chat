package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ROUTE_CHAT
import com.example.ROUTE_LIBRARY
import com.example.ROUTE_TASKS
import com.example.ROUTE_TOOLS
import com.example.ROUTE_VIDEOS
import com.example.ui.theme.LocalMonoGlassTokens
import kotlinx.coroutines.launch
import kotlin.math.abs

@Immutable
data class LiquidGlassSegmentOption<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null,
    val testTag: String = "",
)

/**
 * True iOS Liquid Glass jelly-morphing segmented capsule slider.
 *
 * Uses staggered leading/trailing edge 120Hz springs so the active glass droplet naturally
 * elongates mid-flight, subtly bulges with lens magnification, and settles with crisp
 * top-edge specular reflections.
 */
@Composable
fun <T> LiquidGlassSegmentedCapsule(
    options: List<LiquidGlassSegmentOption<T>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    capsuleHeight: Dp = 48.dp,
    cornerRadius: Dp = 26.dp,
    lensColors: List<Color>? = null,
    compactVerticalLayout: Boolean = false,
) {
    if (options.isEmpty()) return

    val glass = LocalMonoGlassTokens.current
    val lightState = LocalGlassLightVector.current
    val glowConfig = LocalGlassGlowConfig.current
    val view = LocalView.current
    val rippleScope = rememberCoroutineScope()
    val selectedIndex = options.indexOfFirst { it.value == selectedValue }.coerceAtLeast(0)

    var previousIndex by remember { mutableIntStateOf(selectedIndex) }
    val leftEdge = remember { Animatable(selectedIndex.toFloat()) }
    val rightEdge = remember { Animatable((selectedIndex + 1).toFloat()) }

    LaunchedEffect(selectedIndex) {
        val targetLeft = selectedIndex.toFloat()
        val targetRight = (selectedIndex + 1).toFloat()
        val movingRight = selectedIndex >= previousIndex
        previousIndex = selectedIndex

        val fastSpec = spring<Float>(dampingRatio = 0.68f, stiffness = 540f)
        val trailingSpec = spring<Float>(dampingRatio = 0.64f, stiffness = 310f)

        launch {
            leftEdge.animateTo(
                targetValue = targetLeft,
                animationSpec = if (movingRight) trailingSpec else fastSpec,
            )
        }
        launch {
            rightEdge.animateTo(
                targetValue = targetRight,
                animationSpec = if (movingRight) fastSpec else trailingSpec,
            )
        }
    }

    val activeColors = lensColors ?: listOf(
        glass.capsuleLensStart,
        glass.capsuleLensMid,
        glass.capsuleLensEnd,
    )

    LiquidGlassSurface(
        shape = RoundedCornerShape(cornerRadius),
        elevation = 12.dp,
        isDock = true,
        customFillBrush = Brush.verticalGradient(
            colors = listOf(
                glass.capsuleTrackStart,
                glass.capsuleTrackEnd,
            ),
        ),
        customBorderColor = glass.specularHighlight.copy(alpha = if (glass.isDark) 0.55f else 0.92f),
        customShadowColor = activeColors.firstOrNull() ?: glass.orbPrimary,
        modifier = modifier,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
        ) {
            val slotWidth = maxWidth / options.size
            val rawLeft = minOf(leftEdge.value, rightEdge.value - 0.85f).coerceAtLeast(0f)
            val rawRight = maxOf(rightEdge.value, rawLeft + 0.85f).coerceAtMost(options.size.toFloat())
            val spanUnits = (rawRight - rawLeft).coerceIn(0.85f, options.size.toFloat())
            val stretchAmount = abs(spanUnits - 1f).coerceIn(0f, 1.5f)
            val dropletBulgeY = 1f + (stretchAmount * 0.085f).coerceAtMost(0.11f)
            val dropletShape = RoundedCornerShape((cornerRadius - 4.dp).coerceAtLeast(14.dp))

            // Sliding 3D Liquid Glass Droplet Capsule
            Box(
                modifier = Modifier
                    .offset(x = slotWidth * rawLeft)
                    .width(slotWidth * spanUnits)
                    .height(capsuleHeight)
                    .graphicsLayer {
                        scaleY = dropletBulgeY
                    }
                    .shadow(
                        elevation = 10.dp,
                        shape = dropletShape,
                        ambientColor = activeColors.first().copy(alpha = 0.45f),
                        spotColor = activeColors.last().copy(alpha = 0.55f),
                    )
                    .clip(dropletShape)
                    .background(brush = Brush.linearGradient(colors = activeColors))
                    .drawBehind {
                        val cr = (cornerRadius - 4.dp).coerceAtLeast(14.dp).toPx()
                        val light = lightState.value
                        val normX = ((light.x + 1f) * 0.5f).coerceIn(0.10f, 0.90f)
                        val normY = ((light.y + 1f) * 0.5f).coerceIn(0.10f, 0.90f)

                        // Upper curved glass sheen inside droplet
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.56f),
                                    Color.White.copy(alpha = 0.14f),
                                    Color.Transparent,
                                ),
                                startY = 0f,
                                endY = size.height * 0.54f,
                            ),
                            topLeft = Offset(2.dp.toPx(), 1.5.dp.toPx()),
                            size = Size(
                                width = (size.width - 4.dp.toPx()).coerceAtLeast(0f),
                                height = (size.height * 0.54f).coerceAtLeast(0f),
                            ),
                            cornerRadius = CornerRadius(cr, cr),
                        )
                        // Tilt-reactive internal crystal refraction glow
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.42f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * normX, size.height * (normY * 0.65f)),
                                radius = size.maxDimension * 0.68f,
                            ),
                            radius = size.maxDimension * 0.68f,
                            center = Offset(size.width * normX, size.height * (normY * 0.65f)),
                        )
                        // Crisp 1.4dp glossy top+left rim highlight
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    glass.capsuleLensRim,
                                    glass.lensRimCyan.copy(alpha = 0.55f),
                                    Color.White.copy(alpha = 0.25f),
                                ),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height),
                            ),
                            cornerRadius = CornerRadius(cr, cr),
                            style = Stroke(width = 1.4.dp.toPx()),
                        )
                    },
            )

            // Interactive Tab Segments
            Row(modifier = Modifier.fillMaxWidth()) {
                options.forEach { option ->
                    val isSelected = option.value == selectedValue
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val contentScale by animateFloatAsState(
                        targetValue = when {
                            isPressed -> 0.92f
                            isSelected -> 1.04f
                            else -> 0.98f
                        },
                        animationSpec = spring(dampingRatio = 0.62f, stiffness = 480f),
                        label = "segment_content_scale",
                    )

                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            Color.White
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        animationSpec = tween(220),
                        label = "segment_content_color",
                    )

                    val segRipple = remember { Animatable(0f) }
                    val segRippleOrigin = remember { mutableStateOf(Offset.Zero) }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(capsuleHeight)
                            .clip(dropletShape)
                            .semantics { selected = isSelected }
                            .pointerInput(option.value, glowConfig.enabled) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    segRippleOrigin.value = down.position
                                    if (glowConfig.enabled) {
                                        rippleScope.launch {
                                            segRipple.snapTo(0f)
                                            segRipple.animateTo(
                                                targetValue = 1f,
                                                animationSpec = tween(420, easing = FastOutSlowInEasing),
                                            )
                                        }
                                    }
                                }
                            }
                            .drawWithContent {
                                drawContent()
                                val p = segRipple.value
                                if (glowConfig.enabled && p > 0f && p < 1f) {
                                    val intensityScale = when (glowConfig.intensityMode) {
                                        com.example.data.GlowIntensityMode.REALISTIC -> 1.25f
                                        com.example.data.GlowIntensityMode.NATURAL -> 1.0f
                                        com.example.data.GlowIntensityMode.SOFT -> 0.65f
                                    }
                                    val alpha = ((1f - p) * 0.42f * intensityScale).coerceIn(0f, 1f)
                                    val r = (size.maxDimension * (0.18f + 0.90f * p)).coerceAtLeast(1f)
                                    val c = if (segRippleOrigin.value == Offset.Zero) {
                                        Offset(size.width / 2f, size.height / 2f)
                                    } else {
                                        segRippleOrigin.value
                                    }
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colorStops = arrayOf(
                                                0.0f to Color.White.copy(alpha = alpha * 0.6f),
                                                0.35f to glass.orbSecondary.copy(alpha = alpha * 0.8f),
                                                0.70f to glass.orbPrimary.copy(alpha = alpha * 0.5f),
                                                1.0f to Color.Transparent,
                                            ),
                                            center = c,
                                            radius = r,
                                        ),
                                        radius = r,
                                        center = c,
                                    )
                                }
                            }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onSelect(option.value)
                                },
                            )
                            .then(
                                if (option.testTag.isNotEmpty()) {
                                    Modifier.testTag(option.testTag)
                                } else {
                                    Modifier
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (compactVerticalLayout && option.icon != null) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .graphicsLayer {
                                        scaleX = contentScale
                                        scaleY = contentScale
                                    },
                            ) {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = option.label,
                                    tint = contentColor,
                                    modifier = Modifier.size(19.dp),
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = contentColor,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp)
                                    .graphicsLayer {
                                        scaleX = contentScale
                                        scaleY = contentScale
                                    },
                            ) {
                                if (option.icon != null) {
                                    Icon(
                                        imageVector = option.icon,
                                        contentDescription = null,
                                        tint = contentColor,
                                        modifier = Modifier.size(17.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = contentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Floating iOS Liquid Glass bottom workspace navigation dock with a jelly-morphing glass capsule.
 */
@Composable
fun LiquidGlassWorkspaceBottomNav(
    currentRoute: String,
    onNavigateRoute: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current
    val navOptions = remember {
        listOf(
            LiquidGlassSegmentOption(
                value = ROUTE_CHAT,
                label = "Chat",
                icon = Icons.Filled.ChatBubbleOutline,
                testTag = "bottom_nav_chat",
            ),
            LiquidGlassSegmentOption(
                value = ROUTE_LIBRARY,
                label = "Library",
                icon = Icons.Filled.CollectionsBookmark,
                testTag = "bottom_nav_library",
            ),
            LiquidGlassSegmentOption(
                value = ROUTE_TASKS,
                label = "Tasks",
                icon = Icons.Filled.Schedule,
                testTag = "bottom_nav_tasks",
            ),
            LiquidGlassSegmentOption(
                value = ROUTE_TOOLS,
                label = "Tools",
                icon = Icons.Filled.Extension,
                testTag = "bottom_nav_tools",
            ),
            LiquidGlassSegmentOption(
                value = ROUTE_VIDEOS,
                label = "Videos",
                icon = Icons.Filled.MovieCreation,
                testTag = "bottom_nav_videos",
            ),
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        LiquidGlassSegmentedCapsule(
            options = navOptions,
            selectedValue = currentRoute,
            onSelect = onNavigateRoute,
            capsuleHeight = 54.dp,
            cornerRadius = 30.dp,
            lensColors = listOf(glass.orbPrimary, glass.orbSecondary, glass.orbTertiary),
            compactVerticalLayout = true,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .testTag("workspace_bottom_nav"),
        )
    }
}

/**
 * Shared 3D Liquid Glass toggle switch with jelly thumb stretch physics and glossy rim highlights.
 */
@Composable
fun LiquidGlassToggleSwitch(
    checked: Boolean,
    accentColor: Color,
    onCheckedChange: (Boolean) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current
    val view = LocalView.current

    val thumbProgress = remember { Animatable(if (checked) 1f else 0f) }
    val thumbStretch = remember { Animatable(1f) }

    LaunchedEffect(checked) {
        launch {
            thumbStretch.animateTo(
                targetValue = 1.22f,
                animationSpec = spring(dampingRatio = 0.70f, stiffness = 700f),
            )
            thumbStretch.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.52f, stiffness = 460f),
            )
        }
        thumbProgress.animateTo(
            targetValue = if (checked) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.64f, stiffness = 480f),
        )
    }

    val trackAlpha by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(220),
        label = "glass_switch_track_alpha",
    )

    Box(
        modifier = modifier
            .size(width = 58.dp, height = 48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 26.dp),
                role = Role.Switch,
                onClickLabel = contentDescription,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onCheckedChange(!checked)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 54.dp, height = 32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            glass.capsuleTrackStart,
                            glass.capsuleTrackEnd,
                        ),
                    ),
                )
                .drawBehind {
                    if (trackAlpha > 0.01f) {
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = trackAlpha),
                                    glass.orbSecondary.copy(alpha = trackAlpha * 0.90f),
                                ),
                            ),
                            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                        )
                    }
                }
                .border(
                    width = 1.1.dp,
                    color = if (checked) glass.capsuleLensRim else glass.glassBorder,
                    shape = RoundedCornerShape(16.dp),
                )
                .padding(horizontal = 3.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = 22.dp * thumbProgress.value)
                    .size(26.dp)
                    .graphicsLayer {
                        scaleX = thumbStretch.value
                        scaleY = 1f - ((thumbStretch.value - 1f) * 0.35f)
                    }
                    .shadow(6.dp, CircleShape, ambientColor = accentColor, spotColor = accentColor)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White,
                                Color.White.copy(alpha = 0.88f),
                            ),
                        ),
                    )
                    .border(1.dp, Color.White, CircleShape),
            )
        }
    }
}
