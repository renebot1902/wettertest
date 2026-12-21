package com.example.data.repository

import com.example.data.local.WeatherPreferences
import com.example.data.location.LocationTracker
import com.example.data.model.DailyForecastItem
import com.example.data.model.FriendsAdminStats
import com.example.data.model.GeoGridPoint
import com.example.data.model.GeoSphereStep
import com.example.data.model.HourlyPoint
import com.example.data.model.LocationSearchResult
import com.example.data.model.RadarDataBundle
import com.example.data.model.RadarFrame
import com.example.data.model.SavedLocation
import com.example.data.model.WeatherSnapshot
import com.example.data.remote.FriendsTelemetryApi
import com.example.data.remote.GeoSphereGridApi
import com.example.data.remote.GeoSphereNowcastApi
import com.example.data.remote.OpenMeteoForecastApi
import com.example.data.remote.OpenMeteoGeocodingApi
import com.example.data.remote.OpenMeteoNetwork
import com.example.data.remote.OpenMeteoResponse
import com.example.data.remote.PhotonGeocodingApi
import com.example.data.remote.RainViewerApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object TelemetryKeys {
    const val OPENS = "wetterblick_graz_opens_v2"
    const val FRIENDS = "wetterblick_graz_friends_v2"
    const val INSTALLS = "wetterblick_graz_installs_v2"
    const val RADAR = "wetterblick_graz_radar_v2"
    const val ALERTS = "wetterblick_graz_alerts_v2"
}

