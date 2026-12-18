package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MonoSettings
import com.example.data.VoiceLanguage
import com.example.ui.components.AuroraLiquidBackdrop
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPressableSurface
import com.example.ui.components.LiquidGlassSegmentOption
import com.example.ui.components.LiquidGlassSegmentedCapsule
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LiquidGlassToggleSwitch
import com.example.ui.components.scrollDepthEffect
import com.example.ui.theme.LocalMonoGlassTokens

@Composable
fun SettingsScreen(
    settings: MonoSettings,
    onBack: () -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSelectLanguage: (VoiceLanguage) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onToggleMute: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    Box(
        modifier = modifier.fillMaxSize(),
    ) {
        AuroraLiquidBackdrop()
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
                                    style = MaterialTheme.typography.titleLarge,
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
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // 1. Prominent Appearance / Theme Morphing Toggle Card
                    item(key = "card_appearance") {
                        val glass = LocalMonoGlassTokens.current
                        SettingsGlassCard(
                            modifier = Modifier.scrollDepthEffect(listState, "card_appearance"),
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
                            modifier = Modifier.scrollDepthEffect(listState, "card_language"),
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
                            modifier = Modifier.scrollDepthEffect(listState, "card_voice"),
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

                    // 4. App Info & Storage Navigation Card
                    item(key = "card_app_info_storage") {
                        val glass = LocalMonoGlassTokens.current
                        LiquidGlassPressableSurface(
                            onClick = onOpenStorage,
                            shape = RoundedCornerShape(24.dp),
                            elevation = 10.dp,
                            customShadowColor = glass.orbPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .scrollDepthEffect(listState, "card_app_info_storage")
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

                    // 5. Clickable About Mono AI Chat Card (App Version v1.0.0.0)
                    item(key = "card_about") {
                        val glass = LocalMonoGlassTokens.current
                        LiquidGlassPressableSurface(
                            onClick = onOpenAbout,
                            shape = RoundedCornerShape(24.dp),
                            elevation = 10.dp,
                            customShadowColor = glass.orbSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .scrollDepthEffect(listState, "card_about")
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
    }
}

@Composable
private fun SettingsGlassCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    LiquidGlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = 10.dp,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            content()
        }
    }
}
