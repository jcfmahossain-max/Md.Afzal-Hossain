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

private val LightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = CobaltTint,
    onPrimaryContainer = CobaltDark,
    secondary = EmeraldPrimary,
    onSecondary = Color.White,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldPrimary,
    tertiary = AmberAccent,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberAccent,
    error = DangerText,
    onError = Color.White,
    errorContainer = DangerContainer,
    onErrorContainer = DangerText,
    background = SurfaceCanvas,
    onBackground = InkDark,
    surface = SurfaceCard,
    onSurface = InkDark,
    surfaceVariant = SurfaceAltRow,
    onSurfaceVariant = CobaltMutedText,
    outline = CobaltBorder,
    outlineVariant = DividerLight,
    surfaceContainerLowest = SurfaceCard,
    surfaceContainerLow = SurfaceAltRow,
    surfaceContainer = SurfaceTotalRow,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = Color(0xFF1F3585),
    onPrimaryContainer = Color(0xFFDEE6FF),
    secondary = DarkSecondary,
    onSecondary = Color(0xFF003824),
    secondaryContainer = Color(0xFF114734),
    onSecondaryContainer = Color(0xFFB3F2D6),
    tertiary = Color(0xFFFFC166),
    onTertiary = Color(0xFF472A00),
    tertiaryContainer = Color(0xFF5D3A05),
    onTertiaryContainer = Color(0xFFFFDEA8),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF5A1818),
    onErrorContainer = Color(0xFFFFDAD6),
    background = DarkCanvas,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkSubtext,
    outline = DarkBorder,
    outlineVariant = Color(0xFF212E4F),
    surfaceContainerLowest = DarkCanvas,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceHigh,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun SksLalpurTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
