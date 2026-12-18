package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.VoiceLanguage
import com.example.ui.theme.LocalMonoGlassTokens
import kotlinx.coroutines.launch

/**
 * Silky-smooth 120Hz 3D Liquid Glass modal bottom sheet with zero-flicker in-tree overlay,
 * spring slide + scale settle, soft animated scrim, swipe-down dismiss, and back-button handling.
 */
@Composable
fun LiquidGlassModalSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    title: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glass = LocalMonoGlassTokens.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var isMounted by remember { mutableStateOf(visible) }
    val progress = remember { Animatable(if (visible) 1f else 0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var sheetHeightPx by remember { mutableFloatStateOf(1200f) }

    LaunchedEffect(visible) {
        if (visible) {
            isMounted = true
            dragOffsetY = 0f
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.84f, stiffness = 380f),
            )
        } else if (isMounted) {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.95f, stiffness = 460f),
            )
            dragOffsetY = 0f
            isMounted = false
        }
    }

    if (!isMounted) return

    BackHandler(enabled = visible) {
        onDismissRequest()
    }

    val dismissThresholdPx = with(density) { 110.dp.toPx() }
    val draggableState = rememberDraggableState { delta ->
        val next = dragOffsetY + delta
        dragOffsetY = if (next >= 0f) next else next * 0.18f
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Animated soft glass scrim
        val dragFade = (1f - (dragOffsetY / sheetHeightPx.coerceAtLeast(1f)).coerceIn(0f, 1f))
        val scrimAlpha = progress.value * dragFade * (if (glass.isDark) 0.58f else 0.30f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha.coerceIn(0f, 0.7f)))
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { onDismissRequest() })
                },
        )

        val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

        LiquidGlassSurface(
            shape = sheetShape,
            elevation = 22.dp,
            isDock = true,
            customBorderColor = glass.specularHighlight.copy(alpha = if (glass.isDark) 0.65f else 0.96f),
            customShadowColor = accentColor,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .onSizeChanged { size ->
                    if (size.height > 0) {
                        sheetHeightPx = size.height.toFloat()
                    }
                }
                .graphicsLayer {
                    val p = progress.value.coerceIn(0f, 1f)
                    val baseOffset = dragOffsetY.coerceAtLeast(0f)
                    val remainingTravel = (sheetHeightPx - baseOffset).coerceAtLeast(120f)
                    translationY = baseOffset + (1f - p) * remainingTravel
                    val s = 0.94f + p * 0.06f
                    scaleX = s
                    scaleY = 0.96f + p * 0.04f
                    alpha = p
                }
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Vertical,
                    onDragStopped = { velocity ->
                        if (dragOffsetY > dismissThresholdPx || velocity > 950f) {
                            onDismissRequest()
                        } else {
                            scope.launch {
                                val start = dragOffsetY
                                val snapAnim = Animatable(start)
                                snapAnim.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(dampingRatio = 0.76f, stiffness = 460f),
                                ) {
                                    dragOffsetY = value
                                }
                            }
                        }
                    },
                )
                .pointerInput(Unit) {
                    // Consume taps inside the sheet so they do not hit the scrim
                    detectTapGestures { }
                },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp),
            ) {
                // Centered top drag handle pill
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(4.5.dp)
                            .background(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                    alpha = if (glass.isDark) 0.55f else 0.38f,
                                ),
                                shape = CircleShape,
                            ),
                    )
                }

                // Header row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 10.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.testTag("sheet_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    content = content,
                )
            }
        }
    }
}

/**
 * 3D Liquid Glass Attachment & Feature Sheet triggered by the "+" dock button.
 */
