package com.example.admin.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.admin.R

val AbyssBlack = Color(0xFF030712)
val DeepNavy = Color(0xFF070E1D)
val MidnightNavy = Color(0xFF0C1730)
val NavyCard = Color(0xFF111F3D)
val NavyCardElevated = Color(0xFF172952)
val NavyBorder = Color(0xFF1F3566)

val ElectricBlue = Color(0xFF2997FF)
val ElectricBlueBright = Color(0xFF38BDF8)
val ElectricBlueDeep = Color(0xFF1D4ED8)
val ElectricBlueContainer = Color(0xFF0C2E63)

val ShieldEmerald = Color(0xFF10B981)
val ShieldEmeraldContainer = Color(0xFF064E3B)
val BlockCrimson = Color(0xFFFF4D5A)
val BlockCrimsonContainer = Color(0xFF4C0D16)
val AlertAmber = Color(0xFFF59E0B)
val AlertAmberContainer = Color(0xFF452406)
val SlateWhite = Color(0xFFF8FAFC)
val SlateMuted = Color(0xFF94A3B8)

@Immutable
data class AdminBrandColors(
    val electricGlow: Color,
    val electricDeep: Color,
    val shieldActive: Color,
    val shieldActiveContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val blockBadge: Color,
    val blockBadgeContainer: Color,
    val splashTop: Color,
    val splashBottom: Color
)

val LocalBrandColors = staticCompositionLocalOf {
    AdminBrandColors(
        electricGlow = ElectricBlueBright,
        electricDeep = ElectricBlueDeep,
        shieldActive = ShieldEmerald,
        shieldActiveContainer = ShieldEmeraldContainer,
        warning = AlertAmber,
        warningContainer = AlertAmberContainer,
        blockBadge = BlockCrimson,
        blockBadgeContainer = BlockCrimsonContainer,
        splashTop = AbyssBlack,
        splashBottom = MidnightNavy
    )
}

private val AdminDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = AbyssBlack,
    primaryContainer = ElectricBlueContainer,
    onPrimaryContainer = SlateWhite,
    secondary = ShieldEmerald,
    onSecondary = AbyssBlack,
    secondaryContainer = ShieldEmeraldContainer,
    onSecondaryContainer = SlateWhite,
    background = AbyssBlack,
    onBackground = SlateWhite,
    surface = DeepNavy,
    onSurface = SlateWhite,
    surfaceVariant = NavyCard,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = AbyssBlack,
    surfaceContainerLow = DeepNavy,
    surfaceContainer = MidnightNavy,
    surfaceContainerHigh = NavyCard,
    surfaceContainerHighest = NavyCardElevated,
    outline = NavyBorder,
    outlineVariant = Color(0xFF152445),
    error = BlockCrimson,
    onError = SlateWhite,
    errorContainer = BlockCrimsonContainer,
    onErrorContainer = SlateWhite
)

private val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

private val PlusJakarta = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

private val AdminTypography = Typography(
    displayMedium = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontFamily = PlusJakarta, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = PlusJakarta, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = PlusJakarta, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = PlusJakarta, fontWeight = FontWeight.Normal, fontSize = 13.5.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = PlusJakarta, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = PlusJakarta, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = PlusJakarta, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = PlusJakarta, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
)

private val AdminShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun ReelsBlockAdminTheme(content: @Composable () -> Unit) {
    val brandColors = AdminBrandColors(
        electricGlow = ElectricBlueBright,
        electricDeep = ElectricBlueDeep,
        shieldActive = ShieldEmerald,
        shieldActiveContainer = ShieldEmeraldContainer,
        warning = AlertAmber,
        warningContainer = AlertAmberContainer,
        blockBadge = BlockCrimson,
        blockBadgeContainer = BlockCrimsonContainer,
        splashTop = AbyssBlack,
        splashBottom = MidnightNavy
    )
    CompositionLocalProvider(LocalBrandColors provides brandColors) {
        MaterialTheme(
            colorScheme = AdminDarkColorScheme,
            typography = AdminTypography,
            shapes = AdminShapes,
            content = content
        )
    }
}
