package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.ReelsBlockLogo
import com.example.ui.theme.LocalBrandColors
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    val brand = LocalBrandColors.current

    val logoScale = remember { Animatable(0.55f) }
    val logoAlpha = remember { Animatable(0f) }
    val glowAlpha = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(24f) }
    val brandAlpha = remember { Animatable(0f) }
    val loaderAlpha = remember { Animatable(0f) }
    val loaderProgress = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_ring")
    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_rotation"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    LaunchedEffect(Unit) {
        // Phase 1: Logo scale-up & circular blue glow
        launch {
            logoAlpha.animateTo(1f, tween(450))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = 260f)
            )
        }
        launch {
            delay(150)
            glowAlpha.animateTo(1f, tween(600))
        }

        // Phase 2: "REELS BLOCK" fade-in
        delay(500)
        launch {
            titleAlpha.animateTo(1f, tween(500))
        }
        launch {
            titleOffsetY.animateTo(0f, tween(500, easing = FastOutSlowInEasing))
        }

        // Phase 3: "Created by Hamja Edu"
        delay(350)
        launch {
            brandAlpha.animateTo(1f, tween(450))
        }

        // Phase 4: Subtle loading indicator
        delay(250)
        launch {
            loaderAlpha.animateTo(1f, tween(300))
        }
        loaderProgress.animateTo(1f, tween(1150, easing = FastOutSlowInEasing))

        delay(180)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        brand.splashBackgroundTop,
                        brand.splashBackgroundBottom,
                        brand.splashBackgroundTop
                    )
                )
            )
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(196.dp)
            ) {
                // Blue glowing circular effect + orbital arc
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(glowAlpha.value)
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val glowRadius = (size.minDimension / 2f) * pulseScale

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                brand.electricGlow.copy(alpha = 0.36f),
                                brand.electricDeep.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = glowRadius
                        ),
                        radius = glowRadius,
                        center = center
                    )

                    val ringRadius = size.minDimension * 0.39f
                    drawCircle(
                        color = brand.electricGlow.copy(alpha = 0.18f),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )

                    rotate(degrees = ringRotation, pivot = center) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    brand.electricGlow,
                                    Color.Transparent
                                ),
                                center = center
                            ),
                            startAngle = 0f,
                            sweepAngle = 140f,
                            useCenter = false,
                            topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                            size = androidx.compose.ui.geometry.Size(ringRadius * 2f, ringRadius * 2f),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                ReelsBlockLogo(
                    size = 112.dp,
                    glowAlpha = 0.3f,
                    modifier = Modifier
                        .scale(logoScale.value)
                        .alpha(logoAlpha.value)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "REELS BLOCK",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.5.sp
                ),
                color = SlateWhite,
                modifier = Modifier
                    .alpha(titleAlpha.value)
                    .graphicsLayer { translationY = titleOffsetY.value }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.brand_created_by),
                style = MaterialTheme.typography.titleMedium.copy(
                    letterSpacing = 0.6.sp
                ),
                color = brand.electricGlow,
                modifier = Modifier.alpha(brandAlpha.value)
            )

            Spacer(modifier = Modifier.height(44.dp))

            // Subtle electric-blue progress track
            Box(
                modifier = Modifier
                    .width(148.dp)
                    .height(4.dp)
                    .alpha(loaderAlpha.value)
                    .clip(RoundedCornerShape(99.dp))
                    .background(SlateMuted.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = loaderProgress.value.coerceIn(0.05f, 1f))
                        .height(4.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(brand.electricDeep, brand.electricGlow)
                            )
                        )
                )
            }
        }
    }
}
