package com.example.data.model

data class DryWindowInfo(
    val startLabel: String,
    val endLabel: String,
    val durationHours: Int,
    val avgTempC: Double,
    val maxRainChance: Int,
    val isAllDayDry: Boolean,
    val clothingTip: String,
    val summary: String
)

data class IceScraperRisk(
    val levelLabel: String,
    val severity: Int, // 0 = none, 1 = possible, 2 = definite
    val extraMinutes: Int,
    val minNightTempC: Double,
    val minDewSpreadC: Double,
    val advice: String
)

data class BioweatherPressureInfo(
    val swingHpa: Int,
    val trendLabel: String,
    val riskLabel: String,
    val severity: Int, // 0 = low, 1 = moderate, 2 = high
    val advice: String
)

enum class WetterBlickTab(val label: String) {
    WEATHER("Wetter"),
    RADAR("Radar"),
    TRAVEL("Unterwegs"),
    MODELS("Modelle")
}

data class ModelComparisonPoint(
    val hourLabel: String,
    val iconTempC: Double?,
    val ecmwfTempC: Double?,
    val aromeTempC: Double?,
    val incaTempC: Double? = null,
    val iconPrecipMm: Double = 0.0,
    val ecmwfPrecipMm: Double = 0.0,
    val aromePrecipMm: Double = 0.0
)

data class ForecastConfidenceInfo(
    val confidencePercent: Int,
    val ratingLabel: String,
    val iconTempC: Double?,
    val ecmwfTempC: Double?,
    val aromeTempC: Double? = null,
    val geoSphereTempC: Double?,
    val regionalModelLabel: String = "GeoSphere",
    val iconRain24hMm: Double = 0.0,
    val ecmwfRain24hMm: Double = 0.0,
    val aromeRain24hMm: Double = 0.0,
    val verdictHeadline: String = "",
    val verdictDetail: String = "",
    val hourlySeries: List<ModelComparisonPoint> = emptyList(),
    val isGeoSphereIncaActive: Boolean = false,
    val freezingLevelMeters: Int,
    val snowlineMeters: Int,
    val snowlineLabel: String
)

data class AirQualityPollenInfo(
    val europeanAqi: Int,
    val ratingLabel: String,
    val pm25: Double,
    val pm10: Double,
    val ozone: Double,
    val no2: Double,
    val birchPollen: Double,
    val grassPollen: Double,
    val alderPollen: Double,
    val ragweedPollen: Double
) {
    val maxPollen: Double
        get() = maxOf(birchPollen, grassPollen, alderPollen, ragweedPollen)
}

data class FavoritePlace(
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double
)

data class FavoritePlaceWeather(
    val place: FavoritePlace,
    val currentTempC: Double,
    val currentWeatherCode: Int,
    val weekendMaxTempC: Double,
    val weekendRainChance: Int,
    val weekendWeatherCode: Int,
    val weekendLabel: String,
    val weekendScore: Int
)

data class SkyAndHistoryInfo(
    val morningGoldenHour: String,
    val eveningGoldenHour: String,
    val stargazingScore: Int,
    val stargazingLabel: String,
    val tonightCloudCover: Int,
    val visibilityKm: Double,
    val moonPhaseLabel: String,
    val moonIlluminationPercent: Int,
    val lastYearDateLabel: String?,
    val lastYearMaxC: Double?,
    val lastYearMinC: Double?,
    val tempDeltaVsLastYearC: Double?
)

data class WeatherProInsights(
    val dryWindow: DryWindowInfo,
    val iceScraper: IceScraperRisk,
    val bioweather: BioweatherPressureInfo,
    val confidence: ForecastConfidenceInfo,
    val airQuality: AirQualityPollenInfo?,
    val skyAndHistory: SkyAndHistoryInfo
)

data class RouteWeatherCheckpoint(
    val label: String,
    val etaLabel: String,
    val tempC: Double,
    val rainChance: Int,
    val weatherCode: Int,
    val windGustsKmh: Int,
    val isHazard: Boolean
)

data class RouteWeatherReport(
    val startName: String,
    val endName: String,
    val distanceKm: Int,
    val durationMinutes: Int,
    val verdictSeverity: Int, // 0 = clear, 1 = rain/wind warn, 2 = snow/ice danger
    val verdictText: String,
    val checkpoints: List<RouteWeatherCheckpoint>
)

data class RouteWeatherUiState(
    val startQuery: String = "",
    val endQuery: String = "",
    val departOffsetHours: Int = 0,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val report: RouteWeatherReport? = null
)

data class ViewDisplaySettings(
    val proExpanded: Boolean = false,
    val detailsExpanded: Boolean = false,
    val showRoute: Boolean = true,
    val showFavorites: Boolean = true,
    val showDryWindow: Boolean = true,
    val showIceBio: Boolean = true,
    val showConfidence: Boolean = true,
    val showAirQuality: Boolean = true,
    val showSkyHistory: Boolean = true,
    val showDetails: Boolean = true
) {
    val activeProCount: Int
        get() = listOf(
            showRoute,
            showFavorites,
            showDryWindow,
            showIceBio,
            showConfidence,
            showAirQuality,
            showSkyHistory
        ).count { it }

    val activeProSummary: String
        get() = buildList {
            if (showRoute) add("Strecke")
            if (showFavorites) add("Orte")
            if (showDryWindow) add("Trockene Lücke")
            if (showIceBio) add("Eiskratz & Bio")
            if (showConfidence) add("Schneegrenze")
            if (showAirQuality) add("Pollen")
            if (showSkyHistory) add("Sterne")
        }.joinToString(" · ").ifEmpty { "Alle Pro-Module ausgeblendet" }

    val isCompactPreset: Boolean
        get() = !proExpanded && !detailsExpanded

    val isFullPreset: Boolean
        get() = proExpanded && detailsExpanded && activeProCount == 7 && showDetails
}
