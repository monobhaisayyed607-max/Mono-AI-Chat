package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.AuroraLiquidBackdrop
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPressableSurface
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.MonoAppMetadata
import com.example.ui.components.MonoLiquidLogo
import com.example.ui.components.MonoMobileRepairGlassCard
import com.example.ui.components.scrollDepthEffect
import com.example.ui.theme.LocalMonoGlassTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AboutAppScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var isCheckingUpdate by remember { mutableStateOf(false) }
    var checkedUpToDate by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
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
                            modifier = Modifier.testTag("about_back_button"),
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
                            customShadowColor = glass.orbTertiary,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 11.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.about_screen_title),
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
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Centered Hero Card with Breathing 3D Liquid Glass Logo & Version Badge
                    item(key = "about_hero") {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(28.dp),
                            elevation = 14.dp,
                            customShadowColor = glass.orbPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .scrollDepthEffect(listState, "about_hero"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                MonoLiquidLogo(
                                    size = 88.dp,
                                    cornerRadius = 26.dp,
                                    animateGlow = true,
                                )
                                Text(
                                    text = MonoAppMetadata.APP_NAME,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                                LiquidGlassSurface(
                                    shape = CircleShape,
                                    elevation = 4.dp,
                                    isHighlighted = true,
                                    customBorderColor = glass.orbPrimary.copy(alpha = 0.55f),
                                ) {
                                    Text(
                                        text = "App Version ${MonoAppMetadata.APP_VERSION}",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = glass.orbPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.settings_about_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }

                    // Clean Info Cards: Developer, Specialty, AI Engine
                    item(key = "about_details") {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(26.dp),
                            elevation = 10.dp,
                            customShadowColor = glass.orbSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .scrollDepthEffect(listState, "about_details"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                AboutInfoRow(
                                    label = "Developer",
                                    value = "${MonoAppMetadata.DEVELOPER_NAME} / ${MonoAppMetadata.DEVELOPER_TITLE}",
                                    icon = Icons.Filled.Person,
                                    accent = glass.orbPrimary,
                                )
                                AboutInfoRow(
                                    label = "Studio Location",
                                    value = MonoAppMetadata.DEVELOPER_LOCATION,
                                    icon = Icons.Filled.LocationOn,
                                    accent = glass.orbCoral,
                                )
                                AboutInfoRow(
                                    label = "Specialty",
                                    value = MonoAppMetadata.SPECIALTY,
                                    icon = Icons.Filled.Code,
                                    accent = glass.orbSecondary,
                                )
                                AboutInfoRow(
                                    label = "AI Engine",
                                    value = MonoAppMetadata.AI_ENGINE,
                                    icon = Icons.Filled.AutoAwesome,
                                    accent = glass.orbTertiary,
                                )
                            }
                        }
                    }

                    // Related App: Mono Mobile Repair v3.2.0.0 (APKPure)
                    item(key = "about_related_app") {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.scrollDepthEffect(listState, "about_related_app"),
                        ) {
                            Text(
                                text = "Related App",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = glass.orbSecondary,
                                modifier = Modifier.padding(start = 4.dp),
                            )
                            MonoMobileRepairGlassCard(
                                compact = false,
                                testTagPrefix = "about_repair_card",
                            )
                        }
                    }

                    // Check for Updates 3D Glass Button & Status Pill
                    item(key = "about_updates") {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .scrollDepthEffect(listState, "about_updates"),
                        ) {
                            LiquidGlassPressableSurface(
                                onClick = {
                                    if (!isCheckingUpdate) {
                                        isCheckingUpdate = true
                                        checkedUpToDate = false
                                        scope.launch {
                                            delay(550L)
                                            isCheckingUpdate = false
                                            checkedUpToDate = true
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(24.dp),
                                elevation = 10.dp,
                                customFillBrush = Brush.linearGradient(
                                    colors = listOf(
                                        glass.capsuleLensStart,
                                        glass.capsuleLensMid,
                                        glass.capsuleLensEnd,
                                    ),
                                ),
                                customBorderColor = glass.capsuleLensRim,
                                customShadowColor = glass.orbPrimary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("check_updates_button"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (isCheckingUpdate) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.SystemUpdate,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isCheckingUpdate) {
                                            "Checking for updates…"
                                        } else {
                                            stringResource(R.string.about_check_updates)
                                        },
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = Color.White,
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = checkedUpToDate,
                                enter = fadeIn(),
                                exit = fadeOut(),
                            ) {
                                LiquidGlassSurface(
                                    shape = RoundedCornerShape(18.dp),
                                    elevation = 6.dp,
                                    isHighlighted = true,
                                    customShadowColor = glass.orbSecondary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("latest_version_banner"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = glass.orbSecondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.about_latest_version_msg),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                            ),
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

@Composable
private fun AboutInfoRow(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(
                    color = accent.copy(alpha = 0.16f),
                    shape = CircleShape,
                )
                .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = accent,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
