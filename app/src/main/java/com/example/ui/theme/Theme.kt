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
import com.example.model.ThemeMode

private val StudioDarkColorScheme = darkColorScheme(
    primary = EmeraldAccent,
    onPrimary = Color(0xFF04261B),
    primaryContainer = Color(0xFF0A3829),
    onPrimaryContainer = EmeraldAccent,
    secondary = CoralPrimary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF3E181B),
    onSecondaryContainer = Color(0xFFFFB4B6),
    tertiary = SkyBlueAction,
    onTertiary = Color.White,
    background = StudioObsidian,
    onBackground = TextPrimaryDark,
    surface = StudioSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = StudioSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    outline = StudioOutline,
    surfaceContainerHigh = StudioSurfaceElevated
)

private val StudioLightColorScheme = lightColorScheme(
    primary = Color(0xFF00A876),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD0F8E8),
    onPrimaryContainer = Color(0xFF003825),
    secondary = CoralPrimary,
    onSecondary = Color.White,
    tertiary = SkyBlueAction,
    onTertiary = Color.White,
    background = LightBg,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    outline = Color(0xFFCBD4E4),
    surfaceContainerHigh = Color(0xFFF0F4FA)
)

val StudioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RenderStudioTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (isDark) StudioDarkColorScheme else StudioLightColorScheme,
        typography = AppTypography,
        shapes = StudioShapes,
        content = content
    )
}