class WeatherRepository(
    private val locationTracker: LocationTracker,
    val preferences: WeatherPreferences,
    private val forecastApi: OpenMeteoForecastApi = OpenMeteoNetwork.forecastApi,
    private val geocodingApi: OpenMeteoGeocodingApi = OpenMeteoNetwork.geocodingApi,
    private val photonApi: PhotonGeocodingApi = OpenMeteoNetwork.photonApi,
    private val geoSphereApi: GeoSphereNowcastApi = OpenMeteoNetwork.geoSphereApi,
    private val geoSphereGridApi: GeoSphereGridApi = OpenMeteoNetwork.geoSphereGridApi,
    private val rainViewerApi: RainViewerApi = OpenMeteoNetwork.rainViewerApi,
    private val telemetryApi: FriendsTelemetryApi = OpenMeteoNetwork.telemetryApi
) {

    fun hasLocationPermission(): Boolean = locationTracker.hasLocationPermission()

    private fun isInsideAustria(lat: Double, lon: Double): Boolean =
        lat in 46.3..49.1 && lon in 9.4..17.3

    suspend fun resolveCurrentGpsLocation(): SavedLocation? {
        val fresh = locationTracker.getCurrentLocation()
        if (fresh != null) {
            preferences.saveLastGpsLocation(fresh)
            return fresh
        }
        return preferences.getSettings().lastKnownGpsLocation
    }

    suspend fun fetchWeather(location: SavedLocation): WeatherSnapshot = withContext(Dispatchers.IO) {
        coroutineScope {
            val openMeteoDeferred = async {
                forecastApi.getForecast(
                    latitude = location.latitude,
                    longitude = location.longitude
                )
            }
            val geoSphereDeferred = async {
                if (isInsideAustria(location.latitude, location.longitude)) {
                    fetchGeoSphereSteps(location.latitude, location.longitude)
                } else {
                    emptyList()
                }
            }
            val response = openMeteoDeferred.await()
            val geoSteps = geoSphereDeferred.await()
            mapResponseToSnapshot(location, response, geoSteps)
        }
    }

    private suspend fun fetchGeoSphereSteps(lat: Double, lon: Double): List<GeoSphereStep> {
        return runCatching {
            val latLon = String.format(Locale.US, "%.5f,%.5f", lat, lon)
            val res = withTimeoutOrNull(4500L) {
                geoSphereApi.getNowcast(latLon = latLon)
            } ?: return@runCatching emptyList()
            val timestamps = res.timestamps.orEmpty()
            val params = res.features?.firstOrNull()?.properties?.parameters ?: return@runCatching emptyList()
            val temps = params.t2m?.data.orEmpty()
            val precips = params.rr?.data.orEmpty()
            val isoUtc = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val nowMs = System.currentTimeMillis()
            buildList {
                for (i in timestamps.indices) {
                    val tempVal = temps.getOrNull(i) ?: continue
                    val precipVal = (precips.getOrNull(i) ?: 0.0).coerceAtLeast(0.0)
                    val parsedMs = runCatching {
                        isoUtc.parse(timestamps[i].take(16))?.time
                    }.getOrNull()
                    val minsAhead = if (parsedMs != null) {
                        ((parsedMs - nowMs) / 60000L).toInt()
                    } else {
                        i * 15
                    }
                    add(
                        GeoSphereStep(
                            minutesAhead = minsAhead,
                            tempC = tempVal,
                            precipMm = precipVal
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun searchCities(query: String): List<LocationSearchResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()

        // 1. Street, district & exact address autocomplete via Photon (OpenStreetMap)
        val photonResults = runCatching {
            photonApi.searchAddresses(query = trimmed).features.orEmpty().mapIndexedNotNull { idx, feature ->
                val coords = feature.geometry?.coordinates
                val props = feature.properties
                if (coords == null || coords.size < 2 || props == null) return@mapIndexedNotNull null
                val lon = coords[0]
                val lat = coords[1]

                val streetLine = listOfNotNull(props.street, props.housenumber)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                    .ifBlank { null }
                val district = props.district ?: props.locality
                val city = props.city ?: props.name

                val displayTitle = when {
                    !city.isNullOrBlank() && !district.isNullOrBlank() && !city.equals(district, ignoreCase = true) ->
                        "$city · $district"
                    !props.name.isNullOrBlank() && !city.isNullOrBlank() && !props.name.equals(city, ignoreCase = true) ->
                        "$city · ${props.name}"
                    !city.isNullOrBlank() -> city
                    !props.name.isNullOrBlank() -> props.name
                    else -> streetLine ?: return@mapIndexedNotNull null
                }

                val detailParts = buildList {
                    if (streetLine != null && !displayTitle.contains(streetLine, ignoreCase = true)) {
                        add(streetLine)
                    } else if (!props.name.isNullOrBlank() && !displayTitle.contains(props.name, ignoreCase = true)) {
                        add(props.name)
                    }
                    val plzCity = listOfNotNull(props.postcode, props.city).joinToString(" ").trim()
                    if (plzCity.isNotBlank()) add(plzCity)
                    if (!props.country.isNullOrBlank()) add(props.country)
                }

                LocationSearchResult(
                    id = props.osmId ?: (idx.toLong() + 1L),
                    name = displayTitle,
                    region = detailParts.joinToString(" · "),
                    latitude = lat,
                    longitude = lon
                )
            }
        }.getOrDefault(emptyList())

        if (photonResults.isNotEmpty()) return@withContext sortSearchAustriaFirst(photonResults)

        // 2. Fallback to Open-Meteo city geocoding
        val response = geocodingApi.searchLocations(query = trimmed)
        val fallback = response.results.orEmpty().map { dto ->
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
        sortSearchAustriaFirst(fallback)
    }

    private fun sortSearchAustriaFirst(results: List<LocationSearchResult>): List<LocationSearchResult> {
        fun rank(r: LocationSearchResult): Pair<Int, String> {
            val reg = r.region.lowercase(Locale.GERMAN)
            val inAt = reg.contains("österreich") || reg.contains("austria") || isInsideAustria(r.latitude, r.longitude)
            if (inAt) return 0 to "🇦🇹"
            val inDe = reg.contains("deutschland") || reg.contains("germany") ||
                (r.latitude in 47.25..55.15 && r.longitude in 5.85..15.1)
            if (inDe) return 1 to "🇩🇪"
            val inCh = reg.contains("schweiz") || reg.contains("switzerland") ||
                (r.latitude in 45.8..47.85 && r.longitude in 5.95..10.55)
            if (inCh) return 1 to "🇨🇭"
            val inEu = r.latitude in 34.5..71.5 && r.longitude in -25.0..45.0
            if (inEu) return 2 to "🇪🇺"
            return 3 to "🌍"
        }
        return results.mapIndexed { idx, item -> Triple(item, idx, rank(item)) }
            .sortedWith(compareBy<Triple<LocationSearchResult, Int, Pair<Int, String>>> { it.third.first }.thenBy { it.second })
            .map { (item, _, rankInfo) ->
                val flag = rankInfo.second
                val prefixedRegion = when {
                    item.region.isBlank() -> flag
                    item.region.startsWith(flag) -> item.region
                    else -> "$flag ${item.region}"
                }
                item.copy(region = prefixedRegion)
            }
    }

    private fun mapResponseToSnapshot(
        location: SavedLocation,
        response: OpenMeteoResponse,
        geoSteps: List<GeoSphereStep>
    ): WeatherSnapshot {
        val current = response.current
        val currentHourPrefix = current.time.take(13)
        val startIndex = response.hourly.time
            .indexOfFirst { it.startsWith(currentHourPrefix) }
            .coerceAtLeast(0)

        val isGeoActive = geoSteps.isNotEmpty()
        val geoNowStep = geoSteps.minByOrNull { kotlin.math.abs(it.minutesAhead) }
        val liveTemp = geoNowStep?.tempC ?: current.temperature2m
        val livePrecip = if (isGeoActive && geoNowStep != null) {
            geoNowStep.precipMm
        } else {
            current.precipitation
        }
        val currentRainChance = response.hourly.precipitationProbability.getOrNull(startIndex) ?: 0
        val reconciledCurrentCode = reconcileLiveWeatherCode(
            rawCode = current.weatherCode,
            livePrecipMm = livePrecip,
            rainChance = currentRainChance,
            cloudCover = current.cloudCover,
            geoActive = isGeoActive,
            tempC = liveTemp
        )

        val hourlyPoints = (startIndex until (startIndex + 24).coerceAtMost(response.hourly.time.size))
            .mapIndexed { offset, idx ->
                val iso = response.hourly.time[idx]
                val hourPart = iso.substringAfter("T", "00:00").take(5)
                HourlyPoint(
                    isoTime = iso,
                    hourLabel = if (offset == 0) "Jetzt" else hourPart,
                    temperatureC = if (offset == 0) liveTemp else response.hourly.temperature2m.getOrElse(idx) { liveTemp },
                    precipitationChance = response.hourly.precipitationProbability.getOrNull(idx) ?: 0,
                    weatherCode = if (offset == 0) reconciledCurrentCode else response.hourly.weatherCode.getOrElse(idx) { current.weatherCode },
                    uvIndex = response.hourly.uvIndex.getOrNull(idx) ?: 0.0,
                    isDay = (response.hourly.isDay.getOrNull(idx) ?: current.isDay) == 1,
                    isCurrentHour = offset == 0,
                    dewPointC = response.hourly.dewPoint2m?.getOrNull(idx) ?: (liveTemp - 3.0),
                    pressureHpa = response.hourly.pressureMsl?.getOrNull(idx) ?: current.pressureMsl,
                    freezingLevelMeters = (response.hourly.freezingLevelHeight?.getOrNull(idx) ?: 1500.0).roundToInt(),
                    cloudCoverPercent = response.hourly.cloudCover?.getOrNull(idx) ?: current.cloudCover,
                    visibilityMeters = response.hourly.visibility?.getOrNull(idx) ?: 18000.0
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
                minTempC = response.daily.temperature2mMin.getOrElse(idx) { liveTemp },
                maxTempC = response.daily.temperature2mMax.getOrElse(idx) { liveTemp },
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
            currentTempC = liveTemp,
            feelsLikeC = current.apparentTemperature,
            humidityPercent = current.relativeHumidity2m,
            precipitationMm = livePrecip,
            weatherCode = reconciledCurrentCode,
            isDay = current.isDay == 1,
            cloudCoverPercent = current.cloudCover,
            pressureHpa = current.pressureMsl.roundToInt(),
            windSpeedKmh = current.windSpeed10m.roundToInt(),
            windDirectionDeg = current.windDirection10m,
            windGustsKmh = current.windGusts10m.roundToInt(),
            currentUvIndex = currentHourPoint?.uvIndex ?: (today?.uvIndexMax ?: 0.0),
            currentRainChance = currentHourPoint?.precipitationChance
                ?: (today?.precipitationChance ?: 0),
            todayHighC = max(today?.maxTempC ?: liveTemp, liveTemp),
            todayLowC = min(today?.minTempC ?: liveTemp, liveTemp),
            sunriseLabel = sunriseLabel,
            sunsetLabel = sunsetLabel,
            sunProgress = sunProgress,
            updatedAtLabel = updatedLabel,
            hourlyForecast = hourlyPoints,
            dailyForecast = dailyItems,
            isGeoSphereActive = isGeoActive,
            geoSphereSteps = geoSteps
        )
    }

    private fun reconcileLiveWeatherCode(
        rawCode: Int,
        livePrecipMm: Double,
        rainChance: Int,
        cloudCover: Int,
        geoActive: Boolean,
        tempC: Double
    ): Int {
        fun drySkyCode(): Int = when {
            cloudCover >= 80 -> 3
            cloudCover >= 45 -> 2
            cloudCover >= 15 -> 1
            else -> 0
        }
        val isStorm = rawCode in listOf(95, 96, 99)
        val isPrecipCode = rawCode in 51..67 || rawCode in 71..77 || rawCode in 80..86
        if (geoActive) {
            if (livePrecipMm >= 0.08) {
                return if (isPrecipCode || isStorm) rawCode
                else if (tempC <= 1.0) 71
                else if (livePrecipMm >= 0.6) 63
                else 61
            }
            return if (isPrecipCode && !isStorm) drySkyCode() else rawCode
        }
        val isLightWet = rawCode in listOf(51, 53, 61, 80)
        if (isLightWet && livePrecipMm < 0.15 && rainChance < 45) {
            return drySkyCode()
        }
        if (isPrecipCode && !isStorm && livePrecipMm < 0.05 && rainChance < 35) {
            return drySkyCode()
        }
        return rawCode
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

    suspend fun fetchProInsights(snapshot: WeatherSnapshot) =
        WeatherProEngine.fetchProInsights(snapshot)

    suspend fun fetchFavoritesComparison(favorites: List<com.example.data.model.FavoritePlace>) =
        WeatherProEngine.fetchFavoritesComparison(favorites)

    suspend fun fetchRadarData(lat: Double, lon: Double): RadarDataBundle = withContext(Dispatchers.IO) {
        coroutineScope {
            val rainDeferred = async {
                runCatching {
                    val res = rainViewerApi.getWeatherMaps()
                    val host = res.host?.takeIf { it.isNotBlank() } ?: "https://tilecache.rainviewer.com"
                    val past = res.radar?.past.orEmpty().takeLast(6).map {
                        RadarFrame(epochSeconds = it.time, path = it.path, isNowcast = false)
                    }
                    val nowcast = res.radar?.nowcast.orEmpty().take(4).map {
                        RadarFrame(epochSeconds = it.time, path = it.path, isNowcast = true)
                    }
                    host to (past + nowcast).filter { it.path.isNotBlank() }
                }.getOrDefault("https://tilecache.rainviewer.com" to emptyList())
            }

            val gridDeferred = async {
                runCatching {
                    val offsets = listOf(
                        0.0 to 0.0,
                        0.055 to 0.0, -0.055 to 0.0, 0.0 to 0.085, 0.0 to -0.085,
                        0.145 to 0.145, 0.145 to -0.145, -0.145 to 0.145, -0.145 to -0.145,
                        0.26 to 0.0, -0.26 to 0.0, 0.0 to 0.36, 0.0 to -0.36
                    )
                    val lats = offsets.map { String.format(Locale.US, "%.4f", lat + it.first) }
                    val lons = offsets.map { String.format(Locale.US, "%.4f", lon + it.second) }
                    val batch = forecastApi.getSpatialGridBatch(
                        latitudes = lats.joinToString(","),
                        longitudes = lons.joinToString(",")
                    )
                    batch.mapIndexedNotNull { idx, item ->
                        val cur = item.current ?: return@mapIndexedNotNull null
                        val ptLat = lats.getOrNull(idx)?.toDoubleOrNull() ?: item.latitude
                        val ptLon = lons.getOrNull(idx)?.toDoubleOrNull() ?: item.longitude
                        GeoGridPoint(
                            lat = ptLat,
                            lon = ptLon,
                            tempC = cur.temperature2m,
                            windSpeedKmh = cur.windSpeed10m,
                            windDirectionDeg = cur.windDirection10m,
                            precipMm = cur.precipitation
                        )
                    }
                }.getOrDefault(emptyList())
            }

            val (host, frames) = rainDeferred.await()
            val gridPoints = gridDeferred.await()
            RadarDataBundle(
                rainViewerHost = host,
                frames = frames,
                geoGridPoints = gridPoints,
                isGeoSphereGrid = gridPoints.isNotEmpty()
            )
        }
    }

    suspend fun recordTelemetryHit(key: String) = withContext(Dispatchers.IO) {
        runCatching { telemetryApi.hit(key) }
    }

    suspend fun fetchAdminStats(): FriendsAdminStats = withContext(Dispatchers.IO) {
        coroutineScope {
            val opens = async { runCatching { telemetryApi.get(TelemetryKeys.OPENS).value }.getOrNull() }
            val friends = async { runCatching { telemetryApi.get(TelemetryKeys.FRIENDS).value }.getOrNull() }
            val installs = async { runCatching { telemetryApi.get(TelemetryKeys.INSTALLS).value }.getOrNull() }
            val radar = async { runCatching { telemetryApi.get(TelemetryKeys.RADAR).value }.getOrNull() }
            val alerts = async { runCatching { telemetryApi.get(TelemetryKeys.ALERTS).value }.getOrNull() }
            val stamp = SimpleDateFormat("HH:mm:ss", Locale.GERMAN).format(Date())
            FriendsAdminStats(
                totalOpens = opens.await(),
                totalFriends = friends.await(),
                totalInstalls = installs.await(),
                totalRadarViews = radar.await(),
                totalAlertsTriggered = alerts.await(),
                isLoading = false,
                lastRefreshedLabel = stamp
            )
        }
    }
}
