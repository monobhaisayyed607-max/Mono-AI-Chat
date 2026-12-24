package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalMonoGlassTokens

object MonoAppMetadata {
    const val APP_NAME = "Mono AI Chat"
    const val APP_VERSION = "v1.2.0.0"
    const val DEVELOPER_NAME = "Mono Sayyed"
    const val DEVELOPER_TITLE = "Developer Mono Sayyed"
    const val DEVELOPER_LOCATION = "Shop No. 17, 1st Floor, Manish Market, Mumbai"
    const val SPECIALTY = "Mobile OS & Smart Android Utility Applications"
    const val AI_ENGINE = "Powered by Gemini AI"
    const val REPAIR_APP_NAME = "Mono Mobile Repair"
    const val REPAIR_APP_VERSION = "v3.2.0.0"
    const val REPAIR_APP_RELEASE_DATE = "2026-12-16"
    const val REPAIR_APP_PLATFORM = "APKPure"
    const val REPAIR_APP_APKPURE_URL = "https://apkpure.com/p/com.monosayyed.mobilerepair"
    const val LAUNCHER_APP_NAME = "Mono Launcher"
    const val LAUNCHER_APP_VERSION = "v1.0.0.1"
    const val LAUNCHER_APP_RELEASE_URL =
        "https://github.com/monobhaisayyed607-max/Mono-Launcher/releases/tag/v1.0.0.0"
    // Swap this single URL whenever a new Mono AI Chat GitHub release tag is published.
    const val UPDATE_DOWNLOAD_URL = LAUNCHER_APP_RELEASE_URL
}

fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse(url),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(
            context,
            context.getString(R.string.update_open_browser_error),
            Toast.LENGTH_SHORT,
        ).show()
    }
}

fun shouldShowMonoMobileRepairCard(text: String): Boolean {
    if (text.isBlank()) return false
    val lower = text.lowercase()
    return "mono mobile repair" in lower ||
        "v3.2.0.0" in lower ||
        ("apkpure" in lower && "mono" in lower) ||
        ("manish market" in lower && "repair" in lower)
}

@Composable
fun MonoMobileRepairGlassCard(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    testTagPrefix: String = "repair_card",
) {
    val context = LocalContext.current
    val view = LocalView.current
    val glass = LocalMonoGlassTokens.current

    val openApkPure: () -> Unit = {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        openExternalUrl(context, MonoAppMetadata.REPAIR_APP_APKPURE_URL)
    }

    LiquidGlassSurface(
        shape = RoundedCornerShape(if (compact) MonoGlassRadii.CompactCard else MonoGlassRadii.Card),
        elevation = 10.dp,
        isHighlighted = true,
        customBorderColor = glass.specularHighlight.copy(alpha = if (glass.isDark) 0.55f else 0.94f),
        customShadowColor = glass.orbSecondary,
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTagPrefix),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 12.dp else 14.dp, vertical = if (compact) 11.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 38.dp else 44.dp)
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(glass.orbSecondary.copy(alpha = 0.42f), Color.Transparent),
                                    center = Offset(size.width / 2f, size.height / 2f),
                                    radius = size.minDimension * 0.78f,
                                ),
                                radius = size.minDimension * 0.78f,
                            )
                        }
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(glass.orbPrimary, glass.orbSecondary, glass.orbTertiary),
                            ),
                            shape = RoundedCornerShape(14.dp),
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.80f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Build,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(if (compact) 19.dp else 22.dp),
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.repair_app_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = "Official Release",
                            tint = glass.orbSecondary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.repair_app_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                        ),
                        color = glass.orbPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!compact) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "By ${MonoAppMetadata.DEVELOPER_TITLE} • ${MonoAppMetadata.DEVELOPER_LOCATION}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            LiquidGlassPressableSurface(
                onClick = openApkPure,
                shape = RoundedCornerShape(MonoGlassRadii.Button),
                elevation = 8.dp,
                customFillBrush = Brush.linearGradient(
                    colors = listOf(
                        glass.capsuleLensStart,
                        glass.capsuleLensMid,
                        glass.capsuleLensEnd,
                    ),
                ),
                customBorderColor = glass.capsuleLensRim,
                customShadowColor = glass.orbSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("${testTagPrefix}_download_button"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.38f),
                                        Color.Transparent,
                                    ),
                                    startY = 0f,
                                    endY = size.height * 0.52f,
                                ),
                                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                            )
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.repair_app_cta),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
fun MonoLauncherGlassCard(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    testTagPrefix: String = "launcher_card",
) {
    val context = LocalContext.current
    val view = LocalView.current
    val glass = LocalMonoGlassTokens.current

    val openGitHubRelease: () -> Unit = {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        openExternalUrl(context, MonoAppMetadata.LAUNCHER_APP_RELEASE_URL)
    }

    LiquidGlassSurface(
        shape = RoundedCornerShape(if (compact) MonoGlassRadii.CompactCard else MonoGlassRadii.Card),
        elevation = 10.dp,
        isHighlighted = true,
        customBorderColor = glass.orbTertiary.copy(alpha = if (glass.isDark) 0.58f else 0.72f),
        customShadowColor = glass.orbTertiary,
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTagPrefix),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 12.dp else 14.dp,
                    vertical = if (compact) 11.dp else 14.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 38.dp else 44.dp)
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(glass.orbTertiary.copy(alpha = 0.45f), Color.Transparent),
                                    center = Offset(size.width / 2f, size.height / 2f),
                                    radius = size.minDimension * 0.80f,
                                ),
                                radius = size.minDimension * 0.80f,
                            )
                        }
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(glass.orbTertiary, glass.orbPrimary, glass.orbSecondary),
                            ),
                            shape = RoundedCornerShape(14.dp),
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.80f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.RocketLaunch,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(if (compact) 19.dp else 22.dp),
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.launcher_app_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = "Official GitHub Release",
                            tint = glass.orbTertiary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Text(
                        text = if (compact) {
                            stringResource(R.string.launcher_app_drawer_subtitle)
                        } else {
                            stringResource(R.string.launcher_app_subtitle)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                        ),
                        color = glass.orbTertiary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!compact) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "By ${MonoAppMetadata.DEVELOPER_TITLE} • GitHub Releases",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            LiquidGlassPressableSurface(
                onClick = openGitHubRelease,
                shape = RoundedCornerShape(MonoGlassRadii.Button),
                elevation = 8.dp,
                customFillBrush = Brush.linearGradient(
                    colors = listOf(
                        glass.orbTertiary,
                        glass.orbPrimary,
                        glass.orbSecondary,
                    ),
                ),
                customBorderColor = glass.capsuleLensRim,
                customShadowColor = glass.orbTertiary,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("${testTagPrefix}_download_button"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.36f),
                                        Color.Transparent,
                                    ),
                                    startY = 0f,
                                    endY = size.height * 0.52f,
                                ),
                                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                            )
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.launcher_app_cta),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White,
                    )
                }
            }
        }
    }
}