@Composable
fun MonoAttachmentSheet(
    visible: Boolean,
    hasMessages: Boolean,
    onDismiss: () -> Unit,
    onPickPhoto: () -> Unit,
    onOpenCamera: () -> Unit,
    onPickFiles: () -> Unit,
    onNewChat: () -> Unit,
    onVoiceMode: () -> Unit,
    onDeepResearch: () -> Unit,
    onCanvasDraft: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val glass = LocalMonoGlassTokens.current

    LiquidGlassModalSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.attach_sheet_title),
        accentColor = glass.orbPrimary,
        modifier = Modifier.testTag("attachment_sheet"),
    ) {
        // Horizontally Scrollable Quick-Action Carousel (Photo, Camera, Files)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            item(key = "quick_photo") {
                QuickActionGlassCard(
                    title = stringResource(R.string.sheet_photo),
                    icon = Icons.Filled.PhotoLibrary,
                    accent = glass.orbPrimary,
                    onClick = {
                        onDismiss()
                        onPickPhoto()
                    },
                    modifier = Modifier.testTag("sheet_photo_card"),
                )
            }
            item(key = "quick_camera") {
                QuickActionGlassCard(
                    title = stringResource(R.string.sheet_camera),
                    icon = Icons.Filled.PhotoCamera,
                    accent = glass.orbSecondary,
                    onClick = {
                        onDismiss()
                        onOpenCamera()
                    },
                    modifier = Modifier.testTag("sheet_camera_card"),
                )
            }
            item(key = "quick_files") {
                QuickActionGlassCard(
                    title = stringResource(R.string.sheet_files),
                    icon = Icons.Filled.FolderOpen,
                    accent = glass.orbTertiary,
                    onClick = {
                        onDismiss()
                        onPickFiles()
                    },
                    modifier = Modifier.testTag("sheet_files_card"),
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Vertical list of Gemini-style UI features
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SheetFeatureRow(
                title = stringResource(R.string.action_new_chat),
                subtitle = if (hasMessages) {
                    stringResource(R.string.sheet_new_chat_desc)
                } else {
                    "Ready for a fresh start"
                },
                icon = Icons.Filled.AddComment,
                accent = glass.orbPrimary,
                onClick = {
                    onDismiss()
                    onNewChat()
                },
                modifier = Modifier.testTag("sheet_new_chat_row"),
            )

            SheetFeatureRow(
                title = stringResource(R.string.sheet_voice_mode),
                subtitle = stringResource(R.string.sheet_voice_mode_desc),
                icon = Icons.Filled.GraphicEq,
                accent = glass.orbSecondary,
                onClick = {
                    onDismiss()
                    onVoiceMode()
                },
                modifier = Modifier.testTag("sheet_voice_mode_row"),
            )

            SheetFeatureRow(
                title = stringResource(R.string.sheet_deep_research),
                subtitle = stringResource(R.string.sheet_deep_research_desc),
                icon = Icons.Filled.TravelExplore,
                accent = glass.orbTertiary,
                onClick = {
                    onDismiss()
                    onDeepResearch()
                },
                modifier = Modifier.testTag("sheet_deep_research_row"),
            )

            SheetFeatureRow(
                title = stringResource(R.string.sheet_canvas_draft),
                subtitle = stringResource(R.string.sheet_canvas_draft_desc),
                icon = Icons.Filled.EditNote,
                accent = glass.orbCoral,
                onClick = {
                    onDismiss()
                    onCanvasDraft()
                },
                modifier = Modifier.testTag("sheet_canvas_draft_row"),
            )

            SheetFeatureRow(
                title = stringResource(R.string.settings_title),
                subtitle = stringResource(R.string.sheet_settings_desc),
                icon = Icons.Outlined.Settings,
                accent = glass.orbPrimary,
                onClick = {
                    onDismiss()
                    onOpenSettings()
                },
                modifier = Modifier.testTag("sheet_settings_row"),
            )
        }
    }
}

/**
 * Matching 3D Liquid Glass Top-Left Menu Sheet with quick toggles for Language, Theme, and actions.
 */
