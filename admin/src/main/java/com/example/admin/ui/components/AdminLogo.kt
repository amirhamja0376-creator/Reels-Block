package com.example.admin.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.admin.ui.theme.ElectricBlue
import com.example.admin.ui.theme.ElectricBlueBright
import com.example.admin.ui.theme.MidnightNavy
import com.example.admin.ui.theme.ShieldEmerald

@Composable
fun AdminShieldLogo(
    modifier: Modifier = Modifier,
    size: Dp = 72.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val center = Offset(w / 2f, h / 2f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ShieldEmerald.copy(alpha = 0.28f), Color.Transparent),
                center = center,
                radius = w * 0.56f
            ),
            radius = w * 0.56f,
            center = center
        )

        val shieldPath = Path().apply {
            moveTo(w * 0.5f, h * 0.08f)
            lineTo(w * 0.86f, h * 0.22f)
            cubicTo(w * 0.86f, h * 0.54f, w * 0.72f, h * 0.78f, w * 0.5f, h * 0.92f)
            cubicTo(w * 0.28f, h * 0.78f, w * 0.14f, h * 0.54f, w * 0.14f, h * 0.22f)
            close()
        }

        drawPath(
            path = shieldPath,
            brush = Brush.verticalGradient(colors = listOf(MidnightNavy, Color(0xFF0A1D3D)))
        )
        drawPath(
            path = shieldPath,
            brush = Brush.linearGradient(colors = listOf(ElectricBlueBright, ShieldEmerald)),
            style = Stroke(width = w * 0.055f, join = StrokeJoin.Round)
        )

        val checkPath = Path().apply {
            moveTo(w * 0.34f, h * 0.52f)
            lineTo(w * 0.46f, h * 0.64f)
            lineTo(w * 0.68f, h * 0.38f)
        }
        drawPath(
            path = checkPath,
            brush = Brush.linearGradient(colors = listOf(ElectricBlue, ShieldEmerald)),
            style = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
