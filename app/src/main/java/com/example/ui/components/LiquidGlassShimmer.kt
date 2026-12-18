package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalMonoGlassTokens

fun Modifier.liquidGlassShimmer(
    shape: Shape = RoundedCornerShape(14.dp),
): Modifier = composed {
    val glass = LocalMonoGlassTokens.current
    val transition = rememberInfiniteTransition(label = "liquid_shimmer")
    val progress by transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_sweep",
    )

    val base = if (glass.isDark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        glass.orbPrimary.copy(alpha = 0.08f)
    }
    val highlight = if (glass.isDark) {
        glass.specularHighlight.copy(alpha = 0.24f)
    } else {
        Color.White.copy(alpha = 0.85f)
    }

    val brush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(x = progress * 650f - 220f, y = 0f),
        end = Offset(x = progress * 650f + 220f, y = 180f),
    )

    this
        .clip(shape)
        .background(brush)
}

@Composable
fun LibraryShimmerSkeleton(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Section 1: Documents shimmer
        Box(
            modifier = Modifier
                .width(120.dp)
                .height(20.dp)
                .liquidGlassShimmer(RoundedCornerShape(10.dp)),
        )
        repeat(2) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(22.dp),
                elevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .liquidGlassShimmer(CircleShape),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height(16.dp)
                                .liquidGlassShimmer(RoundedCornerShape(8.dp)),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.90f)
                                .height(12.dp)
                                .liquidGlassShimmer(RoundedCornerShape(6.dp)),
                        )
                    }
                }
            }
        }

        // Section 2: Brand Styles shimmer
        Box(
            modifier = Modifier
                .width(136.dp)
                .height(20.dp)
                .liquidGlassShimmer(RoundedCornerShape(10.dp)),
        )
        LiquidGlassSurface(
            shape = RoundedCornerShape(22.dp),
            elevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(18.dp)
                        .liquidGlassShimmer(RoundedCornerShape(8.dp)),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .liquidGlassShimmer(RoundedCornerShape(14.dp)),
                )
            }
        }

        // Section 3: Media 3-column grid shimmer
        Box(
            modifier = Modifier
                .width(96.dp)
                .height(20.dp)
                .liquidGlassShimmer(RoundedCornerShape(10.dp)),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            repeat(3) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    elevation = 6.dp,
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .liquidGlassShimmer(RoundedCornerShape(18.dp)),
                    )
                }
            }
        }
    }
}
