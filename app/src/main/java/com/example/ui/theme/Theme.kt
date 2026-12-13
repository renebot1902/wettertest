package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.model.WeatherAtmosphere

private val AtmosphericColorScheme = darkColorScheme(
    primary = SkyCyan,
    onPrimary = SkyObsidian,
    primaryContainer = GlassCardElevated,
    onPrimaryContainer = FrostWhite,
    secondary = SunAmber,
    onSecondary = SkyObsidian,
    secondaryContainer = GlassCardSurface,
    onSecondaryContainer = FrostWhite,
    tertiary = RainAqua,
    onTertiary = SkyObsidian,
    background = SkyObsidian,
    onBackground = FrostWhite,
    surface = SkyDeepNavy,
    onSurface = FrostWhite,
    surfaceVariant = GlassCardSurface,
    onSurfaceVariant = MistSilver,
    outline = GlassBorder,
    error = WarmCoral,
    onError = SkyObsidian
)

val LocalAtmosphereColors = staticCompositionLocalOf {
    atmosphereColorsFor(WeatherAtmosphere.SUNNY)
}

@Composable
fun WetterBlickTheme(
    atmosphere: WeatherAtmosphere = WeatherAtmosphere.SUNNY,
    content: @Composable () -> Unit
) {
    val atmospherePalette = atmosphereColorsFor(atmosphere)
    val scheme = AtmosphericColorScheme.copy(
        primary = atmospherePalette.accentPrimary,
        secondary = atmospherePalette.accentSecondary,
        background = atmospherePalette.backgroundBottom,
        surface = atmospherePalette.backgroundMid
    )

    CompositionLocalProvider(LocalAtmosphereColors provides atmospherePalette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography,
            content = content
        )
    }
}
