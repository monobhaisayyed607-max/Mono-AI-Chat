package com.example.ui.screens

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.admin.MonoDeviceAdminReceiver
import com.example.ai.GoogleUserAccount
import com.example.data.MonoSettings
import com.example.data.QuickChipItem
import com.example.data.VoiceLanguage
import com.example.data.GlowIntensityMode
import com.example.ui.components.AuroraLiquidBackdrop
import com.example.ui.components.CustomizeQuickChipsDialog
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPressableSurface
import com.example.ui.components.LiquidGlassSegmentOption
import com.example.ui.components.LiquidGlassSegmentedCapsule
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LiquidGlassToggleSwitch
import com.example.ui.components.MonoGlassRadii
import com.example.ui.components.estimatedScrollOffsetPx
import com.example.ui.components.liquidOverscrollBounce
import com.example.ui.components.rememberScrollTiltVelocity
import com.example.ui.components.scrollDepthEffect
import com.example.ui.components.staggeredGlassReveal
import com.example.ui.theme.LocalMonoGlassTokens

@Composable
fun SettingsScreen(
    settings: MonoSettings,
    googleUser: GoogleUserAccount?,
    isAuthLoading: Boolean,
    onBack: () -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSelectLanguage: (VoiceLanguage) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onToggleMute: () -> Unit,
    onSignInWithGoogle: (Context) -> Unit,
    onSignOutGoogle: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenAbout: () -> Unit,
    onToggleGlowOnTouch: (Boolean) -> Unit,
    onSelectGlowIntensityMode: (GlowIntensityMode) -> Unit,
    onSaveCustomQuickChips: (List<QuickChipItem>) -> Unit = {},
    onResetCustomQuickChips: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val scrollTilt = rememberScrollTiltVelocity(listState)
    var showCustomizeChipsDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
    ) {
        AuroraLiquidBackdrop(
            scrollOffsetPx = { listState.estimatedScrollOffsetPx() },
        )
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LiquidGlassIconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("settings_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(21.dp),
                            )
                        }

                        LiquidGlassSurface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(26.dp),
                            elevation = 8.dp,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 11.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_title),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }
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
                        .widthIn(max = 720.dp)
                        .liquidOverscrollBounce(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // 0. Google Account Login / Logout Card
                    item(key = "card_google_auth") {
                        GoogleAccountSettingsCard(
                            googleUser = googleUser,
                            isAuthLoading = isAuthLoading,
                            onSignIn = onSignInWithGoogle,
                            onSignOut = onSignOutGoogle,
                            modifier = Modifier
                                .staggeredGlassReveal(index = 0, revealKey = "card_google_auth")
                                .scrollDepthEffect(listState, "card_google_auth", scrollTilt),
                        )
                    }

                    // 1. Prominent Appearance / Theme Morphing Toggle Card
                    item(key = "card_appearance") {
                        val glass = LocalMonoGlassTokens.current
                        SettingsGlassCard(
                            modifier = Modifier
                                .staggeredGlassReveal(index = 1, revealKey = "card_appearance")
                                .scrollDepthEffect(listState, "card_appearance", scrollTilt),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.settings_appearance_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.settings_appearance_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            val lightLabel = stringResource(R.string.settings_theme_light)
                            val darkLabel = stringResource(R.string.settings_theme_dark)
                            val themeOptions = remember(lightLabel, darkLabel) {
                                listOf(
                                    LiquidGlassSegmentOption(
                                        value = false,
                                        label = lightLabel,
                                        icon = Icons.Filled.LightMode,
                                        testTag = "theme_light_button",
                                    ),
                                    LiquidGlassSegmentOption(
                                        value = true,
                                        label = darkLabel,
                                        icon = Icons.Filled.DarkMode,
                                        testTag = "theme_dark_button",
                                    ),
                                )
                            }
                            LiquidGlassSegmentedCapsule(
                                options = themeOptions,
                                selectedValue = settings.isDarkTheme,
                                onSelect = onToggleDarkTheme,
                                capsuleHeight = 52.dp,
                                cornerRadius = 24.dp,
                                lensColors = if (settings.isDarkTheme) {
                                    listOf(glass.orbPrimary, glass.orbTertiary)
                                } else {
                                    listOf(glass.orbPrimary, glass.orbSecondary)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    // 2. Voice Language Morphing Capsule Selection Card
                    item(key = "card_language") {
                        val glass = LocalMonoGlassTokens.current
                        SettingsGlassCard(
                            modifier = Modifier
                                .staggeredGlassReveal(index = 2, revealKey = "card_language")
                                .scrollDepthEffect(listState, "card_language", scrollTilt),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Translate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.settings_language_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.settings_language_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                            val languageOptions = remember {
                                VoiceLanguage.entries.map { language ->
                                    LiquidGlassSegmentOption(
                                        value = language,
                                        label = language.displayName,
                                        testTag = "language_option_${language.name.lowercase()}",
                                    )
                                }
                            }
                            LiquidGlassSegmentedCapsule(
                                options = languageOptions,
                                selectedValue = settings.voiceLanguage,
                                onSelect = onSelectLanguage,
                                capsuleHeight = 48.dp,
                                cornerRadius = 22.dp,
                                lensColors = listOf(glass.orbPrimary, glass.orbTertiary),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = settings.voiceLanguage.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    // 3. Auto-Speak & Mute Card
                    item(key = "card_voice") {
                        val glass = LocalMonoGlassTokens.current
                        SettingsGlassCard(
                            modifier = Modifier
                                .staggeredGlassReveal(index = 3, revealKey = "card_voice")
                                .scrollDepthEffect(listState, "card_voice", scrollTilt),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleAutoSpeak(!settings.autoSpeak) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_autospeak_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(R.string.settings_autospeak_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                LiquidGlassToggleSwitch(
                                    checked = settings.autoSpeak,
                                    accentColor = glass.orbPrimary,
                                    onCheckedChange = onToggleAutoSpeak,
                                    contentDescription = stringResource(R.string.settings_autospeak_title),
                                    modifier = Modifier.testTag("auto_speak_switch"),
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleMute() }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_mute_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(R.string.settings_mute_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                LiquidGlassToggleSwitch(
                                    checked = settings.isMuted,
                                    accentColor = MaterialTheme.colorScheme.error,
                                    onCheckedChange = { onToggleMute() },
                                    contentDescription = stringResource(R.string.settings_mute_title),
                                    modifier = Modifier.testTag("mute_voice_switch"),
                                )
                            }
                        }
                    }

                    // 3.5. Glow on Touch & Intensity Modes Card
                    item(key = "card_glow_on_touch") {
                        val glass = LocalMonoGlassTokens.current
                        SettingsGlassCard(
                            modifier = Modifier
                                .staggeredGlassReveal(index = 4, revealKey = "card_glow_on_touch")
                                .scrollDepthEffect(listState, "card_glow_on_touch", scrollTilt),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleGlowOnTouch(!settings.glowOnTouchEnabled) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Glow on touch",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Display a brief light effect when touching UI elements with advanced resource effects.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                LiquidGlassToggleSwitch(
                                    checked = settings.glowOnTouchEnabled,
                                    accentColor = glass.orbPrimary,
                                    onCheckedChange = onToggleGlowOnTouch,
                                    contentDescription = "Glow on touch",
                                    modifier = Modifier.testTag("glow_on_touch_switch"),
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Glow intensity style mode",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            val glowOptions = remember {
                                GlowIntensityMode.entries.map { mode ->
                                    LiquidGlassSegmentOption(
                                        value = mode,
                                        label = mode.displayName,
                                        testTag = "glow_mode_${mode.name.lowercase()}",
                                    )
                                }
                            }
                            LiquidGlassSegmentedCapsule(
                                options = glowOptions,
                                selectedValue = settings.glowIntensityMode,
                                onSelect = onSelectGlowIntensityMode,
                                capsuleHeight = 46.dp,
                                cornerRadius = 20.dp,
                                lensColors = listOf(glass.orbPrimary, glass.orbSecondary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = settings.glowIntensityMode.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    // 3.8. Customize Quick Suggestion Chips Card
                    item(key = "card_quick_chips") {
                        val glass = LocalMonoGlassTokens.current
                        val chipCount = settings.customQuickChips.size
                        LiquidGlassPressableSurface(
                            onClick = { showCustomizeChipsDialog = true },
                            shape = RoundedCornerShape(MonoGlassRadii.Card),
                            elevation = 10.dp,
                            customShadowColor = glass.orbSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredGlassReveal(index = 5, revealKey = "card_quick_chips")
                                .scrollDepthEffect(listState, "card_quick_chips", scrollTilt)
                                .testTag("settings_quick_chips_row"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = null,
                                    tint = glass.orbSecondary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.customize_chips_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "$chipCount active chips • Add, edit, remove, or reset",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    // 3.9. Device Admin Uninstall Protection Card
                    item(key = "card_device_admin") {
                        DeviceAdminSettingsCard(
                            modifier = Modifier
                                .staggeredGlassReveal(index = 6, revealKey = "card_device_admin")
                                .scrollDepthEffect(listState, "card_device_admin", scrollTilt),
                        )
                    }

                    // 4. App Info & Storage Navigation Card
                    item(key = "card_app_info_storage") {
                        val glass = LocalMonoGlassTokens.current
                        LiquidGlassPressableSurface(
                            onClick = onOpenStorage,
                            shape = RoundedCornerShape(MonoGlassRadii.Card),
                            elevation = 10.dp,
                            customShadowColor = glass.orbPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredGlassReveal(index = 6, revealKey = "card_app_info_storage")
                                .scrollDepthEffect(listState, "card_app_info_storage", scrollTilt)
                                .testTag("settings_app_info_row"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Storage,
                                    contentDescription = null,
                                    tint = glass.orbPrimary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_app_info_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(R.string.settings_app_info_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    // 5. Clickable About Mono AI Chat Card
                    item(key = "card_about") {
                        val glass = LocalMonoGlassTokens.current
                        LiquidGlassPressableSurface(
                            onClick = onOpenAbout,
                            shape = RoundedCornerShape(MonoGlassRadii.Card),
                            elevation = 10.dp,
                            customShadowColor = glass.orbSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredGlassReveal(index = 6, revealKey = "card_about")
                                .scrollDepthEffect(listState, "card_about", scrollTilt)
                                .testTag("settings_about_row"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_about_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(R.string.settings_about_version_subtitle),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = glass.orbPrimary,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showCustomizeChipsDialog) {
            CustomizeQuickChipsDialog(
                chips = settings.customQuickChips,
                onDismiss = { showCustomizeChipsDialog = false },
                onSave = { updated ->
                    onSaveCustomQuickChips(updated)
                    showCustomizeChipsDialog = false
                },
                onResetDefaults = {
                    onResetCustomQuickChips()
                    showCustomizeChipsDialog = false
                },
            )
        }
    }
}

@Composable
private fun GoogleAccountSettingsCard(
    googleUser: GoogleUserAccount?,
    isAuthLoading: Boolean,
    onSignIn: (Context) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val glass = LocalMonoGlassTokens.current
    var showSignOutConfirm by remember { mutableStateOf(false) }

    SettingsGlassCard(
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(glass.orbPrimary, glass.orbSecondary),
                        ),
                        shape = CircleShape,
                    )
                    .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (googleUser != null && !googleUser.photoUrl.isNullOrBlank()) {
                    coil.compose.AsyncImage(
                        model = googleUser.photoUrl,
                        contentDescription = "Profile Photo",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    )
                } else if (googleUser != null) {
                    Text(
                        text = googleUser.name.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.CloudSync,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = googleUser?.name ?: "Google Account Sync",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = googleUser?.email ?: "Sign in to securely backup & sync chats",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (googleUser == null) {
            LiquidGlassPressableSurface(
                onClick = { onSignIn(context) },
                shape = RoundedCornerShape(18.dp),
                elevation = 6.dp,
                vividSurface = true,
                customFillBrush = Brush.linearGradient(
                    colors = listOf(glass.orbPrimary, glass.orbSecondary),
                ),
                customBorderColor = Color.White.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("google_signin_button"),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isAuthLoading) "Signing in…" else "Continue with Google",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }
        } else {
            val errorColor = MaterialTheme.colorScheme.error
            LiquidGlassPressableSurface(
                onClick = { showSignOutConfirm = true },
                shape = RoundedCornerShape(18.dp),
                elevation = 4.dp,
                vividSurface = true,
                customFillBrush = Brush.linearGradient(
                    colors = listOf(errorColor, errorColor.copy(alpha = 0.88f)),
                ),
                customBorderColor = Color.White.copy(alpha = 0.65f),
                customShadowColor = errorColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("google_signout_button"),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Log out",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }
        }
    }

    if (showSignOutConfirm) {
        val errorColor = MaterialTheme.colorScheme.error
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { showSignOutConfirm = false }
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(26.dp),
                elevation = 20.dp,
                isDock = true,
                customShadowColor = errorColor,
                modifier = Modifier
                    .widthIn(max = 380.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {}
                    .testTag("signout_confirm_dialog"),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Sign out of Google Account?",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = errorColor,
                    )
                    Text(
                        text = "You can sign back in at any time to resume cloud sync and backups.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LiquidGlassPressableSurface(
                            onClick = { showSignOutConfirm = false },
                            shape = RoundedCornerShape(16.dp),
                            elevation = 4.dp,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Cancel",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        LiquidGlassPressableSurface(
                            onClick = {
                                showSignOutConfirm = false
                                onSignOut()
                            },
                            shape = RoundedCornerShape(16.dp),
                            elevation = 8.dp,
                            vividSurface = true,
                            customFillBrush = Brush.linearGradient(
                                colors = listOf(errorColor, errorColor.copy(alpha = 0.88f)),
                            ),
                            customBorderColor = Color.White.copy(alpha = 0.65f),
                            customShadowColor = errorColor,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Log out",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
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
private fun DeviceAdminSettingsCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val glass = LocalMonoGlassTokens.current
    val dpm = remember(context) {
        context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    }
    val adminComponent = remember(context) {
        MonoDeviceAdminReceiver.componentName(context)
    }
    val addExplanation = stringResource(R.string.device_admin_description)
    val labelOn = stringResource(R.string.settings_device_admin_on)
    val labelOff = stringResource(R.string.settings_device_admin_off)

    var isAdminActive by remember {
        mutableStateOf(runCatching { dpm.isAdminActive(adminComponent) }.getOrDefault(false))
    }

    val refreshAdminStatus = remember(dpm, adminComponent) {
        {
            isAdminActive = runCatching { dpm.isAdminActive(adminComponent) }.getOrDefault(false)
        }
    }

    DisposableEffect(lifecycleOwner, refreshAdminStatus) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshAdminStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val addAdminLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        refreshAdminStatus()
    }

    val toggleDeviceAdmin: () -> Unit = {
        if (isAdminActive) {
            runCatching { dpm.removeActiveAdmin(adminComponent) }
                .onFailure {
                    Toast.makeText(
                        context,
                        "Unable to disable Device Admin right now.",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            refreshAdminStatus()
        } else {
            val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
                putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, addExplanation)
            }
            runCatching { addAdminLauncher.launch(intent) }
                .onFailure {
                    Toast.makeText(
                        context,
                        "Device Admin screen is unavailable on this device.",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
        }
    }

    SettingsGlassCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = toggleDeviceAdmin)
                .padding(vertical = 4.dp)
                .testTag("settings_device_admin_row"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        brush = if (isAdminActive) {
                            Brush.linearGradient(listOf(glass.orbPrimary, glass.orbSecondary))
                        } else {
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                ),
                            )
                        },
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = if (isAdminActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_device_admin_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isAdminActive) {
                                    glass.orbPrimary.copy(alpha = 0.18f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                },
                            )
                            .border(
                                width = 1.dp,
                                color = if (isAdminActive) {
                                    glass.orbPrimary.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                },
                                shape = RoundedCornerShape(10.dp),
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = if (isAdminActive) labelOn else labelOff,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isAdminActive) glass.orbPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.settings_device_admin_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            LiquidGlassToggleSwitch(
                checked = isAdminActive,
                accentColor = glass.orbPrimary,
                onCheckedChange = { toggleDeviceAdmin() },
                contentDescription = stringResource(R.string.settings_device_admin_title),
                modifier = Modifier.testTag("device_admin_switch"),
            )
        }
    }
}

@Composable
private fun SettingsGlassCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val glass = LocalMonoGlassTokens.current
    LiquidGlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(MonoGlassRadii.Card),
        elevation = 12.dp,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            content()
        }
    }
}
