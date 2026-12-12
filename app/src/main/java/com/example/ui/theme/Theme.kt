package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AsyaDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = StudioVoid,
    primaryContainer = ElectricCyanContainer,
    onPrimaryContainer = ElectricCyan,
    secondary = VividMagenta,
    onSecondary = StudioTextPrimary,
    secondaryContainer = VividMagentaContainer,
    onSecondaryContainer = VividMagenta,
    tertiary = AmberGold,
    onTertiary = StudioVoid,
    tertiaryContainer = AmberGoldContainer,
    onTertiaryContainer = AmberGold,
    background = StudioBackground,
    onBackground = StudioTextPrimary,
    surface = StudioSurface,
    onSurface = StudioTextPrimary,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = StudioTextSecondary,
    surfaceContainerLowest = StudioVoid,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceElevated,
    surfaceContainerHigh = StudioSurfaceBright,
    surfaceContainerHighest = StudioOutline,
    outline = StudioOutline,
    outlineVariant = StudioOutlineSubtle,
    error = ErrorRed,
    onError = StudioTextPrimary,
    errorContainer = ErrorContainerDark,
    onErrorContainer = ErrorRed
)

val AsyaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AsyaStudioTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AsyaDarkColorScheme,
        typography = AsyaTypography,
        shapes = AsyaShapes,
        content = content
    )
}
