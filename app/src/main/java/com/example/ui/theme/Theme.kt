package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LeleSocColorScheme = darkColorScheme(
    primary = CyberCyan,
    onPrimary = SocBackground,
    primaryContainer = CyberCyanContainer,
    onPrimaryContainer = CyberCyan,
    secondary = LeleRed,
    onSecondary = Color.White,
    secondaryContainer = LeleRedContainer,
    onSecondaryContainer = Color(0xFFFFB4B8),
    tertiary = SafeEmerald,
    onTertiary = SocBackground,
    tertiaryContainer = SafeEmeraldContainer,
    onTertiaryContainer = SafeEmerald,
    background = SocBackground,
    onBackground = SocTextPrimary,
    surface = SocSurface,
    onSurface = SocTextPrimary,
    surfaceVariant = SocSurfaceElevated,
    onSurfaceVariant = SocTextSecondary,
    surfaceContainerLowest = SocBackground,
    surfaceContainerLow = SocSurface,
    surfaceContainer = SocSurfaceElevated,
    surfaceContainerHigh = SocSurfaceHigh,
    outline = SocBorder,
    outlineVariant = Color(0xFF1A243B),
    error = LeleRed,
    onError = Color.White,
    errorContainer = LeleRedContainer,
    onErrorContainer = Color(0xFFFFB4B8)
)

private val SocShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SiberPolisTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LeleSocColorScheme,
        typography = Typography,
        shapes = SocShapes,
        content = content
    )
}
