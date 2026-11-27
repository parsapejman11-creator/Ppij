package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ParnianDarkColorScheme = darkColorScheme(
    primary = TurquoisePrimary,
    onPrimary = LapisDeep,
    primaryContainer = Color(0xFF113C42),
    onPrimaryContainer = TurquoiseLight,
    secondary = ChampagneGold,
    onSecondary = LapisDeep,
    secondaryContainer = ChampagneGoldMuted,
    onSecondaryContainer = ChampagneGold,
    tertiary = TurquoiseLight,
    onTertiary = LapisDeep,
    background = LapisDeep,
    onBackground = OnDarkPrimary,
    surface = LapisSurface,
    onSurface = OnDarkPrimary,
    surfaceVariant = LapisSurfaceHigh,
    onSurfaceVariant = OnDarkSecondary,
    outline = BorderDark,
    outlineVariant = Color(0xFF1F2E4A),
    error = ErrorCoral,
    onError = Color.White
)

private val ParnianLightColorScheme = lightColorScheme(
    primary = TurquoiseDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF0A4742),
    secondary = Color(0xFFB4832C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF5B3F0B),
    tertiary = Color(0xFF1D4ED8),
    onTertiary = Color.White,
    background = WarmIvory,
    onBackground = InkDark,
    surface = WarmCardLight,
    onSurface = InkDark,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = BorderLight,
    outlineVariant = Color(0xFFE6E0D4),
    error = ErrorCoral,
    onError = Color.White
)

val ParnianShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ParnianKeyboardAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ParnianDarkColorScheme else ParnianLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = ParnianShapes,
        content = content
    )
}
