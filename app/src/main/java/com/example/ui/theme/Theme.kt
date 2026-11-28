package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class ReelsBlockBrandColors(
    val electricGlow: Color,
    val electricDeep: Color,
    val shieldActive: Color,
    val shieldActiveContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val blockBadge: Color,
    val blockBadgeContainer: Color,
    val cardBorder: Color,
    val heroGradientTop: Color,
    val heroGradientBottom: Color,
    val splashBackgroundTop: Color,
    val splashBackgroundBottom: Color
)

val LocalBrandColors = staticCompositionLocalOf {
    ReelsBlockBrandColors(
        electricGlow = ElectricBlueBright,
        electricDeep = ElectricBlueDeep,
        shieldActive = ShieldEmerald,
        shieldActiveContainer = ShieldEmeraldContainer,
        warning = AlertAmber,
        warningContainer = AlertAmberContainer,
        blockBadge = BlockCrimson,
        blockBadgeContainer = BlockCrimsonContainer,
        cardBorder = NavyBorder,
        heroGradientTop = NavyCardElevated,
        heroGradientBottom = DeepNavy,
        splashBackgroundTop = AbyssBlack,
        splashBackgroundBottom = MidnightNavy
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = AbyssBlack,
    primaryContainer = ElectricBlueContainer,
    onPrimaryContainer = SlateWhite,
    secondary = ElectricBlueBright,
    onSecondary = AbyssBlack,
    secondaryContainer = NavyCardElevated,
    onSecondaryContainer = SlateWhite,
    tertiary = ShieldEmerald,
    onTertiary = AbyssBlack,
    tertiaryContainer = ShieldEmeraldContainer,
    onTertiaryContainer = SlateWhite,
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

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightTextPrimary,
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightTextPrimary,
    tertiary = ShieldEmerald,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceElevated,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = Color(0xFFDCE7F7),
    outline = LightBorder,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkBrandColors = ReelsBlockBrandColors(
    electricGlow = ElectricBlueBright,
    electricDeep = ElectricBlueDeep,
    shieldActive = ShieldEmerald,
    shieldActiveContainer = ShieldEmeraldContainer,
    warning = AlertAmber,
    warningContainer = AlertAmberContainer,
    blockBadge = BlockCrimson,
    blockBadgeContainer = BlockCrimsonContainer,
    cardBorder = NavyBorder,
    heroGradientTop = NavyCardElevated,
    heroGradientBottom = DeepNavy,
    splashBackgroundTop = AbyssBlack,
    splashBackgroundBottom = MidnightNavy
)

private val LightBrandColors = ReelsBlockBrandColors(
    electricGlow = LightPrimary,
    electricDeep = ElectricBlueDeep,
    shieldActive = Color(0xFF059669),
    shieldActiveContainer = Color(0xFFD1FAE5),
    warning = Color(0xFFD97706),
    warningContainer = Color(0xFFFEF3C7),
    blockBadge = Color(0xFFE11D48),
    blockBadgeContainer = Color(0xFFFFE4E6),
    cardBorder = LightBorder,
    heroGradientTop = Color(0xFF0A1B3D),
    heroGradientBottom = Color(0xFF040B1A),
    splashBackgroundTop = AbyssBlack,
    splashBackgroundBottom = MidnightNavy
)

val ReelsBlockShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

@Composable
fun ReelsBlockTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme
    val brandColors = if (useDarkTheme) DarkBrandColors else LightBrandColors

    CompositionLocalProvider(LocalBrandColors provides brandColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = ReelsBlockShapes,
            content = content
        )
    }
}
