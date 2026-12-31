package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ColcoreDarkColorScheme = darkColorScheme(
    primary = CyanPulse,
    onPrimary = Color(0xFF042029),
    primaryContainer = CyanContainer,
    onPrimaryContainer = OnCyanContainer,
    secondary = IndigoBeam,
    onSecondary = Color(0xFF131538),
    secondaryContainer = IndigoContainer,
    onSecondaryContainer = OnIndigoContainer,
    tertiary = EmeraldSpark,
    onTertiary = Color(0xFF032318),
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = ObsidianVoid,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardHigh,
    surfaceContainerHighest = Color(0xFF25324A),
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    error = RoseCritical,
    onError = Color(0xFF3A0913),
    errorContainer = RoseContainer,
    onErrorContainer = Color(0xFFFECDD3)
)

private val ColcoreLightColorScheme = lightColorScheme(
    primary = CyanDeep,
    onPrimary = Color.White,
    primaryContainer = LightCyanContainer,
    onPrimaryContainer = LightOnCyanContainer,
    secondary = IndigoDeep,
    onSecondary = Color.White,
    secondaryContainer = LightIndigoContainer,
    onSecondaryContainer = LightOnIndigoContainer,
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    tertiaryContainer = LightEmeraldContainer,
    onTertiaryContainer = Color(0xFF064E3B),
    background = CloudVoid,
    onBackground = TextPrimaryLight,
    surface = CloudSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = CloudCardHigh,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = CloudSurface,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = CloudCardHigh,
    surfaceContainerHigh = Color(0xFFE2E8F0),
    surfaceContainerHighest = Color(0xFFD6DEE8),
    outline = CloudOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = LightRoseContainer,
    onErrorContainer = Color(0xFF881337)
)

private val ColcoreShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ColcoreTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ColcoreDarkColorScheme else ColcoreLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ColcoreTypography,
        shapes = ColcoreShapes,
        content = content
    )
}
