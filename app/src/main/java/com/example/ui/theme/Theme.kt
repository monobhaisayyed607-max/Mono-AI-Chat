package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class MonoGlassTokens(
    val isDark: Boolean,
    val backdropTop: Color,
    val backdropMid: Color,
    val backdropBottom: Color,
    val auroraSky: Color,
    val auroraCyan: Color,
    val auroraLavender: Color,
    val auroraPeach: Color,
    val auroraPink: Color,
    val glassFillStart: Color,
    val glassFillEnd: Color,
    val dockFillStart: Color,
    val dockFillEnd: Color,
    val glassBorder: Color,
    val glassBorderActive: Color,
    val specularHighlight: Color,
    val lensRimCyan: Color,
    val lensCausticBottom: Color,
    val lensTintDiagonal: Color,
    val innerGlow: Color,
    val ambientShadow: Color,
    val capsuleTrackStart: Color,
    val capsuleTrackEnd: Color,
    val capsuleLensStart: Color,
    val capsuleLensMid: Color,
    val capsuleLensEnd: Color,
    val capsuleLensRim: Color,
    val userBubbleStart: Color,
    val userBubbleEnd: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
    val orbCoral: Color,
    val orbCoreTint: Color,
)

private val LightGlassTokens = MonoGlassTokens(
    isDark = false,
    backdropTop = LightSkyTop,
    backdropMid = LightWhiteMid,
    backdropBottom = LightSkyBottom,
    auroraSky = LightAuroraSky,
    auroraCyan = LightAuroraCyan,
    auroraLavender = LightAuroraLavender,
    auroraPeach = LightAuroraPeach,
    auroraPink = LightAuroraPink,
    glassFillStart = LightGlassFillStart,
    glassFillEnd = LightGlassFillEnd,
    dockFillStart = LightGlassDockStart,
    dockFillEnd = LightGlassDockEnd,
    glassBorder = LightGlassBorder,
    glassBorderActive = LightGlassBorderActive,
    specularHighlight = LightSpecularHighlight,
    lensRimCyan = LightLensRimCyan,
    lensCausticBottom = LightLensCausticBottom,
    lensTintDiagonal = LightLensTintDiagonal,
    innerGlow = LightInnerGlow,
    ambientShadow = LightAmbientShadow,
    capsuleTrackStart = LightCapsuleTrackStart,
    capsuleTrackEnd = LightCapsuleTrackEnd,
    capsuleLensStart = LightCapsuleLensStart,
    capsuleLensMid = LightCapsuleLensMid,
    capsuleLensEnd = LightCapsuleLensEnd,
    capsuleLensRim = LightCapsuleLensRim,
    userBubbleStart = LightUserBubbleStart,
    userBubbleEnd = LightUserBubbleEnd,
    orbPrimary = LightAzurePrimary,
    orbSecondary = LightCyanAccent,
    orbTertiary = LightIndigoTertiary,
    orbCoral = LightCoralAccent,
    orbCoreTint = LightWhiteMid,
)

private val DarkGlassTokens = MonoGlassTokens(
    isDark = true,
    backdropTop = ObsidianBlack,
    backdropMid = MidnightNavyMid,
    backdropBottom = ObsidianBottom,
    auroraSky = DarkAuroraSky,
    auroraCyan = DarkAuroraCyan,
    auroraLavender = DarkAuroraLavender,
    auroraPeach = DarkAuroraPeach,
    auroraPink = DarkAuroraPink,
    glassFillStart = DarkGlassFillStart,
    glassFillEnd = DarkGlassFillEnd,
    dockFillStart = DarkGlassDockStart,
    dockFillEnd = DarkGlassDockEnd,
    glassBorder = DarkGlassBorder,
    glassBorderActive = DarkGlassBorderActive,
    specularHighlight = DarkSpecularHighlight,
    lensRimCyan = DarkLensRimCyan,
    lensCausticBottom = DarkLensCausticBottom,
    lensTintDiagonal = DarkLensTintDiagonal,
    innerGlow = DarkInnerGlow,
    ambientShadow = DarkAmbientShadow,
    capsuleTrackStart = DarkCapsuleTrackStart,
    capsuleTrackEnd = DarkCapsuleTrackEnd,
    capsuleLensStart = DarkCapsuleLensStart,
    capsuleLensMid = DarkCapsuleLensMid,
    capsuleLensEnd = DarkCapsuleLensEnd,
    capsuleLensRim = DarkCapsuleLensRim,
    userBubbleStart = DarkUserBubbleStart,
    userBubbleEnd = DarkUserBubbleEnd,
    orbPrimary = ElectricBlue,
    orbSecondary = NeonCyan,
    orbTertiary = NeonPurple,
    orbCoral = NeonCoral,
    orbCoreTint = CharcoalDeep,
)

val LocalMonoGlassTokens = staticCompositionLocalOf { LightGlassTokens }

private val MonoLightColorScheme = lightColorScheme(
    primary = LightAzurePrimary,
    onPrimary = Color.White,
    primaryContainer = LightAzureDeep,
    onPrimaryContainer = LightInkNavy,
    secondary = LightCyanAccent,
    onSecondary = Color.White,
    secondaryContainer = LightCyanSoftContainer,
    onSecondaryContainer = LightInkNavy,
    tertiary = LightIndigoTertiary,
    onTertiary = Color.White,
    background = LightWhiteMid,
    onBackground = LightInkNavy,
    surface = LightSkyTop,
    onSurface = LightInkNavy,
    surfaceVariant = LightGlassFillStart,
    onSurfaceVariant = LightSlateText,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LightWhiteMid,
    surfaceContainer = LightGlassFillStart,
    surfaceContainerHigh = LightGlassFillEnd,
    surfaceContainerHighest = LightAzureDeep,
    outline = LightGlassBorder,
    outlineVariant = LightMutedSlate,
    error = LightErrorCoral,
    onError = Color.White,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightErrorCoral,
)

