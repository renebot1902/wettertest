package com.example.data.repository

import com.example.data.local.WeatherPreferences
import com.example.data.location.LocationTracker
import com.example.data.model.DailyForecastItem
import com.example.data.model.HourlyPoint
import com.example.data.model.LocationSearchResult
import com.example.data.model.SavedLocation
import com.example.data.model.WeatherSnapshot
import com.example.data.remote.OpenMeteoForecastApi
import com.example.data.remote.OpenMeteoGeocodingApi
import com.example.data.remote.OpenMeteoNetwork
import com.example.data.remote.OpenMeteoResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class WeatherRepository(
    private val locationTracker: LocationTracker,
    val preferences: WeatherPreferences,
    private val forecastApi: OpenMeteoForecastApi = OpenMeteoNetwork.forecastApi,
    private val geocodingApi: OpenMeteoGeocodingApi = OpenMeteoNetwork.geocodingApi
) {

    fun hasLocationPermission(): Boolean = locationTracker.hasLocationPermission()

    suspend fun resolveCurrentGpsLocation(): SavedLocation? {
        val fresh = locationTracker.getCurrentLocation()
        if (fresh != null) {
            preferences.saveLastGpsLocation(fresh)
            return fresh
        }
        return preferences.getSettings().lastKnownGpsLocation
    }

    suspend fun fetchWeather(location: SavedLocation): WeatherSnapshot = withContext(Dispatchers.IO) {
        val response = forecastApi.getForecast(
            latitude = location.latitude,
            longitude = location.longitude
        )
        mapResponseToSnapshot(location, response)
    }

    suspend fun searchCities(query: String): List<LocationSearchResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()
        val response = geocodingApi.searchLocations(query = trimmed)
        response.results.orEmpty().map { dto ->
            val regionParts = listOfNotNull(dto.admin1, dto.country)
                .filter { it.isNotBlank() && it != dto.name }
            LocationSearchResult(
                id = dto.id,
                name = dto.name,
                region = regionParts.joinToString(", "),
                latitude = dto.latitude,
                longitude = dto.longitude
            )
        }
    }

    private fun mapResponseToSnapshot(
        location: SavedLocation,
        response: OpenMeteoResponse
    ): WeatherSnapshot {
        val current = response.current
        val currentHourPrefix = current.time.take(13) // e.g. "2026-12-13T14"
        val startIndex = response.hourly.time
            .indexOfFirst { it.startsWith(currentHourPrefix) }
            .coerceAtLeast(0)

        val hourlyPoints = (startIndex until (startIndex + 24).coerceAtMost(response.hourly.time.size))
            .mapIndexed { offset, idx ->
                val iso = response.hourly.time[idx]
                val hourPart = iso.substringAfter("T", "00:00").take(5)
                HourlyPoint(
                    isoTime = iso,
                    hourLabel = if (offset == 0) "Jetzt" else hourPart,
                    temperatureC = response.hourly.temperature2m.getOrElse(idx) { current.temperature2m },
                    precipitationChance = response.hourly.precipitationProbability.getOrNull(idx) ?: 0,
                    weatherCode = response.hourly.weatherCode.getOrElse(idx) { current.weatherCode },
                    uvIndex = response.hourly.uvIndex.getOrNull(idx) ?: 0.0,
                    isDay = (response.hourly.isDay.getOrNull(idx) ?: current.isDay) == 1,
                    isCurrentHour = offset == 0
                )
            }

        val currentHourPoint = hourlyPoints.firstOrNull()
        val dateParser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val weekdayFormat = SimpleDateFormat("EE", Locale.GERMAN)

        val dailyItems = response.daily.time.indices.map { idx ->
            val isoDate = response.daily.time[idx]
            val dayLabel = when (idx) {
                0 -> "Heute"
                1 -> "Morgen"
                else -> {
                    val parsed = runCatching { dateParser.parse(isoDate) }.getOrNull()
                    parsed?.let { weekdayFormat.format(it).replace(".", "") } ?: isoDate.takeLast(5)
                }
            }
            DailyForecastItem(
                isoDate = isoDate,
                dayLabel = dayLabel,
                weatherCode = response.daily.weatherCode.getOrElse(idx) { current.weatherCode },
                minTempC = response.daily.temperature2mMin.getOrElse(idx) { current.temperature2m },
                maxTempC = response.daily.temperature2mMax.getOrElse(idx) { current.temperature2m },
                precipitationChance = response.daily.precipitationProbabilityMax.getOrNull(idx) ?: 0,
                uvIndexMax = response.daily.uvIndexMax.getOrNull(idx) ?: 0.0,
                sunriseTime = response.daily.sunrise.getOrNull(idx)
                    ?.substringAfter("T", "07:00")?.take(5) ?: "07:00",
                sunsetTime = response.daily.sunset.getOrNull(idx)
                    ?.substringAfter("T", "18:00")?.take(5) ?: "18:00"
            )
        }

        val today = dailyItems.firstOrNull()
        val sunriseLabel = today?.sunriseTime ?: "07:00"
        val sunsetLabel = today?.sunsetTime ?: "18:00"
        val currentTimeLabel = current.time.substringAfter("T", "12:00").take(5)
        val sunProgress = computeSunProgress(currentTimeLabel, sunriseLabel, sunsetLabel)

        val updatedFormatter = SimpleDateFormat("HH:mm", Locale.GERMAN)
        val updatedLabel = updatedFormatter.format(Date())

        return WeatherSnapshot(
            location = location,
            currentTempC = current.temperature2m,
            feelsLikeC = current.apparentTemperature,
            humidityPercent = current.relativeHumidity2m,
            precipitationMm = current.precipitation,
            weatherCode = current.weatherCode,
            isDay = current.isDay == 1,
            cloudCoverPercent = current.cloudCover,
            pressureHpa = current.pressureMsl.roundToInt(),
            windSpeedKmh = current.windSpeed10m.roundToInt(),
            windDirectionDeg = current.windDirection10m,
            windGustsKmh = current.windGusts10m.roundToInt(),
            currentUvIndex = currentHourPoint?.uvIndex ?: (today?.uvIndexMax ?: 0.0),
            currentRainChance = currentHourPoint?.precipitationChance
                ?: (today?.precipitationChance ?: 0),
            todayHighC = today?.maxTempC ?: current.temperature2m,
            todayLowC = today?.minTempC ?: current.temperature2m,
            sunriseLabel = sunriseLabel,
            sunsetLabel = sunsetLabel,
            sunProgress = sunProgress,
            updatedAtLabel = updatedLabel,
            hourlyForecast = hourlyPoints,
            dailyForecast = dailyItems
        )
    }

    private fun computeSunProgress(nowHm: String, sunriseHm: String, sunsetHm: String): Float {
        fun toMinutes(hm: String): Int {
            val parts = hm.split(":")
            val h = parts.getOrNull(0)?.toIntOrNull() ?: return 0
            val m = parts.getOrNull(1)?.toIntOrNull() ?: return 0
            return h * 60 + m
        }
        val now = toMinutes(nowHm)
        val rise = toMinutes(sunriseHm)
        val set = toMinutes(sunsetHm)
        if (set <= rise) return 0.5f
        return ((now - rise).toFloat() / (set - rise).toFloat()).coerceIn(0f, 1f)
    }
}
