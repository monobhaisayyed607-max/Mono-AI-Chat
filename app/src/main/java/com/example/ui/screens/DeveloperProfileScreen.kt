package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MonoSettings
import com.example.ui.components.AuroraLiquidBackdrop
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPressableSurface
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LiquidGlassToggleSwitch
import com.example.ui.components.MonoLiquidLogo
import com.example.ui.components.scrollDepthEffect
import com.example.ui.theme.LocalMonoGlassTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DeveloperProfileScreen(
    settings: MonoSettings,
    onBack: () -> Unit,
    onToggleChatLock: (Boolean) -> Unit,
    onToggleRestrictedChat: (Boolean) -> Unit,
    onToggleTranslateMessages: (Boolean) -> Unit,
    onToggleFavoriteChat: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val glass = LocalMonoGlassTokens.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var showMoreMenu by remember { mutableStateOf(false) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    val showTemporaryFeedback: (String) -> Unit = { msg ->
        feedbackBanner = msg
        scope.launch {
            delay(2_200L)
            if (feedbackBanner == msg) {
                feedbackBanner = null
            }
        }
    }

    val openInstagramProfile: () -> Unit = {
        val igIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.instagram.com/mono_bhai_786/"),
        )
        runCatching {
            context.startActivity(igIntent)
        }.onFailure {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Instagram Handle", "@mono_bhai_786"))
            showTemporaryFeedback("Copied @mono_bhai_786 to clipboard")
        }
    }

    val copyHandleToClipboard: () -> Unit = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Instagram Handle", "@mono_bhai_786"))
        showTemporaryFeedback("Copied @mono_bhai_786")
    }

    Box(modifier = modifier.fillMaxSize()) {
        AuroraLiquidBackdrop()

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LiquidGlassIconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("profile_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(21.dp),
                        )
                    }

                    LiquidGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        elevation = 6.dp,
                        customShadowColor = glass.orbPrimary,
                    ) {
                        Text(
                            text = stringResource(R.string.profile_screen_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                    }

                    LiquidGlassIconButton(
                        onClick = { showMoreMenu = true },
                        modifier = Modifier.testTag("profile_more_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = stringResource(R.string.profile_more_actions),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Feedback toast pill when handle copied or action triggered
                    item(key = "feedback_banner") {
                        AnimatedVisibility(
                            visible = feedbackBanner != null,
                            enter = fadeIn() + scaleIn(initialScale = 0.94f),
                            exit = fadeOut() + scaleOut(targetScale = 0.94f),
                        ) {
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                elevation = 8.dp,
                                customShadowColor = glass.orbSecondary,
                                customBorderColor = glass.orbSecondary.copy(alpha = 0.65f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = glass.orbPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = feedbackBanner.orEmpty(),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    // Centered Avatar, Display Name, Developer Badge & Social Pill
                    item(key = "profile_hero") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 6.dp)
                                .scrollDepthEffect(listState = listState, itemKey = "profile_hero"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // Circular glowing avatar frame with frosted glass border ring
                            Box(
                                modifier = Modifier
                                    .size(124.dp)
                                    .drawBehind {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    glass.orbSecondary.copy(alpha = 0.36f),
                                                    glass.orbTertiary.copy(alpha = 0.24f),
                                                    Color.Transparent,
                                                ),
                                                radius = size.maxDimension * 0.68f,
                                            ),
                                            radius = size.maxDimension * 0.68f,
                                        )
                                    }
                                    .shadow(
                                        elevation = 16.dp,
                                        shape = CircleShape,
                                        ambientColor = glass.orbPrimary.copy(alpha = 0.40f),
                                        spotColor = glass.orbTertiary.copy(alpha = 0.45f),
                                    )
                                    .clip(CircleShape)
                                    .background(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                glass.glassFillStart,
                                                glass.glassFillEnd,
                                            ),
                                        ),
                                    )
                                    .border(
                                        width = 2.dp,
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.95f),
                                                glass.orbSecondary.copy(alpha = 0.72f),
                                                glass.orbCoral.copy(alpha = 0.65f),
                                            ),
                                        ),
                                        shape = CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                MonoLiquidLogo(
                                    size = 92.dp,
                                    shape = CircleShape,
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = stringResource(R.string.profile_dev_name),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Subtitle Badge Pill
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                elevation = 6.dp,
                                customBorderColor = glass.specularHighlight.copy(alpha = 0.85f),
                                customShadowColor = glass.orbSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.profile_dev_badge),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Social Handle Pill with Instagram Icon: @mono_bhai_786
                            LiquidGlassPressableSurface(
                                onClick = openInstagramProfile,
                                shape = RoundedCornerShape(24.dp),
                                elevation = 8.dp,
                                customBorderColor = glass.specularHighlight.copy(alpha = 0.90f),
                                customShadowColor = glass.orbCoral,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .semantics(mergeDescendants = true) {}
                                    .testTag("profile_instagram_pill"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    InstagramGlyph(modifier = Modifier.size(18.dp))
                                    Text(
                                        text = stringResource(R.string.profile_social_handle),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    // Card 1: Chat Lock
                    item(key = "card_chat_lock") {
                        ProfileToggleGlassCard(
                            icon = Icons.Filled.Lock,
                            accentColor = glass.orbPrimary,
                            title = stringResource(R.string.profile_chat_lock),
                            subtitle = stringResource(R.string.profile_chat_lock_desc),
                            checked = settings.chatLockEnabled,
                            onCheckedChange = onToggleChatLock,
                            testTagName = "profile_chat_lock_switch",
                            modifier = Modifier.scrollDepthEffect(listState = listState, itemKey = "card_chat_lock"),
                        )
                    }

                    // Card 2: Restricted Chat (Off / On status)
                    item(key = "card_restricted_chat") {
                        val statusText = if (settings.restrictedChatEnabled) {
                            stringResource(R.string.profile_status_on)
                        } else {
                            stringResource(R.string.profile_status_off)
                        }
                        ProfileToggleGlassCard(
                            icon = Icons.Filled.Shield,
                            accentColor = glass.orbTertiary,
                            title = stringResource(R.string.profile_restricted_chat),
                            subtitle = stringResource(R.string.profile_restricted_chat_desc),
                            statusBadge = statusText,
                            checked = settings.restrictedChatEnabled,
                            onCheckedChange = onToggleRestrictedChat,
                            testTagName = "profile_restricted_chat_switch",
                            modifier = Modifier.scrollDepthEffect(listState = listState, itemKey = "card_restricted_chat"),
                        )
                    }

                    // Card 3: Translate Messages
                    item(key = "card_translate_messages") {
                        ProfileToggleGlassCard(
                            icon = Icons.Filled.Translate,
                            accentColor = glass.orbSecondary,
                            title = stringResource(R.string.profile_translate_messages),
                            subtitle = stringResource(R.string.profile_translate_messages_desc),
                            checked = settings.translateMessagesEnabled,
                            onCheckedChange = onToggleTranslateMessages,
                            testTagName = "profile_translate_switch",
                            modifier = Modifier.scrollDepthEffect(listState = listState, itemKey = "card_translate_messages"),
                        )
                    }

                    // Card 4: Add to Favorites (animated heart icon)
                    item(key = "card_favorites") {
                        ProfileFavoriteGlassCard(
                            isFavorite = settings.isFavoriteChat,
                            onToggle = { onToggleFavoriteChat(!settings.isFavoriteChat) },
                            modifier = Modifier.scrollDepthEffect(listState = listState, itemKey = "card_favorites"),
                        )
                    }

                    item(key = "bottom_spacer") {
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }
        }

        // Smooth Frosted 3-Dot Action Sheet
        ProfileMoreOptionsSheet(
            visible = showMoreMenu,
            onDismiss = { showMoreMenu = false },
            onCopyHandle = copyHandleToClipboard,
            onOpenInstagram = openInstagramProfile,
            onOpenSettings = onOpenSettings,
            onClearChat = {
                onClearChat()
                showTemporaryFeedback("Conversation cleared")
            },
        )
    }
}

@Composable
private fun ProfileToggleGlassCard(
    icon: ImageVector,
    accentColor: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTagName: String,
    statusBadge: String? = null,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current
    val view = LocalView.current

    LiquidGlassSurface(
        shape = RoundedCornerShape(24.dp),
        elevation = 10.dp,
        customBorderColor = glass.specularHighlight.copy(alpha = 0.90f),
        customShadowColor = accentColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onCheckedChange(!checked)
                    },
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        color = accentColor.copy(alpha = if (glass.isDark) 0.24f else 0.14f),
                        shape = RoundedCornerShape(14.dp),
                    )
                    .border(
                        width = 1.dp,
                        color = accentColor.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(14.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(21.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (statusBadge != null) {
                        val badgeBg by animateColorAsState(
                            targetValue = if (checked) {
                                accentColor.copy(alpha = 0.20f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            },
                            animationSpec = tween(220),
                            label = "status_badge_bg",
                        )
                        val badgeTextColor by animateColorAsState(
                            targetValue = if (checked) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = tween(220),
                            label = "status_badge_text",
                        )
                        Box(
                            modifier = Modifier
                                .background(badgeBg, RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = statusBadge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = badgeTextColor,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            LiquidGlassToggleSwitch(
                checked = checked,
                accentColor = accentColor,
                onCheckedChange = onCheckedChange,
                contentDescription = title,
                modifier = Modifier.testTag(testTagName),
            )
        }
    }
}

@Composable
private fun ProfileFavoriteGlassCard(
    isFavorite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current
    val view = LocalView.current
    val heartScale = remember { Animatable(1f) }

    LaunchedEffect(isFavorite) {
        if (isFavorite) {
            heartScale.animateTo(
                targetValue = 1.32f,
                animationSpec = spring(dampingRatio = 0.42f, stiffness = 580f),
            )
            heartScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.56f, stiffness = 460f),
            )
        } else {
            heartScale.animateTo(1f, animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f))
        }
    }

    val heartColor by animateColorAsState(
        targetValue = if (isFavorite) glass.orbCoral else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(240),
        label = "favorite_heart_color",
    )

    LiquidGlassPressableSurface(
        onClick = {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            onToggle()
        },
        shape = RoundedCornerShape(24.dp),
        elevation = 10.dp,
        isHighlighted = isFavorite,
        customBorderColor = if (isFavorite) {
            glass.orbCoral.copy(alpha = 0.65f)
        } else {
            glass.specularHighlight.copy(alpha = 0.90f)
        },
        customShadowColor = glass.orbCoral,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .semantics(mergeDescendants = true) {}
            .testTag("profile_favorites_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        color = glass.orbCoral.copy(alpha = if (isFavorite) 0.22f else 0.12f),
                        shape = RoundedCornerShape(14.dp),
                    )
                    .border(
                        width = 1.dp,
                        color = glass.orbCoral.copy(alpha = if (isFavorite) 0.55f else 0.25f),
                        shape = RoundedCornerShape(14.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = null,
                    tint = heartColor,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            scaleX = heartScale.value
                            scaleY = heartScale.value
                        },
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isFavorite) {
                        stringResource(R.string.profile_added_favorites)
                    } else {
                        stringResource(R.string.profile_add_favorites)
                    },
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (isFavorite) glass.orbCoral else MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isFavorite) {
                        "Mono AI Chat is starred in your favorites."
                    } else {
                        "Pin this assistant thread as a favorite."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Icon(
                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = stringResource(R.string.profile_add_favorites),
                tint = heartColor,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        scaleX = heartScale.value
                        scaleY = heartScale.value
                    },
            )
        }
    }
}

