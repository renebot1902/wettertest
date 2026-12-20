package com.example.data.repository

import com.example.data.model.AirQualityPollenInfo
import com.example.data.model.BioweatherPressureInfo
import com.example.data.model.DryWindowInfo
import com.example.data.model.FavoritePlace
import com.example.data.model.FavoritePlaceWeather
import com.example.data.model.ForecastConfidenceInfo
import com.example.data.model.IceScraperRisk
import com.example.data.model.ModelComparisonPoint
import com.example.data.model.SkyAndHistoryInfo
import com.example.data.model.WeatherProInsights
import com.example.data.model.WeatherSnapshot
import com.example.data.remote.AirQualityResponse
import com.example.data.remote.FavoriteBatchResponse
import com.example.data.remote.HistoricalArchiveResponse
import com.example.data.remote.MultiModelResponse
import com.example.data.remote.ProWeatherNetwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object WeatherProEngine {

    val defaultFavorites: List<FavoritePlace> = listOf(
        FavoritePlace("Graz", "Steiermark · Österreich", 47.0707, 15.4395),
        FavoritePlace("Wien", "Österreich", 48.2082, 16.3738),
        FavoritePlace("Salzburg", "Österreich", 47.8095, 13.0550),
        FavoritePlace("München", "Bayern · Deutschland", 48.1351, 11.5820)
    )

    suspend fun fetchProInsights(snapshot: WeatherSnapshot): WeatherProInsights = withContext(Dispatchers.IO) {
        val lat = snapshot.location.latitude
        val lon = snapshot.location.longitude

        val lastYearCal = Calendar.getInstance().apply { add(Calendar.YEAR, -1) }
        val lastYearIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(lastYearCal.time)
        val lastYearDisplay = SimpleDateFormat("dd.MM.yyyy", Locale.GERMAN).format(lastYearCal.time)

        coroutineScope {
            val aqDeferred = async {
                runCatching { ProWeatherNetwork.airQualityApi.getAirQuality(lat, lon) }.getOrNull()
            }
            val modelsDeferred = async {
                runCatching { ProWeatherNetwork.proForecastApi.getModelComparison(lat, lon) }.getOrNull()
            }
            val historyDeferred = async {
                runCatching {
                    ProWeatherNetwork.archiveApi.getHistoricalDay(
                        latitude = lat,
                        longitude = lon,
                        startDate = lastYearIso,
                        endDate = lastYearIso
                    )
                }.getOrNull()
            }

            val aqDto = aqDeferred.await()
            val modelsDto = modelsDeferred.await()
            val historyDto = historyDeferred.await()

            WeatherProInsights(
                dryWindow = computeDryWindow(snapshot),
                iceScraper = computeIceScraperRisk(snapshot),
                bioweather = computeBioweatherPressure(snapshot),
                confidence = computeForecastConfidence(snapshot, modelsDto),
                airQuality = mapAirQuality(aqDto),
                skyAndHistory = computeSkyAndHistory(snapshot, historyDto, lastYearDisplay)
            )
        }
    }

    suspend fun fetchFavoritesComparison(favorites: List<FavoritePlace>): List<FavoritePlaceWeather> =
        withContext(Dispatchers.IO) {
            if (favorites.isEmpty()) return@withContext emptyList()
            val responses: List<FavoriteBatchResponse> = runCatching {
                if (favorites.size == 1) {
                    val only = favorites.first()
                    listOf(ProWeatherNetwork.proForecastApi.getFavoriteSingle(only.latitude, only.longitude))
                } else {
                    val lats = favorites.joinToString(",") { String.format(Locale.US, "%.4f", it.latitude) }
                    val lons = favorites.joinToString(",") { String.format(Locale.US, "%.4f", it.longitude) }
                    ProWeatherNetwork.proForecastApi.getFavoritesBatch(lats, lons)
                }
            }.getOrDefault(emptyList())

            val dateParser = SimpleDateFormat("yyyy-MM-dd", Locale.US)

            favorites.mapIndexedNotNull { idx, place ->
                val res = responses.getOrNull(idx) ?: return@mapIndexedNotNull null
                val curTemp = res.current?.temperature2m ?: return@mapIndexedNotNull null
                val curCode = res.current.weatherCode ?: 0
                val dailyTimes = res.daily?.time.orEmpty()
                val dailyMax = res.daily?.temperature2mMax.orEmpty()
                val dailyRain = res.daily?.precipitationProbabilityMax.orEmpty()
                val dailyCodes = res.daily?.weatherCode.orEmpty()

                var targetIdx = 0
                var weekendLabel = "Wochenende"
                for (d in dailyTimes.indices) {
                    val parsed = runCatching { dateParser.parse(dailyTimes[d]) }.getOrNull() ?: continue
                    val cal = Calendar.getInstance().apply { time = parsed }
                    val dow = cal.get(Calendar.DAY_OF_WEEK)
                    if (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY) {
                        targetIdx = d
                        weekendLabel = if (dow == Calendar.SATURDAY) "Samstag" else "Sonntag"
                        break
                    }
                }
                if (targetIdx == 0 && dailyTimes.size > 1) {
                    targetIdx = 1
                    weekendLabel = "Morgen"
                }

                val wkMax = dailyMax.getOrNull(targetIdx) ?: curTemp
                val wkRain = dailyRain.getOrNull(targetIdx) ?: 20
                val wkCode = dailyCodes.getOrNull(targetIdx) ?: curCode

                val sunBonus = when (wkCode) {
                    0, 1 -> 28
                    2 -> 18
                    3 -> 8
                    else -> 0
                }
                val tempScore = ((wkMax + 5.0) * 2.2).roundToInt().coerceIn(0, 40)
                val rainPenalty = (wkRain * 0.65).roundToInt()
                val score = (32 + sunBonus + tempScore - rainPenalty).coerceIn(5, 100)

                FavoritePlaceWeather(
                    place = place,
                    currentTempC = curTemp,
                    currentWeatherCode = curCode,
                    weekendMaxTempC = wkMax,
                    weekendRainChance = wkRain,
                    weekendWeatherCode = wkCode,
                    weekendLabel = weekendLabel,
                    weekendScore = score
                )
            }
        }

    private fun isWetCode(code: Int): Boolean =
        (code in 51..67) || (code in 71..77) || (code in 80..86) || (code in 95..99)

    private fun clothingTipForTemp(tempC: Double, wet: Boolean): String = when {
        wet && tempC <= 3.0 -> "Wasserdichte Winterjacke, Mütze & griffige Schuhe"
        wet && tempC <= 14.0 -> "Regenjacke oder Schirm & Übergangsjacke"
        wet -> "Leichter Regenschutz / Schirm einpacken"
        tempC <= 0.0 -> "Dicke Winterjacke, Mütze, Schal & Handschuhe"
        tempC <= 7.0 -> "Warme Jacke & Schal (Zwiebellook)"
        tempC <= 15.0 -> "Übergangsjacke oder warmer Hoodie"
        tempC <= 22.0 -> "Pullover oder T-Shirt mit leichter Jacke"
        else -> "Luftige Sommerkleidung & Sonnenbrille"
    }

    private fun computeDryWindow(snapshot: WeatherSnapshot): DryWindowInfo {
        val hours = snapshot.hourlyForecast
        if (hours.isEmpty()) {
            return DryWindowInfo(
                startLabel = "Jetzt",
                endLabel = "+3 Std.",
                durationHours = 3,
                avgTempC = snapshot.currentTempC,
                maxRainChance = snapshot.currentRainChance,
                isAllDayDry = snapshot.currentRainChance <= 20,
                clothingTip = clothingTipForTemp(snapshot.currentTempC, snapshot.currentRainChance > 30),
                summary = "Aktuell trocken – gutes Zeitfenster zum Rausgehen."
            )
        }

        val dryFlags = hours.map { it.precipitationChance <= 22 && !isWetCode(it.weatherCode) }
        val allDry = dryFlags.all { it }

        if (allDry) {
            // Pick the mildest 4-hour daylight/waking stretch
            var bestStart = 0
            var bestAvg = Double.NEGATIVE_INFINITY
            val span = min(4, hours.size)
            for (i in 0..(hours.size - span)) {
                val slice = hours.subList(i, i + span)
                val dayBonus = slice.count { it.isDay } * 1.2
                val avg = slice.map { it.temperatureC }.average() + dayBonus
                if (avg > bestAvg) {
                    bestAvg = avg
                    bestStart = i
                }
            }
            val bestSlice = hours.subList(bestStart, bestStart + span)
            val avgT = bestSlice.map { it.temperatureC }.average()
            val startLbl = bestSlice.first().hourLabel
            val endLbl = hours.getOrNull(bestStart + span)?.hourLabel ?: bestSlice.last().hourLabel
            return DryWindowInfo(
                startLabel = startLbl,
                endLabel = endLbl,
                durationHours = span,
                avgTempC = avgT,
                maxRainChance = bestSlice.maxOf { it.precipitationChance },
                isAllDayDry = true,
                clothingTip = clothingTipForTemp(avgT, false),
                summary = "Die nächsten 24 Std. komplett trocken! Mildeste Phase: $startLbl – $endLbl Uhr."
            )
        }

        // Find longest contiguous dry run (preferring daytime if tied)
        var bestStart = -1
        var bestLen = 0
        var bestDayCount = -1
        var curStart = -1
        for (i in dryFlags.indices) {
            if (dryFlags[i]) {
                if (curStart == -1) curStart = i
                val len = i - curStart + 1
                val dayCount = hours.subList(curStart, i + 1).count { it.isDay }
                if (len > bestLen || (len == bestLen && dayCount > bestDayCount)) {
                    bestLen = len
                    bestStart = curStart
                    bestDayCount = dayCount
                }
            } else {
                curStart = -1
            }
        }

        if (bestStart >= 0 && bestLen >= 1) {
            val slice = hours.subList(bestStart, bestStart + bestLen)
            val avgT = slice.map { it.temperatureC }.average()
            val startLbl = slice.first().hourLabel
            val endLbl = hours.getOrNull(bestStart + bestLen)?.hourLabel ?: slice.last().hourLabel
            val maxR = slice.maxOf { it.precipitationChance }
            return DryWindowInfo(
                startLabel = startLbl,
                endLabel = endLbl,
                durationHours = bestLen,
                avgTempC = avgT,
                maxRainChance = maxR,
                isAllDayDry = false,
                clothingTip = clothingTipForTemp(avgT, false),
                summary = "Beste trockene Lücke: $startLbl – $endLbl Uhr ($bestLen Std. trocken, max. $maxR% Regen)."
            )
        }

        // Rainy all 24h -> pick lowest-rain hour
        val leastWetIdx = hours.indices.minByOrNull { hours[it].precipitationChance } ?: 0
        val pt = hours[leastWetIdx]
        val endLbl = hours.getOrNull(leastWetIdx + 1)?.hourLabel ?: pt.hourLabel
        return DryWindowInfo(
            startLabel = pt.hourLabel,
            endLabel = endLbl,
            durationHours = 1,
            avgTempC = pt.temperatureC,
            maxRainChance = pt.precipitationChance,
            isAllDayDry = false,
            clothingTip = clothingTipForTemp(pt.temperatureC, true),
            summary = "Kaum echte Regenpause – beste Mini-Lücke um ${pt.hourLabel} Uhr (${pt.precipitationChance}% Risiko)."
        )
    }

    private fun computeIceScraperRisk(snapshot: WeatherSnapshot): IceScraperRisk {
        val hours = snapshot.hourlyForecast
        val nightHours = hours.filter { !it.isDay }.ifEmpty { hours }
        val minTemp = min(snapshot.todayLowC, nightHours.minOfOrNull { it.temperatureC } ?: snapshot.currentTempC)
        val minSpread = nightHours.minOfOrNull { abs(it.temperatureC - it.dewPointC) } ?: 3.5
        val hadWet = nightHours.any { it.precipitationChance >= 35 || isWetCode(it.weatherCode) }

        return when {
            minTemp <= 0.5 && (minSpread <= 2.4 || hadWet || snapshot.humidityPercent >= 78) -> IceScraperRisk(
                levelLabel = "Sicher Eiskratzen!",
                severity = 2,
                extraMinutes = 7,
                minNightTempC = minTemp,
                minDewSpreadC = minSpread,
                advice = "Nachtfrost (${minTemp.roundToInt()}°C) + feuchte Luft: Morgen früh ca. 7 Min. fürs Eiskratzen & Glatteis einplanen."
            )
            minTemp <= 2.2 && (minSpread <= 2.8 || snapshot.humidityPercent >= 80) -> IceScraperRisk(
                levelLabel = "Reif & Glätte möglich",
                severity = 1,
                extraMinutes = 3,
                minNightTempC = minTemp,
                minDewSpreadC = minSpread,
                advice = "Tiefstwert ${minTemp.roundToInt()}°C nahe Taupunkt: Autoscheiben können morgens leicht vereist sein."
            )
            else -> IceScraperRisk(
                levelLabel = "Kein Eiskratzen",
                severity = 0,
                extraMinutes = 0,
                minNightTempC = minTemp,
                minDewSpreadC = minSpread,
                advice = "Freie Scheiben erwartet (Tiefstwert ${minTemp.roundToInt()}°C) – direkt losfahren."
            )
        }
    }

    private fun computeBioweatherPressure(snapshot: WeatherSnapshot): BioweatherPressureInfo {
        val pressures = snapshot.hourlyForecast.map { it.pressureHpa }.ifEmpty { listOf(snapshot.pressureHpa.toDouble()) }
        val first = pressures.first()
        val maxP = pressures.maxOrNull() ?: first
        val minP = pressures.minOrNull() ?: first
        val swing = (maxP - minP).roundToInt()
        val endDelta = (pressures.last() - first)
        val trend = when {
            endDelta <= -3.0 -> "Fallend (${endDelta.roundToInt()} hPa)"
            endDelta >= 3.0 -> "Steigend (+${endDelta.roundToInt()} hPa)"
            else -> "Stabil"
        }

        return when {
            swing >= 8 -> BioweatherPressureInfo(
                swingHpa = swing,
                trendLabel = trend,
                riskLabel = "Stark spürbar",
                severity = 2,
                advice = "Deutlicher Luftdruck-Umschwung (Δ $swing hPa in 24 h): Häufiger Auslöser für Wetter-Kopfschmerz & Müdigkeit – viel trinken!"
            )
            swing >= 4 -> BioweatherPressureInfo(
                swingHpa = swing,
                trendLabel = trend,
                riskLabel = "Leicht spürbar",
                severity = 1,
                advice = "Mäßige Druckänderung (Δ $swing hPa): Sensible Personen können leichte Wetterfühligkeit merken."
            )
            else -> BioweatherPressureInfo(
                swingHpa = swing,
                trendLabel = trend,
                riskLabel = "Sehr ruhig",
                severity = 0,
                advice = "Stabiler Luftdruck (Δ $swing hPa) – ideale, entspannte Bedingungen für Kreislauf & Kopf."
            )
        }
    }

    private fun computeForecastConfidence(
        snapshot: WeatherSnapshot,
        models: MultiModelResponse?
    ): ForecastConfidenceInfo {
        val freezing = snapshot.hourlyForecast.firstOrNull()?.freezingLevelMeters ?: 1500
        val snowline = max(0, freezing - 300)
        val snowlineLabel = if (snowline <= 350) "Bis ins Tal (~${snowline} m)" else "ab ca. ${snowline} m"

        val times = models?.hourly?.time.orEmpty()
        val nowHourIso = SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US).format(Date())
        val startIdx = times.indexOfFirst { it.startsWith(nowHourIso) }.coerceAtLeast(0)

        val tIconAll = models?.hourly?.tempIcon.orEmpty()
        val tEcmwfAll = models?.hourly?.tempEcmwf.orEmpty()
        val tAromeAll = models?.hourly?.tempArome.orEmpty()
        val pIconAll = models?.hourly?.precipIcon.orEmpty()
        val pEcmwfAll = models?.hourly?.precipEcmwf.orEmpty()
        val pAromeAll = models?.hourly?.precipArome.orEmpty()
        val rIconAll = models?.hourly?.rainIcon.orEmpty()
        val rEcmwfAll = models?.hourly?.rainEcmwf.orEmpty()

        val horizon = min(36, max(0, times.size - startIdx))
        val series = mutableListOf<ModelComparisonPoint>()
        var tempSpreadSum = 0.0
        var tempSpreadCount = 0
        var rainDiffSum = 0.0
        var rainDiffCount = 0
        var iconRain24 = 0.0
        var ecmwfRain24 = 0.0
        var aromeRain24 = 0.0

        for (offset in 0 until horizon) {
            val idx = startIdx + offset
            val label = if (offset == 0) {
                "Jetzt"
            } else {
                times.getOrNull(idx)?.substringAfter("T")?.take(5) ?: "+${offset}h"
            }
            val ti = tIconAll.getOrNull(idx)
            val te = tEcmwfAll.getOrNull(idx)
            val ta = tAromeAll.getOrNull(idx)
            val pi = (pIconAll.getOrNull(idx) ?: 0.0).coerceAtLeast(0.0)
            val pe = (pEcmwfAll.getOrNull(idx) ?: 0.0).coerceAtLeast(0.0)
            val pa = (pAromeAll.getOrNull(idx) ?: 0.0).coerceAtLeast(0.0)

            val incaMatch = if (snapshot.isGeoSphereActive && offset in 0..3) {
                val targetMin = offset * 60
                snapshot.geoSphereSteps.minByOrNull { abs(it.minutesAhead - targetMin) }
                    ?.takeIf { abs(it.minutesAhead - targetMin) <= 35 }
                    ?.tempC
            } else null

            series.add(
                ModelComparisonPoint(
                    hourLabel = label,
                    iconTempC = ti,
                    ecmwfTempC = te,
                    aromeTempC = ta,
                    incaTempC = incaMatch,
                    iconPrecipMm = pi,
                    ecmwfPrecipMm = pe,
                    aromePrecipMm = pa
                )
            )

            if (offset < 24) {
                iconRain24 += pi
                ecmwfRain24 += pe
                aromeRain24 += pa

                val temps = listOfNotNull(ti, te, ta)
                if (temps.size >= 2) {
                    tempSpreadSum += (temps.max() - temps.min())
                    tempSpreadCount++
                }
                val ri = rIconAll.getOrNull(idx)
                val re = rEcmwfAll.getOrNull(idx)
                if (ri != null && re != null) {
                    rainDiffSum += abs(ri - re)
                    rainDiffCount++
                }
            }
        }

        val iconCur = series.firstOrNull()?.iconTempC
        val ecmwfCur = series.firstOrNull()?.ecmwfTempC
        val aromeCur = series.firstOrNull()?.aromeTempC
        val geoCur = snapshot.geoSphereSteps.firstOrNull()?.tempC

        val rainTotals = listOf(iconRain24, ecmwfRain24, aromeRain24)
        val maxRain24 = rainTotals.maxOrNull() ?: 0.0
        val minRain24 = rainTotals.minOrNull() ?: 0.0
        val rainSpreadMm = maxRain24 - minRain24

        val confidence = if (tempSpreadCount > 0) {
            val meanTempSpread = tempSpreadSum / tempSpreadCount
            val meanRainDiff = if (rainDiffCount > 0) rainDiffSum / rainDiffCount else 6.0
            val rainMmPenalty = min(22.0, rainSpreadMm * 3.2)
            val geoBonus = if (geoCur != null) 4 else 0
            (98.0 - meanTempSpread * 6.5 - meanRainDiff * 0.24 - rainMmPenalty + geoBonus)
                .roundToInt()
                .coerceIn(42, 98)
        } else {
            if (snapshot.isGeoSphereActive) 91 else 84
        }

        val rating = when {
            confidence >= 86 -> "Sehr sicher"
            confidence >= 70 -> "Solide Prognose"
            else -> "Modelle uneinig"
        }

        fun fmtMm(v: Double): String = String.format(Locale.GERMAN, "%.1f mm", v)

        val (verdictHeadline, verdictDetail) = when {
            maxRain24 < 0.6 && confidence >= 82 -> {
                "Alle Modelle einig · Bleibt trocken" to
                    "ICON-D2, ECMWF und AROME rechnen die nächsten 24 Std. mit trockenem Wetter."
            }
            minRain24 >= 1.5 && confidence >= 78 -> {
                "Modelle einig · Regen sicher" to
                    "Alle Modelle sehen Niederschlag (ICON ${fmtMm(iconRain24)} · ECMWF ${fmtMm(ecmwfRain24)} · AROME ${fmtMm(aromeRain24)})."
            }
            rainSpreadMm >= 2.0 -> {
                "Achtung: Modelle widersprechen sich" to
                    "24h-Regen: ICON-D2 ${fmtMm(iconRain24)}, ECMWF ${fmtMm(ecmwfRain24)}, AROME ${fmtMm(aromeRain24)} – lieber Schirm einpacken."
            }
            confidence >= 84 -> {
                "Hohe Einigkeit bei Temperatur & Trend" to
                    "Kurzfrist (ICON-D2/AROME) und Großwetter (ECMWF) liegen eng beieinander."
            }
            else -> {
                "Leichte Abweichungen zwischen Modellen" to
                    "Lokalmodelle (ICON-D2/AROME) und ECMWF weichen etwas ab – vor dem Losgehen kurz Radar prüfen."
            }
        }

        return ForecastConfidenceInfo(
            confidencePercent = confidence,
            ratingLabel = rating,
            iconTempC = iconCur,
            ecmwfTempC = ecmwfCur,
            aromeTempC = aromeCur,
            geoSphereTempC = geoCur ?: if (!snapshot.isInsideAustria) (iconCur ?: snapshot.currentTempC) else null,
            regionalModelLabel = snapshot.regionalModelShortLabel,
            iconRain24hMm = iconRain24,
            ecmwfRain24hMm = ecmwfRain24,
            aromeRain24hMm = aromeRain24,
            verdictHeadline = verdictHeadline,
            verdictDetail = verdictDetail,
            hourlySeries = series,
            isGeoSphereIncaActive = snapshot.isGeoSphereActive,
            freezingLevelMeters = freezing,
            snowlineMeters = snowline,
            snowlineLabel = snowlineLabel
        )
    }

    private fun mapAirQuality(res: AirQualityResponse?): AirQualityPollenInfo? {
        val cur = res?.current ?: return null
        val aqi = cur.europeanAqi ?: 22
        val label = when {
            aqi <= 20 -> "Sehr gut"
            aqi <= 40 -> "Gut"
            aqi <= 60 -> "Mäßig"
            aqi <= 80 -> "Schlecht"
            else -> "Sehr schlecht"
        }
        return AirQualityPollenInfo(
            europeanAqi = aqi,
            ratingLabel = label,
            pm25 = cur.pm25 ?: 4.0,
            pm10 = cur.pm10 ?: 8.0,
            ozone = cur.ozone ?: 35.0,
            no2 = cur.nitrogenDioxide ?: 8.0,
            birchPollen = cur.birchPollen ?: 0.0,
            grassPollen = cur.grassPollen ?: 0.0,
            alderPollen = cur.alderPollen ?: 0.0,
            ragweedPollen = cur.ragweedPollen ?: 0.0
        )
    }

    private fun shiftHm(hm: String, deltaMinutes: Int): String {
        val parts = hm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 7
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val total = ((h * 60 + m + deltaMinutes) % 1440 + 1440) % 1440
        return String.format(Locale.US, "%02d:%02d", total / 60, total % 60)
    }

    private fun computeMoonIllumination(): Pair<String, Int> {
        val synodic = 29.53058867
        val refMs = 947182440000L // 2000-01-06 18:14 UTC known new moon
        val days = (System.currentTimeMillis() - refMs) / 86400000.0
        val age = ((days % synodic) + synodic) % synodic
        val frac = age / synodic
        val illum = ((1.0 - cos(frac * 2.0 * Math.PI)) * 50.0).roundToInt().coerceIn(0, 100)
        val label = when {
            frac < 0.04 || frac > 0.96 -> "Neumond"
            frac < 0.22 -> "Zun. Sichel"
            frac < 0.29 -> "Erstes Viertel"
            frac < 0.46 -> "Zun. Mond"
            frac < 0.54 -> "Vollmond"
            frac < 0.72 -> "Abn. Mond"
            frac < 0.79 -> "Letztes Viertel"
            else -> "Abn. Sichel"
        }
        return label to illum
    }

    private fun computeSkyAndHistory(
        snapshot: WeatherSnapshot,
        history: HistoricalArchiveResponse?,
        lastYearDateLabel: String
    ): SkyAndHistoryInfo {
        val morningGold = "${snapshot.sunriseLabel} – ${shiftHm(snapshot.sunriseLabel, 50)}"
        val eveningGold = "${shiftHm(snapshot.sunsetLabel, -55)} – ${snapshot.sunsetLabel}"

        val nightHours = snapshot.hourlyForecast.filter { !it.isDay }.ifEmpty { snapshot.hourlyForecast }
        val tonightClouds = nightHours.map { it.cloudCoverPercent }.average().roundToInt().coerceIn(0, 100)
        val visKm = (snapshot.hourlyForecast.firstOrNull()?.visibilityMeters ?: 18000.0) / 1000.0

        val (moonLabel, moonIllum) = computeMoonIllumination()
        val cloudScore = (100 - tonightClouds) * 0.70
        val darkMoonScore = (100 - moonIllum) * 0.18
        val visScore = min(100.0, visKm * 5.0) * 0.12
        val starScore = (cloudScore + darkMoonScore + visScore).roundToInt().coerceIn(5, 100)
        val starLabel = when {
            starScore >= 78 -> "Traumhaft klar"
            starScore >= 52 -> "Gut sichtbar"
            starScore >= 30 -> "Teils verdeckt"
            else -> "Bedeckt"
        }

        val lastMax = history?.daily?.temperature2mMax?.firstOrNull()
        val lastMin = history?.daily?.temperature2mMin?.firstOrNull()
        val delta = if (lastMax != null) snapshot.todayHighC - lastMax else null

        return SkyAndHistoryInfo(
            morningGoldenHour = morningGold,
            eveningGoldenHour = eveningGold,
            stargazingScore = starScore,
            stargazingLabel = starLabel,
            tonightCloudCover = tonightClouds,
            visibilityKm = visKm,
            moonPhaseLabel = moonLabel,
            moonIlluminationPercent = moonIllum,
            lastYearDateLabel = if (lastMax != null) lastYearDateLabel else null,
            lastYearMaxC = lastMax,
            lastYearMinC = lastMin,
            tempDeltaVsLastYearC = delta
        )
    }
}
