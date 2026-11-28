package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalBrandColors

/**
 * Custom vector-drawn Reels Block shield logo featuring:
 * - Modern electric-blue gradient shield
 * - Reels clapperboard + play icon inside
 * - Crimson prohibition blocking badge
 */
@Composable
fun ReelsBlockLogo(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    glowAlpha: Float = 0.45f
) {
    val brand = LocalBrandColors.current
    val logoDescription = stringResource(R.string.cd_app_logo)

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = logoDescription },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f

            // Ambient electric blue radial glow
            if (glowAlpha > 0f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            brand.electricGlow.copy(alpha = glowAlpha),
                            brand.electricDeep.copy(alpha = glowAlpha * 0.4f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = w * 0.56f
                    ),
                    radius = w * 0.56f,
                    center = Offset(cx, cy)
                )
            }

            // Outer shield silhouette
            val outerShield = Path().apply {
                moveTo(cx, h * 0.10f)
                lineTo(w * 0.86f, h * 0.23f)
                quadraticTo(w * 0.90f, h * 0.245f, w * 0.90f, h * 0.29f)
                lineTo(w * 0.90f, h * 0.49f)
                cubicTo(w * 0.90f, h * 0.70f, w * 0.72f, h * 0.84f, cx, h * 0.92f)
                cubicTo(w * 0.28f, h * 0.84f, w * 0.10f, h * 0.70f, w * 0.10f, h * 0.49f)
                lineTo(w * 0.10f, h * 0.29f)
                quadraticTo(w * 0.10f, h * 0.245f, w * 0.14f, h * 0.23f)
                close()
            }

            drawPath(
                path = outerShield,
                brush = Brush.linearGradient(
                    colors = listOf(brand.electricGlow, Color(0xFF0088FF), brand.electricDeep),
                    start = Offset(w * 0.12f, h * 0.10f),
                    end = Offset(w * 0.88f, h * 0.92f)
                )
            )

            // Inner dark navy shield body
            val innerShield = Path().apply {
                moveTo(cx, h * 0.165f)
                lineTo(w * 0.80f, h * 0.275f)
                quadraticTo(w * 0.83f, h * 0.285f, w * 0.83f, h * 0.315f)
                lineTo(w * 0.83f, h * 0.485f)
                cubicTo(w * 0.83f, h * 0.66f, w * 0.675f, h * 0.785f, cx, h * 0.85f)
                cubicTo(w * 0.325f, h * 0.785f, w * 0.17f, h * 0.66f, w * 0.17f, h * 0.485f)
                lineTo(w * 0.17f, h * 0.315f)
                quadraticTo(w * 0.17f, h * 0.285f, w * 0.20f, h * 0.275f)
                close()
            }

            drawPath(
                path = innerShield,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0C1B3A), Color(0xFF040B1A)),
                    startY = h * 0.16f,
                    endY = h * 0.85f
                )
            )

            // Reels clapperboard top strip
            val reelLeft = w * 0.285f
            val reelWidth = w * 0.43f
            val clapTop = h * 0.31f
            val clapHeight = h * 0.085f
            drawRoundRect(
                color = Color(0xFFF8FAFC),
                topLeft = Offset(reelLeft, clapTop),
                size = Size(reelWidth, clapHeight),
                cornerRadius = CornerRadius(w * 0.035f, w * 0.035f)
            )

            // Clapper diagonal stripes
            val stripeStarts = listOf(0.36f, 0.49f, 0.62f)
            stripeStarts.forEach { startRatio ->
                val stripe = Path().apply {
                    moveTo(w * startRatio, clapTop)
                    lineTo(w * (startRatio + 0.05f), clapTop)
                    lineTo(w * (startRatio + 0.015f), clapTop + clapHeight)
                    lineTo(w * (startRatio - 0.035f), clapTop + clapHeight)
                    close()
                }
                drawPath(path = stripe, color = Color(0xFF0A1732))
            }

            // Reels main frame
            val bodyTop = h * 0.415f
            val bodyHeight = h * 0.275f
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(reelLeft, bodyTop),
                size = Size(reelWidth, bodyHeight),
                cornerRadius = CornerRadius(w * 0.055f, w * 0.055f)
            )

            // Play triangle inside Reels frame
            val playPath = Path().apply {
                moveTo(w * 0.45f, h * 0.475f)
                lineTo(w * 0.59f, h * 0.552f)
                lineTo(w * 0.45f, h * 0.630f)
                close()
            }
            drawPath(path = playPath, color = Color(0xFF09152E))

            // Prohibition blocking badge (bottom right of Reels icon)
            val badgeCenter = Offset(w * 0.695f, h * 0.645f)
            val badgeRadius = w * 0.128f

            // Navy cutout halo
            drawCircle(
                color = Color(0xFF071126),
                radius = badgeRadius * 1.28f,
                center = badgeCenter
            )

            // Crimson prohibition circle
            val strokeW = w * 0.044f
            drawCircle(
                color = brand.blockBadge,
                radius = badgeRadius,
                center = badgeCenter,
                style = Stroke(width = strokeW)
            )

            // Diagonal slash
            val slashOffset = badgeRadius * 0.68f
            drawLine(
                color = brand.blockBadge,
                start = Offset(badgeCenter.x - slashOffset, badgeCenter.y - slashOffset),
                end = Offset(badgeCenter.x + slashOffset, badgeCenter.y + slashOffset),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }
}
