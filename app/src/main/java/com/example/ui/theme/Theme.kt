package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkParijotoColorScheme = darkColorScheme(
    primary = DarkForestPrimary,
    onPrimary = DarkForestOnPrimary,
    primaryContainer = DarkForestContainer,
    onPrimaryContainer = DarkForestOnContainer,
    secondary = DarkMossSecondary,
    onSecondary = DarkMossOnSecondary,
    secondaryContainer = DarkMossContainer,
    onSecondaryContainer = DarkMossOnContainer,
    tertiary = DarkGoldTertiary,
    onTertiary = DarkGoldOnTertiary,
    tertiaryContainer = DarkGoldContainer,
    onTertiaryContainer = DarkGoldOnContainer,
    background = DarkForestBackground,
    onBackground = DarkOnForestSurface,
    surface = DarkForestSurface,
    onSurface = DarkOnForestSurface,
    surfaceVariant = DarkForestSurfaceVariant,
    onSurfaceVariant = DarkOnForestSurfaceVariant,
    outline = ForestOutline,
    outlineVariant = DarkForestSurfaceVariant
)

private val LightParijotoColorScheme = lightColorScheme(
    primary = ForestGreenPrimary,
    onPrimary = ForestGreenOnPrimary,
    primaryContainer = ForestGreenContainer,
    onPrimaryContainer = ForestGreenOnContainer,
    secondary = MossGreenSecondary,
    onSecondary = MossGreenOnSecondary,
    secondaryContainer = MossGreenContainer,
    onSecondaryContainer = MossGreenOnContainer,
    tertiary = SoftGoldTertiary,
    onTertiary = SoftGoldOnTertiary,
    tertiaryContainer = SoftGoldContainer,
    onTertiaryContainer = SoftGoldOnContainer,
    background = NaturalWhiteBackground,
    onBackground = OnNaturalSurface,
    surface = NaturalWhiteSurface,
    onSurface = OnNaturalSurface,
    surfaceVariant = NaturalSurfaceVariant,
    onSurfaceVariant = OnNaturalSurfaceVariant,
    surfaceContainerLow = NaturalSurfaceContainerLow,
    surfaceContainer = NaturalSurfaceContainer,
    surfaceContainerHigh = NaturalSurfaceContainerHigh,
    outline = ForestOutline,
    outlineVariant = ForestOutlineVariant,
    error = ErrorCrimson,
    errorContainer = ErrorCrimsonContainer,
    onErrorContainer = OnErrorCrimsonContainer
)

@Composable
fun ParijotoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Pertahankan identitas hijau hutan, putih natural, dan emas lembut sesuai spesifikasi
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkParijotoColorScheme else LightParijotoColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ParijotoTypography,
        shapes = ParijotoShapes,
        content = content
    )
}
