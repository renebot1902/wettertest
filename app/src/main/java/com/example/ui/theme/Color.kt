package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.data.model.WeatherAtmosphere

// Base atmospheric dark-sky palette
val SkyObsidian = Color(0xFF070F1D)
val SkyDeepNavy = Color(0xFF0C172B)
val GlassCardSurface = Color(0xCC13223B)
val GlassCardElevated = Color(0xE0182B49)
val GlassBorder = Color(0x33FFFFFF)
val FrostWhite = Color(0xFFF3F8FF)
val MistSilver = Color(0xFFA7BCD6)
val SlateMuted = Color(0xFF6E84A3)

// Accent tokens
val SunAmber = Color(0xFFFFB547)
val SunGold = Color(0xFFFFD166)
val SkyCyan = Color(0xFF38BDF8)
val RainAqua = Color(0xFF2DD4BF)
val SnowIce = Color(0xFFBAE6FD)
val AuroraMint = Color(0xFF34D399)
val StormViolet = Color(0xFFA78BFA)
val WarmCoral = Color(0xFFFF6B6B)

@Immutable
data class AtmosphereColors(
    val backgroundTop: Color,
    val backgroundMid: Color,
    val backgroundBottom: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val chartGlow: Color,
    val cardTint: Color
)

fun atmosphereColorsFor(atmosphere: WeatherAtmosphere): AtmosphereColors = when (atmosphere) {
    WeatherAtmosphere.SUNNY -> AtmosphereColors(
        backgroundTop = Color(0xFF0B2545),
        backgroundMid = Color(0xFF0D1D38),
        backgroundBottom = Color(0xFF07101E),
        accentPrimary = SunAmber,
        accentSecondary = SkyCyan,
        chartGlow = SunGold,
        cardTint = Color(0xB8142744)
    )
    WeatherAtmosphere.PARTLY_CLOUDY -> AtmosphereColors(
        backgroundTop = Color(0xFF132642),
        backgroundMid = Color(0xFF0E1B31),
        backgroundBottom = Color(0xFF08101E),
        accentPrimary = Color(0xFF60A5FA),
        accentSecondary = SunGold,
        chartGlow = Color(0xFF7DD3FC),
        cardTint = Color(0xB815243D)
    )
    WeatherAtmosphere.CLOUDY_FOG -> AtmosphereColors(
        backgroundTop = Color(0xFF1A2538),
        backgroundMid = Color(0xFF121B2B),
        backgroundBottom = Color(0xFF0A101B),
        accentPrimary = Color(0xFF93C5FD),
        accentSecondary = Color(0xFFC4B5FD),
        chartGlow = Color(0xFFBAE6FD),
        cardTint = Color(0xB8182336)
    )
    WeatherAtmosphere.RAIN_STORM -> AtmosphereColors(
        backgroundTop = Color(0xFF092230),
        backgroundMid = Color(0xFF091826),
        backgroundBottom = Color(0xFF060E18),
        accentPrimary = RainAqua,
        accentSecondary = SkyCyan,
        chartGlow = RainAqua,
        cardTint = Color(0xB8102433)
    )
    WeatherAtmosphere.SNOW -> AtmosphereColors(
        backgroundTop = Color(0xFF112140),
        backgroundMid = Color(0xFF0C1730),
        backgroundBottom = Color(0xFF070E1E),
        accentPrimary = SnowIce,
        accentSecondary = StormViolet,
        chartGlow = SnowIce,
        cardTint = Color(0xB8142342)
    )
    WeatherAtmosphere.CLEAR_NIGHT -> AtmosphereColors(
        backgroundTop = Color(0xFF09132B),
        backgroundMid = Color(0xFF081022),
        backgroundBottom = Color(0xFF050A14),
        accentPrimary = AuroraMint,
        accentSecondary = Color(0xFF93C5FD),
        chartGlow = AuroraMint,
        cardTint = Color(0xB8101C36)
    )
}
