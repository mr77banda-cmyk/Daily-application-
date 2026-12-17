package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val YomiDarkScheme = darkColorScheme(
    primary = RoyalPurpleBright,
    onPrimary = Color.White,
    primaryContainer = RoyalPurpleContainerDark,
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = SapphireBright,
    onSecondary = Color(0xFF0A192F),
    secondaryContainer = SapphireContainerDark,
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = GoldBright,
    onTertiary = Color(0xFF231300),
    tertiaryContainer = GoldContainerDark,
    onTertiaryContainer = GoldSoft,
    background = DarkBackground,
    onBackground = TextOnDark,
    surface = DarkSurface,
    onSurface = TextOnDark,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextMutedOnDark,
    outline = DarkOutline,
    error = CrimsonError,
    onError = Color.White
)

private val YomiLightScheme = lightColorScheme(
    primary = RoyalPurple,
    onPrimary = Color.White,
    primaryContainer = RoyalPurpleContainerLight,
    onPrimaryContainer = RoyalPurpleDeep,
    secondary = SapphireBlue,
    onSecondary = Color.White,
    secondaryContainer = SapphireContainerLight,
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = MetallicGold,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    background = LightBackground,
    onBackground = TextOnLight,
    surface = LightSurface,
    onSurface = TextOnLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextMutedOnLight,
    outline = LightOutline,
    error = CrimsonError,
    onError = Color.White
)

val YomiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun YomiTheme(
    themeMode: String = "SYSTEM",
    isArabic: Boolean = true,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) YomiDarkScheme else YomiLightScheme
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = yomiTypography(isArabic),
            shapes = YomiShapes,
            content = content
        )
    }
}
