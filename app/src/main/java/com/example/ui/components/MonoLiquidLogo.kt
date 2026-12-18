package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalMonoGlassTokens
import kotlin.math.PI
import kotlin.math.sin

/**
 * Official 3D frosted Liquid Glass Mono AI Chat logo with breathing outer aurora halo,
 * subtle specular shimmer sweep, and crisp 1dp glass rim.
 */
@Composable
fun MonoLiquidLogo(
    size: Dp = 36.dp,
    cornerRadius: Dp = 12.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    animateGlow: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current
    val infiniteTransition = rememberInfiniteTransition(label = "mono_logo_breath")

    val breathPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4_200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "logo_breath_phase",
    )

    val shimmerShift by infiniteTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3_600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "logo_shimmer_shift",
    )

    val breathFactor = if (animateGlow) 0.5f + 0.5f * sin(breathPhase) else 0.5f
    val glowAlpha = 0.28f + breathFactor * 0.20f

    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glass.orbSecondary.copy(alpha = glowAlpha),
                            glass.orbTertiary.copy(alpha = glowAlpha * 0.6f),
                            Color.Transparent,
                        ),
                        center = Offset(this.size.width / 2f, this.size.height / 2f),
                        radius = this.size.maxDimension * (0.76f + breathFactor * 0.12f),
                    ),
                    radius = this.size.maxDimension * 0.85f,
                )
            }
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = glass.orbPrimary.copy(alpha = 0.45f),
                spotColor = glass.orbTertiary.copy(alpha = 0.55f),
            )
            .clip(shape)
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.80f),
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.mono_official_header_logo),
            contentDescription = stringResource(id = R.string.app_name),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        if (animateGlow) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.16f),
                            Color.Transparent,
                        ),
                        start = Offset(w * (shimmerShift - 0.35f), 0f),
                        end = Offset(w * (shimmerShift + 0.15f), h),
                    ),
                )
            }
        }
    }
}