private val MonoDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = IceWhite,
    primaryContainer = ElectricBlueDeep,
    onPrimaryContainer = NeonCyanSoft,
    secondary = NeonCyan,
    onSecondary = ObsidianBlack,
    secondaryContainer = NeonCyanDeep,
    onSecondaryContainer = NeonCyanSoft,
    tertiary = NeonPurple,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = IceWhite,
    surface = CharcoalDeep,
    onSurface = IceWhite,
    surfaceVariant = CharcoalCard,
    onSurfaceVariant = SteelText,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = CharcoalDeep,
    surfaceContainer = CharcoalCard,
    surfaceContainerHigh = CharcoalElevated,
    surfaceContainerHighest = CharcoalBorder,
    outline = CharcoalBorder,
    outlineVariant = MutedSlate,
    error = NeonCoralError,
    onError = ObsidianBlack,
    errorContainer = ErrorContainerDark,
    onErrorContainer = NeonCoralError,
)

val MonoShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

@Composable
private fun animatedColor(target: Color): Color {
    val color by animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 360),
        label = "theme_color_transition",
    )
    return color
}

@Composable
fun MonoAiTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val targetScheme = if (darkTheme) MonoDarkColorScheme else MonoLightColorScheme
    val targetGlass = if (darkTheme) DarkGlassTokens else LightGlassTokens

    val animatedScheme = targetScheme.copy(
        primary = animatedColor(targetScheme.primary),
        onPrimary = animatedColor(targetScheme.onPrimary),
        primaryContainer = animatedColor(targetScheme.primaryContainer),
        onPrimaryContainer = animatedColor(targetScheme.onPrimaryContainer),
        secondary = animatedColor(targetScheme.secondary),
        onSecondary = animatedColor(targetScheme.onSecondary),
        secondaryContainer = animatedColor(targetScheme.secondaryContainer),
        onSecondaryContainer = animatedColor(targetScheme.onSecondaryContainer),
        tertiary = animatedColor(targetScheme.tertiary),
        background = animatedColor(targetScheme.background),
        onBackground = animatedColor(targetScheme.onBackground),
        surface = animatedColor(targetScheme.surface),
        onSurface = animatedColor(targetScheme.onSurface),
        surfaceVariant = animatedColor(targetScheme.surfaceVariant),
        onSurfaceVariant = animatedColor(targetScheme.onSurfaceVariant),
        surfaceContainer = animatedColor(targetScheme.surfaceContainer),
        surfaceContainerHigh = animatedColor(targetScheme.surfaceContainerHigh),
        outline = animatedColor(targetScheme.outline),
        error = animatedColor(targetScheme.error),
        errorContainer = animatedColor(targetScheme.errorContainer),
        onErrorContainer = animatedColor(targetScheme.onErrorContainer),
    )

    val animatedGlass = MonoGlassTokens(
        isDark = darkTheme,
        backdropTop = animatedColor(targetGlass.backdropTop),
        backdropMid = animatedColor(targetGlass.backdropMid),
        backdropBottom = animatedColor(targetGlass.backdropBottom),
        auroraSky = animatedColor(targetGlass.auroraSky),
        auroraCyan = animatedColor(targetGlass.auroraCyan),
        auroraLavender = animatedColor(targetGlass.auroraLavender),
        auroraPeach = animatedColor(targetGlass.auroraPeach),
        auroraPink = animatedColor(targetGlass.auroraPink),
        glassFillStart = animatedColor(targetGlass.glassFillStart),
        glassFillEnd = animatedColor(targetGlass.glassFillEnd),
        dockFillStart = animatedColor(targetGlass.dockFillStart),
        dockFillEnd = animatedColor(targetGlass.dockFillEnd),
        glassBorder = animatedColor(targetGlass.glassBorder),
        glassBorderActive = animatedColor(targetGlass.glassBorderActive),
        specularHighlight = animatedColor(targetGlass.specularHighlight),
        lensRimCyan = animatedColor(targetGlass.lensRimCyan),
        lensCausticBottom = animatedColor(targetGlass.lensCausticBottom),
        lensTintDiagonal = animatedColor(targetGlass.lensTintDiagonal),
        innerGlow = animatedColor(targetGlass.innerGlow),
        ambientShadow = animatedColor(targetGlass.ambientShadow),
        capsuleTrackStart = animatedColor(targetGlass.capsuleTrackStart),
        capsuleTrackEnd = animatedColor(targetGlass.capsuleTrackEnd),
        capsuleLensStart = animatedColor(targetGlass.capsuleLensStart),
        capsuleLensMid = animatedColor(targetGlass.capsuleLensMid),
        capsuleLensEnd = animatedColor(targetGlass.capsuleLensEnd),
        capsuleLensRim = animatedColor(targetGlass.capsuleLensRim),
        userBubbleStart = animatedColor(targetGlass.userBubbleStart),
        userBubbleEnd = animatedColor(targetGlass.userBubbleEnd),
        orbPrimary = animatedColor(targetGlass.orbPrimary),
        orbSecondary = animatedColor(targetGlass.orbSecondary),
        orbTertiary = animatedColor(targetGlass.orbTertiary),
        orbCoral = animatedColor(targetGlass.orbCoral),
        orbCoreTint = animatedColor(targetGlass.orbCoreTint),
    )

    CompositionLocalProvider(LocalMonoGlassTokens provides animatedGlass) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = MonoTypography,
            shapes = MonoShapes,
            content = content,
        )
    }
}
