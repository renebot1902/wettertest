package com.example.data.repository

import com.example.data.model.FavoritePlace
import com.example.data.model.RouteWeatherCheckpoint
import com.example.data.model.RouteWeatherReport
import com.example.data.model.SavedLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object RouteWeatherEngine {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("User-Agent", "WetterBlickAndroid/1.15 (Private Weather App)")
                        .build()
                )
            }
            .build()
    }

    private data class RouteCoord(val lat: Double, val lon: Double, val frac: Double)
    private data class RoutePath(val distanceKm: Int, val durationMinutes: Int, val points: List<RouteCoord>)

    suspend fun computeRouteWeather(
        startQuery: String,
        endQuery: String,
        departOffsetHours: Int,
        currentLocation: SavedLocation?,
        favorites: List<FavoritePlace>,
        repository: WeatherRepository
    ): Result<RouteWeatherReport> = withContext(Dispatchers.IO) {
        val startPlace = resolvePlace(startQuery, currentLocation, favorites, repository)
            ?: return@withContext Result.failure(IllegalArgumentException("Startort \"$startQuery\" nicht gefunden."))
        val endPlace = resolvePlace(endQuery, currentLocation, favorites, repository)
            ?: return@withContext Result.failure(IllegalArgumentException("Zielort \"$endQuery\" nicht gefunden."))

        val routePath = fetchOsrmRoute(startPlace, endPlace) ?: fallbackGeodesicRoute(startPlace, endPlace)

        val lats = routePath.points.joinToString(",") { String.format(Locale.US, "%.4f", it.lat) }
        val lons = routePath.points.joinToString(",") { String.format(Locale.US, "%.4f", it.lon) }
        val wxUrl = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${URLEncoder.encode(lats, "UTF-8")}" +
            "&longitude=${URLEncoder.encode(lons, "UTF-8")}" +
            "&hourly=temperature_2m,precipitation_probability,weather_code,wind_gusts_10m" +
            "&timezone=auto&forecast_days=2"

        val bodyStr = runCatching {
            val req = Request.Builder().url(wxUrl).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.string()
            }
        }.getOrNull() ?: return@withContext Result.failure(IllegalStateException("Strecken-Wetter konnte gerade nicht geladen werden."))

        val jsonList: List<JSONObject> = runCatching {
            val trimmed = bodyStr.trim()
            if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                (0 until arr.length()).map { arr.getJSONObject(it) }
            } else {
                listOf(JSONObject(trimmed))
            }
        }.getOrNull() ?: return@withContext Result.failure(IllegalStateException("Unerwartete Wetterdaten für die Strecke."))

        val labels = listOf(startPlace.name, "25% Strecke", "Streckenmitte", "75% Strecke", endPlace.name)
        val isoHourFmt = SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US)
        val clockFmt = SimpleDateFormat("HH:mm", Locale.GERMAN)
        val departMs = System.currentTimeMillis() + departOffsetHours * 3600_000L

        var hasIceOrSnow = false
        var hasRain = false
        var maxGust = 0
        var minTemp = Double.POSITIVE_INFINITY
        var maxTemp = Double.NEGATIVE_INFINITY
        val checkpoints = mutableListOf<RouteWeatherCheckpoint>()

        for (i in routePath.points.indices) {
            val item = jsonList.getOrNull(i) ?: continue
            val hourly = item.optJSONObject("hourly") ?: continue
            val times = hourly.optJSONArray("time") ?: continue
            val temps = hourly.optJSONArray("temperature_2m") ?: continue
            val rains = hourly.optJSONArray("precipitation_probability")
            val codes = hourly.optJSONArray("weather_code")
            val gusts = hourly.optJSONArray("wind_gusts_10m")

            val etaMs = departMs + (routePath.durationMinutes * routePath.points[i].frac).roundToInt() * 60_000L
            val etaDate = Date(etaMs)
            val prefix = isoHourFmt.format(etaDate)

            var hIdx = 0
            for (t in 0 until times.length()) {
                if (times.optString(t).startsWith(prefix)) {
                    hIdx = t
                    break
                }
            }

            val tempC = temps.optDouble(hIdx, 0.0)
            val rainPct = rains?.optInt(hIdx, 0) ?: 0
            val code = codes?.optInt(hIdx, 0) ?: 0
            val gust = gusts?.optDouble(hIdx, 0.0)?.roundToInt() ?: 0

            val isSnowOrIce = code in setOf(56, 57, 66, 67, 71, 73, 75, 77, 85, 86) || (tempC <= 1.2 && rainPct >= 40)
            val isRain = code in setOf(51, 53, 55, 61, 63, 65, 80, 81, 82, 95, 96, 99) || rainPct >= 45

            if (isSnowOrIce) hasIceOrSnow = true
            if (isRain) hasRain = true
            maxGust = max(maxGust, gust)
            minTemp = min(minTemp, tempC)
            maxTemp = max(maxTemp, tempC)

            checkpoints.add(
                RouteWeatherCheckpoint(
                    label = labels.getOrElse(i) { "Etappe ${i + 1}" },
                    etaLabel = "ca. ${clockFmt.format(etaDate)} Uhr",
                    tempC = tempC,
                    rainChance = rainPct,
                    weatherCode = code,
                    windGustsKmh = gust,
                    isHazard = isSnowOrIce || gust >= 55
                )
            )
        }

        if (checkpoints.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Keine Etappen-Daten verfügbar."))
        }

        val minLabel = "${minTemp.roundToInt()}°"
        val maxLabel = "${maxTemp.roundToInt()}°"
        val (severity, verdict) = when {
            hasIceOrSnow -> 2 to "Achtung: Schnee- oder Glatteisgefahr entlang der Strecke ($minLabel bis $maxLabel) – vorsichtig fahren!"
            maxGust >= 55 -> 1 to "Kräftige Seitenwindböen bis $maxGust km/h unterwegs ($minLabel bis $maxLabel) – auf Brücken aufpassen."
            hasRain -> 1 to "Nasse Fahrbahn / Regen auf Teilen der Wegstrecke ($minLabel bis $maxLabel) – etwas mehr Fahrzeit einplanen."
            else -> 0 to "Freie Fahrt: Entlang der gesamten Strecke überwiegend trocken & gute Sicht ($minLabel bis $maxLabel)."
        }

        Result.success(
            RouteWeatherReport(
                startName = startPlace.name,
                endName = endPlace.name,
                distanceKm = routePath.distanceKm,
                durationMinutes = routePath.durationMinutes,
                verdictSeverity = severity,
                verdictText = verdict,
                checkpoints = checkpoints
            )
        )
    }

    private suspend fun resolvePlace(
        rawQuery: String,
        currentLocation: SavedLocation?,
        favorites: List<FavoritePlace>,
        repository: WeatherRepository
    ): FavoritePlace? {
        val q = rawQuery.trim()
        if (q.isEmpty()) return null
        if (currentLocation != null && currentLocation.name.equals(q, ignoreCase = true)) {
            return FavoritePlace(currentLocation.name, currentLocation.region, currentLocation.latitude, currentLocation.longitude)
        }
        favorites.firstOrNull { it.name.equals(q, ignoreCase = true) }?.let { return it }

        val found = runCatching { repository.searchCities(q) }.getOrDefault(emptyList()).firstOrNull()
        return found?.let { FavoritePlace(it.name, it.region, it.latitude, it.longitude) }
    }

    private suspend fun fetchOsrmRoute(start: FavoritePlace, end: FavoritePlace): RoutePath? {
        return withTimeoutOrNull(4500L) {
            runCatching {
                val url = String.format(
                    Locale.US,
                    "https://router.project-osrm.org/route/v1/driving/%.5f,%.5f;%.5f,%.5f?overview=simplified&geometries=geojson",
                    start.longitude, start.latitude, end.longitude, end.latitude
                )
                val req = Request.Builder().url(url).build()
                val text = client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    resp.body?.string()
                } ?: return@runCatching null

                val root = JSONObject(text)
                val routes = root.optJSONArray("routes") ?: return@runCatching null
                if (routes.length() == 0) return@runCatching null
                val r0 = routes.getJSONObject(0)
                val coords = r0.optJSONObject("geometry")?.optJSONArray("coordinates") ?: return@runCatching null
                if (coords.length() < 2) return@runCatching null

                val fracs = listOf(0.0, 0.25, 0.5, 0.75, 1.0)
                val sampled = fracs.map { frac ->
                    val idx = ((coords.length() - 1) * frac).roundToInt().coerceIn(0, coords.length() - 1)
                    val pair = coords.getJSONArray(idx)
                    RouteCoord(lat = pair.getDouble(1), lon = pair.getDouble(0), frac = frac)
                }
                RoutePath(
                    distanceKm = max(1, (r0.optDouble("distance", 0.0) / 1000.0).roundToInt()),
                    durationMinutes = max(5, (r0.optDouble("duration", 0.0) / 60.0).roundToInt()),
                    points = sampled
                )
            }.getOrNull()
        }
    }

    private fun fallbackGeodesicRoute(start: FavoritePlace, end: FavoritePlace): RoutePath {
        val directKm = max(5, (haversineKm(start.latitude, start.longitude, end.latitude, end.longitude) * 1.22).roundToInt())
        val estMin = max(5, ((directKm / 82.0) * 60.0).roundToInt())
        val fracs = listOf(0.0, 0.25, 0.5, 0.75, 1.0)
        val pts = fracs.map { f ->
            RouteCoord(
                lat = start.latitude + (end.latitude - start.latitude) * f,
                lon = start.longitude + (end.longitude - start.longitude) * f,
                frac = f
            )
        }
        return RoutePath(distanceKm = directKm, durationMinutes = estMin, points = pts)
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
        return r * 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
    }
}
