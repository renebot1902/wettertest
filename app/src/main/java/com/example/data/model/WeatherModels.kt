package com.example.data.model

import androidx.annotation.DrawableRes
import com.example.R

enum class WeatherAtmosphere {
    SUNNY,
    PARTLY_CLOUDY,
    CLOUDY_FOG,
    RAIN_STORM,
    SNOW,
    CLEAR_NIGHT
}

data class SavedLocation(
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
    val isGps: Boolean
)

data class LocationSearchResult(
    val id: Long,
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double
)

data class HourlyPoint(
    val isoTime: String,
    val hourLabel: String,
    val temperatureC: Double,
    val precipitationChance: Int,
    val weatherCode: Int,
    val uvIndex: Double,
    val isDay: Boolean,
    val isCurrentHour: Boolean = false,
    val dewPointC: Double = temperatureC - 3.0,
    val pressureHpa: Double = 1013.0,
    val freezingLevelMeters: Int = 1500,
    val cloudCoverPercent: Int = 50,
    val visibilityMeters: Double = 15000.0
)

data class DailyForecastItem(
    val isoDate: String,
    val dayLabel: String,
    val weatherCode: Int,
    val minTempC: Double,
    val maxTempC: Double,
    val precipitationChance: Int,
    val uvIndexMax: Double,
    val sunriseTime: String,
    val sunsetTime: String
)

data class GeoSphereStep(
    val minutesAhead: Int,
    val tempC: Double,
    val precipMm: Double
)

enum class WeatherAlertSound(
    val id: String,
    val label: String,
    val subtitle: String
) {
    CRYSTAL_RAIN("crystal_rain", "Kristall-Regen", "Schimmernde Wassertropfen-Marimba"),
    ALPINE_SONAR("alpine_sonar", "Alpen-Sonar", "Futuristischer Radar-Ping mit Echo"),
    FROST_CHIMES("frost_chimes", "Eis-Glocken", "Glasklare Kristallglocken bei Schnee & Eis"),
    SKY_PULSE("sky_pulse", "Sturm-Fanfare", "Kraftvoller 3-Klang-Impuls bei Unwetter"),
    GENTLE_BREEZE("gentle_breeze", "Sanftes Chime", "Ruhiger zweistimmiger Glas-Klang");

    companion object {
        fun fromId(id: String?): WeatherAlertSound =
            entries.firstOrNull { it.id == id } ?: CRYSTAL_RAIN
    }
}

data class WeatherAlertSettings(
    val rainEnabled: Boolean = true,
    val snowEnabled: Boolean = true,
    val blackIceEnabled: Boolean = true,
    val stormEnabled: Boolean = true,
    val leadMinutes: Int = 120,
    val thresholdPercent: Int = 45,
    val sound: WeatherAlertSound = WeatherAlertSound.CRYSTAL_RAIN,
    val lastNotifiedKey: String = "",
    val backgroundCheckEnabled: Boolean = true,
    val checkIntervalMinutes: Int = 30,
    val quietHoursEnabled: Boolean = true,
    val morningBriefingEnabled: Boolean = true,
    val lastMorningBriefingDate: String = "",
    val lastBackgroundCheckEpochMs: Long = 0L
) {
    val anyEnabled: Boolean
        get() = rainEnabled || snowEnabled || blackIceEnabled || stormEnabled || morningBriefingEnabled
}

enum class HazardType {
    RAIN,
    SNOW,
    BLACK_ICE,
    STORM
}

data class UpcomingHazard(
    val type: HazardType,
    val title: String,
    val message: String,
    val etaMinutes: Int
)

enum class RadarLayer(val id: String, val label: String) {
    RAIN("rain", "Regenradar"),
    WIND("wind", "Windfeld"),
    TEMP("temp", "Temperatur")
}

data class RadarFrame(
    val epochSeconds: Long,
    val path: String,
    val isNowcast: Boolean
)

data class GeoGridPoint(
    val lat: Double,
    val lon: Double,
    val tempC: Double,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
    val precipMm: Double = 0.0
)

data class RadarDataBundle(
    val rainViewerHost: String = "https://tilecache.rainviewer.com",
    val frames: List<RadarFrame> = emptyList(),
    val geoGridPoints: List<GeoGridPoint> = emptyList(),
    val isGeoSphereGrid: Boolean = false
)

enum class AnalyticsConsent(val id: String) {
    UNSET("unset"),
    ACCEPTED("accepted"),
    ESSENTIAL("essential");

    companion object {
        fun fromId(id: String?): AnalyticsConsent =
            entries.firstOrNull { it.id == id } ?: UNSET
    }
}

data class FriendsAdminStats(
    val totalOpens: Int? = null,
    val totalFriends: Int? = null,
    val totalInstalls: Int? = null,
    val totalRadarViews: Int? = null,
    val totalAlertsTriggered: Int? = null,
    val isLoading: Boolean = false,
    val lastRefreshedLabel: String = ""
)

