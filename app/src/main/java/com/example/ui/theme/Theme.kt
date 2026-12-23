package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BrightGuideLightScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = TealOnPrimary,
    primaryContainer = TealContainer,
    onPrimaryContainer = TealOnContainer,
    secondary = TerracottaSecondary,
    onSecondary = TerracottaOnSecondary,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = TerracottaOnContainer,
    tertiary = SageTertiary,
    onTertiary = SageOnTertiary,
    tertiaryContainer = SageContainer,
    onTertiaryContainer = SageOnContainer,
    background = IvoryBackground,
    onBackground = CharcoalOnSurface,
    surface = IvorySurface,
    onSurface = CharcoalOnSurface,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = MutedOnSurfaceVariant,
    surfaceContainerLowest = WarmCardSurface,
    surfaceContainerLow = WarmCardLow,
    surfaceContainer = WarmCardLow,
    surfaceContainerHigh = WarmCardHigh,
    surfaceContainerHighest = IvorySurfaceVariant,
    outline = SoftOutline,
    outlineVariant = SoftOutlineVariant,
    error = StatusExceeded,
    errorContainer = StatusExceededContainer,
    onErrorContainer = StatusExceeded
)

private val BrightGuideDarkScheme = darkColorScheme(
    primary = DarkTealPrimary,
    onPrimary = DarkTealOnPrimary,
    primaryContainer = DarkTealContainer,
    onPrimaryContainer = DarkTealOnContainer,
    secondary = DarkTerracotta,
    onSecondary = DarkTerracottaOn,
    secondaryContainer = DarkTerracottaContainer,
    onSecondaryContainer = DarkTerracotta,
    tertiary = DarkSage,
    onTertiary = SageOnContainer,
    tertiaryContainer = DarkSageContainer,
    onTertiaryContainer = DarkSage,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurfaceLow,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceHigh,
    outline = DarkOnSurfaceVariant,
    outlineVariant = DarkSurfaceHigh,
    error = DarkTerracotta,
    errorContainer = DarkTerracottaContainer
)

private val BrightGuideShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BrightGuideTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BrightGuideDarkScheme else BrightGuideLightScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = BrightGuideTypography,
        shapes = BrightGuideShapes,
        content = content
    )
}