@Composable
private fun InstagramGlyph(modifier: Modifier = Modifier) {
    val glass = LocalMonoGlassTokens.current
    Canvas(modifier = modifier) {
        val stroke = 1.8.dp.toPx()
        val corner = size.minDimension * 0.28f
        val igBrush = Brush.linearGradient(
            colors = listOf(
                glass.orbTertiary,
                glass.orbCoral,
                glass.orbPrimary,
            ),
        )
        drawRoundRect(
            brush = igBrush,
            topLeft = Offset(stroke / 2f, stroke / 2f),
            size = Size(size.width - stroke, size.height - stroke),
            cornerRadius = CornerRadius(corner, corner),
            style = Stroke(width = stroke),
        )
        drawCircle(
            brush = igBrush,
            radius = size.minDimension * 0.22f,
            center = Offset(size.width / 2f, size.height / 2f),
            style = Stroke(width = stroke),
        )
        drawCircle(
            brush = igBrush,
            radius = size.minDimension * 0.065f,
            center = Offset(size.width * 0.74f, size.height * 0.26f),
        )
    }
}

@Composable
private fun ProfileMoreOptionsSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    onCopyHandle: () -> Unit,
    onOpenInstagram: () -> Unit,
    onOpenSettings: () -> Unit,
    onClearChat: () -> Unit,
) {
    val glass = LocalMonoGlassTokens.current
    var isMounted by remember { mutableStateOf(visible) }
    val progress = remember { Animatable(if (visible) 1f else 0f) }

    LaunchedEffect(visible) {
        if (visible) {
            isMounted = true
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f),
            )
        } else if (isMounted) {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.94f, stiffness = 440f),
            )
            isMounted = false
        }
    }

    if (!isMounted) return

    BackHandler(enabled = visible) {
        onDismiss()
    }

    val p = progress.value.coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.30f * p))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            elevation = 20.dp,
            isDock = true,
            customShadowColor = glass.orbPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .graphicsLayer {
                    translationY = (1f - p) * 320.dp.toPx()
                    alpha = p
                    val scale = 0.96f + p * 0.04f
                    scaleX = scale
                    scaleY = scale
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 42.dp, height = 4.dp)
                        .background(
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                            shape = CircleShape,
                        ),
                )

                Text(
                    text = "Profile Actions",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )

                ProfileMenuSheetRow(
                    icon = Icons.Filled.ContentCopy,
                    accent = glass.orbPrimary,
                    title = "Copy @mono_bhai_786",
                    onClick = {
                        onDismiss()
                        onCopyHandle()
                    },
                    testTag = "profile_menu_copy",
                )
                ProfileMenuSheetRow(
                    icon = Icons.Filled.OpenInNew,
                    accent = glass.orbCoral,
                    title = "Open Instagram Profile",
                    onClick = {
                        onDismiss()
                        onOpenInstagram()
                    },
                    testTag = "profile_menu_instagram",
                )
                ProfileMenuSheetRow(
                    icon = Icons.Outlined.Settings,
                    accent = glass.orbSecondary,
                    title = "Open App Settings",
                    onClick = {
                        onDismiss()
                        onOpenSettings()
                    },
                    testTag = "profile_menu_settings",
                )
                ProfileMenuSheetRow(
                    icon = Icons.Filled.DeleteSweep,
                    accent = MaterialTheme.colorScheme.error,
                    title = "Clear Conversation",
                    onClick = {
                        onDismiss()
                        onClearChat()
                    },
                    testTag = "profile_menu_clear",
                )

                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun ProfileMenuSheetRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    onClick: () -> Unit,
    testTag: String,
) {
    LiquidGlassPressableSurface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        elevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