@Composable
fun MonoTopMenuSheet(
    visible: Boolean,
    hasMessages: Boolean,
    selectedLanguage: VoiceLanguage,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onNewChat: () -> Unit,
    onAttachPhoto: () -> Unit,
    onSelectLanguage: (VoiceLanguage) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val glass = LocalMonoGlassTokens.current

    LiquidGlassModalSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.menu_sheet_title),
        accentColor = glass.orbSecondary,
        modifier = Modifier.testTag("top_menu_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SheetFeatureRow(
                title = stringResource(R.string.action_new_chat),
                subtitle = if (hasMessages) {
                    stringResource(R.string.sheet_new_chat_desc)
                } else {
                    "Conversation is already fresh"
                },
                icon = Icons.Filled.AddComment,
                accent = glass.orbPrimary,
                onClick = {
                    onDismiss()
                    onNewChat()
                },
                modifier = Modifier.testTag("menu_sheet_new_chat"),
            )

            SheetFeatureRow(
                title = stringResource(R.string.action_attach_photo),
                subtitle = stringResource(R.string.menu_attach_photo_desc),
                icon = Icons.Filled.PhotoLibrary,
                accent = glass.orbSecondary,
                onClick = {
                    onDismiss()
                    onAttachPhoto()
                },
                modifier = Modifier.testTag("menu_sheet_attach_photo"),
            )

            // Voice Language Jelly Morphing Glass Selector Card
            LiquidGlassSurface(
                shape = RoundedCornerShape(24.dp),
                elevation = 8.dp,
                customShadowColor = glass.orbTertiary,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlowingFeatureIcon(
                            icon = Icons.Filled.Translate,
                            accent = glass.orbTertiary,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.menu_voice_language),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val langOptions = remember {
                        VoiceLanguage.entries.map { lang ->
                            LiquidGlassSegmentOption(
                                value = lang,
                                label = lang.displayName,
                                testTag = "menu_sheet_lang_${lang.name.lowercase()}",
                            )
                        }
                    }
                    LiquidGlassSegmentedCapsule(
                        options = langOptions,
                        selectedValue = selectedLanguage,
                        onSelect = onSelectLanguage,
                        capsuleHeight = 48.dp,
                        cornerRadius = 22.dp,
                        lensColors = listOf(glass.orbPrimary, glass.orbTertiary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Theme (Light/Dark) Jelly Morphing Glass Switcher Card
            LiquidGlassSurface(
                shape = RoundedCornerShape(24.dp),
                elevation = 8.dp,
                customShadowColor = glass.orbCoral,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlowingFeatureIcon(
                            icon = Icons.Filled.Palette,
                            accent = glass.orbCoral,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.menu_theme),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val lightLabel = stringResource(R.string.settings_theme_light)
                    val darkLabel = stringResource(R.string.settings_theme_dark)
                    val themeOptions = remember(lightLabel, darkLabel) {
                        listOf(
                            LiquidGlassSegmentOption(
                                value = false,
                                label = lightLabel,
                                icon = Icons.Filled.LightMode,
                                testTag = "menu_sheet_theme_light",
                            ),
                            LiquidGlassSegmentOption(
                                value = true,
                                label = darkLabel,
                                icon = Icons.Filled.DarkMode,
                                testTag = "menu_sheet_theme_dark",
                            ),
                        )
                    }
                    LiquidGlassSegmentedCapsule(
                        options = themeOptions,
                        selectedValue = isDarkTheme,
                        onSelect = onToggleDarkTheme,
                        capsuleHeight = 48.dp,
                        cornerRadius = 22.dp,
                        lensColors = if (isDarkTheme) {
                            listOf(glass.orbPrimary, glass.orbTertiary)
                        } else {
                            listOf(glass.orbPrimary, glass.orbSecondary)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            SheetFeatureRow(
                title = stringResource(R.string.settings_title),
                subtitle = stringResource(R.string.sheet_settings_desc),
                icon = Icons.Outlined.Settings,
                accent = glass.orbPrimary,
                onClick = {
                    onDismiss()
                    onOpenSettings()
                },
                modifier = Modifier.testTag("menu_sheet_settings"),
            )
        }
    }
}

@Composable
private fun QuickActionGlassCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current
    val view = LocalView.current

    LiquidGlassPressableSurface(
        onClick = {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            onClick()
        },
        shape = RoundedCornerShape(22.dp),
        elevation = 10.dp,
        customShadowColor = accent,
        customBorderColor = glass.specularHighlight.copy(alpha = 0.85f),
        modifier = modifier
            .width(120.dp)
            .heightIn(min = 96.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.36f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = size.minDimension * 0.72f,
                            ),
                            radius = size.minDimension * 0.72f,
                        )
                    }
                    .shadow(elevation = 6.dp, shape = CircleShape, ambientColor = accent, spotColor = accent)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                accent,
                                accent.copy(alpha = 0.78f),
                            ),
                        ),
                        shape = CircleShape,
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.72f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SheetFeatureRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LiquidGlassPressableSurface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        elevation = 8.dp,
        customShadowColor = accent,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlowingFeatureIcon(icon = icon, accent = accent)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun GlowingFeatureIcon(
    icon: ImageVector,
    accent: Color,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.34f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.minDimension * 0.72f,
                    ),
                    radius = size.minDimension * 0.72f,
                )
            }
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.94f),
                        accent.copy(alpha = 0.74f),
                    ),
                ),
                shape = CircleShape,
            )
            .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
    }
}
