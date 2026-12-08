package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = ElectricBlueSoft,
    onPrimaryContainer = Color(0xFF93B4FF),
    secondary = EmeraldGreen,
    onSecondary = Color(0xFF04210E),
    secondaryContainer = EmeraldSoft,
    onSecondaryContainer = EmeraldGreen,
    tertiary = NeonPink,
    onTertiary = Color.White,
    background = StudioObsidian,
    onBackground = TextPrimaryDark,
    surface = StudioPanel,
    onSurface = TextPrimaryDark,
    surfaceVariant = StudioSurface,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = StudioObsidian,
    surfaceContainerLow = StudioPanel,
    surfaceContainer = StudioSurface,
    surfaceContainerHigh = StudioElevated,
    surfaceContainerHighest = StudioHover,
    outline = StudioBorderStrong,
    outlineVariant = StudioBorder,
    error = SignalRed,
    onError = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = ElectricBlueSoft,
    onPrimaryContainer = ElectricBlue,
    secondary = EmeraldGreen,
    onSecondary = Color.White,
    tertiary = NeonPink,
    onTertiary = Color.White,
    background = LightAppBg,
    onBackground = TextPrimaryLight,
    surface = LightPanel,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurface,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = LightAppBg,
    surfaceContainerLow = LightPanel,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightElevated,
    outline = LightBorder,
    error = SignalRed,
    onError = Color.White,
)

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp),
)

@Composable
fun TechnoClipTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = StudioShapes,
        content = content,
    )
}