data class WeatherSnapshot(
    val location: SavedLocation,
    val currentTempC: Double,
    val feelsLikeC: Double,
    val humidityPercent: Int,
    val precipitationMm: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val cloudCoverPercent: Int,
    val pressureHpa: Int,
    val windSpeedKmh: Int,
    val windDirectionDeg: Int,
    val windGustsKmh: Int,
    val currentUvIndex: Double,
    val currentRainChance: Int,
    val todayHighC: Double,
    val todayLowC: Double,
    val sunriseLabel: String,
    val sunsetLabel: String,
    val sunProgress: Float, // 0f before sunrise, 0..1 during daylight, 1f after sunset
    val updatedAtLabel: String,
    val hourlyForecast: List<HourlyPoint>,
    val dailyForecast: List<DailyForecastItem>,
    val isGeoSphereActive: Boolean = false,
    val geoSphereSteps: List<GeoSphereStep> = emptyList()
) {
    val atmosphere: WeatherAtmosphere
        get() = WeatherCodeMapper.toAtmosphere(weatherCode, isDay)

    val conditionLabel: String
        get() = WeatherCodeMapper.toGermanLabel(weatherCode)

    val isInsideAustria: Boolean
        get() = location.latitude in 46.3..49.1 && location.longitude in 9.4..17.3

    val isInsideGermany: Boolean
        get() = !isInsideAustria && location.latitude in 47.25..55.15 && location.longitude in 5.85..15.1

    val isInsideSwitzerland: Boolean
        get() = !isInsideAustria && !isInsideGermany && location.latitude in 45.8..47.85 && location.longitude in 5.95..10.55

    val isInsideEurope: Boolean
        get() = location.latitude in 34.5..71.5 && location.longitude in -25.0..45.0

    val regionalBadgeLabel: String
        get() = when {
            isInsideAustria && isGeoSphereActive -> "GeoSphere AT · 1×1 km"
            isInsideAustria -> "Österreich HD · AT"
            isInsideGermany -> "DWD ICON-D2 · 2 km"
            isInsideSwitzerland -> "DACH HD · ICON-D2"
            isInsideEurope -> "Europa HD · ICON-EU"
            else -> "Global HD · ECMWF"
        }

    val regionalSourceLabel: String
        get() = when {
            isInsideAustria && isGeoSphereActive -> "GeoSphere Austria 1×1 km & Open-Meteo"
            isInsideAustria -> "Österreich HD & Open-Meteo"
            isInsideGermany -> "DWD ICON-D2 (2×2 km) & ECMWF Europa"
            isInsideSwitzerland -> "ICON-D2 (2×2 km) & ECMWF Europa"
            isInsideEurope -> "ICON-EU (7 km) & ECMWF Europa Live"
            else -> "Open-Meteo & ECMWF Global Live"
        }

    val regionalModelShortLabel: String
        get() = when {
            isInsideAustria -> "GeoSphere"
            isInsideGermany || isInsideSwitzerland -> "ICON-D2"
            isInsideEurope -> "ICON-EU"
            else -> "ECMWF"
        }

    @get:DrawableRes
    val heroArtworkRes: Int
        get() = when (atmosphere) {
            WeatherAtmosphere.SUNNY -> R.drawable.img_weather_sunny_1797153544545
            WeatherAtmosphere.PARTLY_CLOUDY,
            WeatherAtmosphere.CLOUDY_FOG -> R.drawable.img_weather_cloudy_1797153544333
            WeatherAtmosphere.RAIN_STORM -> R.drawable.img_weather_rain_1797153546165
            WeatherAtmosphere.SNOW,
            WeatherAtmosphere.CLEAR_NIGHT -> R.drawable.img_weather_snow_night_1797153545248
        }
}

object WeatherCodeMapper {
    fun toAtmosphere(code: Int, isDay: Boolean): WeatherAtmosphere = when (code) {
        0, 1 -> if (isDay) WeatherAtmosphere.SUNNY else WeatherAtmosphere.CLEAR_NIGHT
        2 -> if (isDay) WeatherAtmosphere.PARTLY_CLOUDY else WeatherAtmosphere.CLEAR_NIGHT
        3, 45, 48 -> WeatherAtmosphere.CLOUDY_FOG
        71, 73, 75, 77, 85, 86 -> WeatherAtmosphere.SNOW
        else -> WeatherAtmosphere.RAIN_STORM
    }

    fun toGermanLabel(code: Int): String = when (code) {
        0 -> "Klarer Himmel"
        1 -> "Überwiegend klar"
        2 -> "Teils bewölkt"
        3 -> "Bedeckt"
        45 -> "Nebelig"
        48 -> "Reifnebel"
        51 -> "Leichter Nieselregen"
        53 -> "Mäßiger Nieselregen"
        55 -> "Dichter Nieselregen"
        56, 57 -> "Gefrierender Nieselregen"
        61 -> "Leichter Regen"
        63 -> "Mäßiger Regen"
        65 -> "Starker Regen"
        66, 67 -> "Gefrierender Regen"
        71 -> "Leichter Schneefall"
        73 -> "Mäßiger Schneefall"
        75 -> "Starker Schneefall"
        77 -> "Schneegriesel"
        80 -> "Leichte Regenschauer"
        81 -> "Mäßige Regenschauer"
        82 -> "Starke Regenschauer"
        85 -> "Leichte Schneeschauer"
        86 -> "Starke Schneeschauer"
        95 -> "Gewitter"
        96, 99 -> "Gewitter mit Hagel"
        else -> "Wechselhaft"
    }

    fun toCompassDirectionGerman(degrees: Int): String {
        val dirs = listOf("N", "NO", "O", "SO", "S", "SW", "W", "NW")
        val normalized = ((degrees % 360) + 360) % 360
        val index = ((normalized + 22.5) / 45.0).toInt() % 8
        return dirs[index]
    }
}

fun formatTemperature(tempC: Double, useFahrenheit: Boolean): String {
    val value = if (useFahrenheit) tempC * 9.0 / 5.0 + 32.0 else tempC
    return "${Math.round(value)}°"
}
