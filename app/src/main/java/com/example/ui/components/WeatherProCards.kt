package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AirQualityPollenInfo
import com.example.data.model.BioweatherPressureInfo
import com.example.data.model.DryWindowInfo
import com.example.data.model.FavoritePlace
import com.example.data.model.FavoritePlaceWeather
import com.example.data.model.ForecastConfidenceInfo
import com.example.data.model.IceScraperRisk
import com.example.data.model.RouteWeatherUiState
import com.example.data.model.SkyAndHistoryInfo
import com.example.data.model.ViewDisplaySettings
import com.example.data.model.WeatherProInsights
import com.example.data.model.formatTemperature
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MistSilver
import com.example.ui.theme.RainAqua
import com.example.ui.theme.SunGold
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun TravelSuiteSection(
    currentLocationName: String,
    favoritePlaces: List<FavoritePlace>,
    favoritesWeather: List<FavoritePlaceWeather>,
    routeWeather: RouteWeatherUiState,
    useFahrenheit: Boolean,
    viewSettings: ViewDisplaySettings = ViewDisplaySettings(),
    onToggleCurrentFavorite: () -> Unit,
    onAddFavoriteByQuery: (String) -> Unit,
    onSelectFavorite: (FavoritePlace) -> Unit,
    onRemoveFavorite: (FavoritePlace) -> Unit,
    onRouteStartChange: (String) -> Unit,
    onRouteEndChange: (String) -> Unit,
    onSwapRoute: () -> Unit,
    onSelectRouteDepartOffset: (Int) -> Unit,
    onQuickCheckRouteTo: (String) -> Unit,
    onCheckRouteWeather: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (viewSettings.showRoute) {
            RouteWeatherCard(
                routeState = routeWeather,
                currentLocationName = currentLocationName,
                favoritePlaces = favoritePlaces,
                useFahrenheit = useFahrenheit,
                onStartChange = onRouteStartChange,
                onEndChange = onRouteEndChange,
                onSwap = onSwapRoute,
                onSelectDepartOffset = onSelectRouteDepartOffset,
                onQuickPickDestination = onQuickCheckRouteTo,
                onCheckRoute = onCheckRouteWeather
            )
        }
        if (viewSettings.showFavorites && favoritesWeather.isNotEmpty()) {
            val isCurrentSaved = favoritePlaces.any { it.name.equals(currentLocationName, ignoreCase = true) }
            FavoritesWeekendCard(
                items = favoritesWeather,
                isCurrentSaved = isCurrentSaved,
                useFahrenheit = useFahrenheit,
                onToggleCurrentFavorite = onToggleCurrentFavorite,
                onAddFavoriteByQuery = onAddFavoriteByQuery,
                onSelectFavorite = onSelectFavorite,
                onRemoveFavorite = onRemoveFavorite
            )
        }
    }
}

@Composable
fun ModelsDetailSuiteSection(
    insights: WeatherProInsights?,
    useFahrenheit: Boolean,
    viewSettings: ViewDisplaySettings = ViewDisplaySettings(),
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (insights != null) {
            if (viewSettings.showConfidence) {
                MultiModelComparisonCard(
                    confidence = insights.confidence,
                    useFahrenheit = useFahrenheit
                )
            }
            if (viewSettings.showDryWindow) {
                DryWindowFinderCard(
                    info = insights.dryWindow,
                    useFahrenheit = useFahrenheit
                )
            }
            if (viewSettings.showIceBio) {
                IceAndBioweatherCard(
                    ice = insights.iceScraper,
                    bio = insights.bioweather
                )
            }
            if (viewSettings.showAirQuality && insights.airQuality != null) {
                AirQualityPollenCard(aq = insights.airQuality)
            }
            if (viewSettings.showSkyHistory) {
                SkyAndHistoryCard(
                    info = insights.skyAndHistory,
                    useFahrenheit = useFahrenheit
                )
            }
        }
    }
}

@Composable
fun WeatherProSuiteSection(
    insights: WeatherProInsights?,
    currentLocationName: String,
    favoritePlaces: List<FavoritePlace>,
    favoritesWeather: List<FavoritePlaceWeather>,
    routeWeather: RouteWeatherUiState,
    useFahrenheit: Boolean,
    viewSettings: ViewDisplaySettings = ViewDisplaySettings(),
    onToggleCurrentFavorite: () -> Unit,
    onAddFavoriteByQuery: (String) -> Unit,
    onSelectFavorite: (FavoritePlace) -> Unit,
    onRemoveFavorite: (FavoritePlace) -> Unit,
    onRouteStartChange: (String) -> Unit,
    onRouteEndChange: (String) -> Unit,
    onSwapRoute: () -> Unit,
    onSelectRouteDepartOffset: (Int) -> Unit,
    onQuickCheckRouteTo: (String) -> Unit,
    onCheckRouteWeather: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ModelsDetailSuiteSection(
            insights = insights,
            useFahrenheit = useFahrenheit,
            viewSettings = viewSettings
        )
        TravelSuiteSection(
            currentLocationName = currentLocationName,
            favoritePlaces = favoritePlaces,
            favoritesWeather = favoritesWeather,
            routeWeather = routeWeather,
            useFahrenheit = useFahrenheit,
            viewSettings = viewSettings,
            onToggleCurrentFavorite = onToggleCurrentFavorite,
            onAddFavoriteByQuery = onAddFavoriteByQuery,
            onSelectFavorite = onSelectFavorite,
            onRemoveFavorite = onRemoveFavorite,
            onRouteStartChange = onRouteStartChange,
            onRouteEndChange = onRouteEndChange,
            onSwapRoute = onSwapRoute,
            onSelectRouteDepartOffset = onSelectRouteDepartOffset,
            onQuickCheckRouteTo = onQuickCheckRouteTo,
            onCheckRouteWeather = onCheckRouteWeather
        )
    }
}

@Composable
private fun ProBadgePill(text: String, accent: Color) {
    Surface(
        shape = CircleShape,
        color = accent.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = accent,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun DryWindowFinderCard(
    info: DryWindowInfo,
    useFahrenheit: Boolean
) {
    GlassWeatherCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pro_dry_window_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsWalk,
                        contentDescription = null,
                        tint = AuroraMint,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Beste trockene Lücke",
                        style = MaterialTheme.typography.titleMedium,
                        color = FrostWhite
                    )
                }
                ProBadgePill(
                    text = if (info.isAllDayDry) "24h trocken" else "${info.durationHours} Std. trocken",
                    accent = AuroraMint
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AuroraMint.copy(alpha = 0.13f),
                border = BorderStroke(1.dp, AuroraMint.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${info.startLabel} – ${info.endLabel} Uhr · Ø ${formatTemperature(info.avgTempC, useFahrenheit)}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = FrostWhite
                    )
                    Text(
                        text = info.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MistSilver
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0x18FFFFFF),
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Text(
                    text = "Kleidungstipp: ${info.clothingTip}",
                    style = MaterialTheme.typography.labelMedium,
                    color = FrostWhite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
        }
    }
}

@Composable
private fun IceAndBioweatherCard(
    ice: IceScraperRisk,
    bio: BioweatherPressureInfo
) {
    val iceColor = when (ice.severity) {
        2 -> Color(0xFFF87171)
        1 -> SunGold
        else -> AuroraMint
    }
    val bioColor = when (bio.severity) {
        2 -> Color(0xFFF87171)
        1 -> SunGold
        else -> AuroraMint
    }

    GlassWeatherCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pro_ice_bioweather_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AcUnit,
                    contentDescription = null,
                    tint = RainAqua,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Auto-Eiskratz & Biowetter",
                    style = MaterialTheme.typography.titleMedium,
                    color = FrostWhite
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0x14FFFFFF),
                    border = BorderStroke(1.dp, iceColor.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Morgen früh", style = MaterialTheme.typography.labelSmall, color = MistSilver)
                            ProBadgePill(
                                text = if (ice.extraMinutes > 0) "+${ice.extraMinutes} Min." else "Frei",
                                accent = iceColor
                            )
                        }
                        Text(
                            text = ice.levelLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = FrostWhite
                        )
                        Text(
                            text = ice.advice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MistSilver
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0x14FFFFFF),
                    border = BorderStroke(1.dp, bioColor.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Luftdruck", style = MaterialTheme.typography.labelSmall, color = MistSilver)
                            ProBadgePill(text = "Δ ${bio.swingHpa} hPa", accent = bioColor)
                        }
                        Text(
                            text = bio.riskLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = FrostWhite
                        )
                        Text(
                            text = bio.advice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MistSilver
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfidenceAndSnowlineCard(
    confidence: ForecastConfidenceInfo,
    useFahrenheit: Boolean
) {
    val barColor = when {
        confidence.confidencePercent >= 82 -> AuroraMint
        confidence.confidencePercent >= 68 -> SunGold
        else -> Color(0xFFF87171)
    }

    GlassWeatherCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pro_confidence_snowline_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = barColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Prognose-Sicherheit & Schnee",
                        style = MaterialTheme.typography.titleMedium,
                        color = FrostWhite
                    )
                }
                ProBadgePill("${confidence.confidencePercent}% · ${confidence.ratingLabel}", barColor)
            }

            // Confidence bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(Color(0x22FFFFFF))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((confidence.confidencePercent / 100f).coerceIn(0.1f, 1f))
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(RainAqua, barColor)))
                )
            }

            // Model comparison row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModelMiniChip(
                    label = "ICON",
                    value = confidence.iconTempC?.let { formatTemperature(it, useFahrenheit) } ?: "—",
                    modifier = Modifier.weight(1f)
                )
                ModelMiniChip(
                    label = "ECMWF",
                    value = confidence.ecmwfTempC?.let { formatTemperature(it, useFahrenheit) } ?: "—",
                    modifier = Modifier.weight(1f)
                )
                ModelMiniChip(
                    label = confidence.regionalModelLabel,
                    value = confidence.geoSphereTempC?.let { formatTemperature(it, useFahrenheit) } ?: "—",
                    modifier = Modifier.weight(1f)
                )
            }

            // Snowline & Freezing level
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0x14FFFFFF),
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Schneefallgrenze", style = MaterialTheme.typography.labelSmall, color = MistSilver)
                        Text(
                            text = confidence.snowlineLabel,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = FrostWhite
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0x14FFFFFF),
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Nullgradgrenze", style = MaterialTheme.typography.labelSmall, color = MistSilver)
                        Text(
                            text = "${confidence.freezingLevelMeters} m",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = FrostWhite
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelMiniChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color(0x18FFFFFF),
        border = BorderStroke(1.dp, GlassBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MistSilver)
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = FrostWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AirQualityPollenCard(aq: AirQualityPollenInfo) {
    val aqiColor = when {
        aq.europeanAqi <= 25 -> AuroraMint
        aq.europeanAqi <= 50 -> RainAqua
        aq.europeanAqi <= 75 -> SunGold
        else -> Color(0xFFF87171)
    }

    fun pollenText(v: Double): String = when {
        v <= 0.5 -> "Keine"
        v < 15.0 -> "Gering (${v.roundToInt()})"
        v < 50.0 -> "Mäßig (${v.roundToInt()})"
        else -> "Stark (${v.roundToInt()})"
    }

    GlassWeatherCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pro_air_quality_pollen_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Air,
                        contentDescription = null,
                        tint = aqiColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Luftqualität & Pollen-Radar",
                        style = MaterialTheme.typography.titleMedium,
                        color = FrostWhite
                    )
                }
                ProBadgePill("EAQI ${aq.europeanAqi} · ${aq.ratingLabel}", aqiColor)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModelMiniChip("PM2.5", "${aq.pm25.roundToInt()} µg", Modifier.weight(1f))
                ModelMiniChip("PM10", "${aq.pm10.roundToInt()} µg", Modifier.weight(1f))
                ModelMiniChip("Ozon", "${aq.ozone.roundToInt()} µg", Modifier.weight(1f))
                ModelMiniChip("NO₂", "${aq.no2.roundToInt()} µg", Modifier.weight(1f))
            }

            Text(
                text = if (aq.maxPollen <= 0.5) "Pollenflug: Aktuell keine Belastung" else "Live-Pollenbelastung (Körner/m³)",
                style = MaterialTheme.typography.labelMedium,
                color = MistSilver
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModelMiniChip("Birke", pollenText(aq.birchPollen), Modifier.weight(1f))
                ModelMiniChip("Gräser", pollenText(aq.grassPollen), Modifier.weight(1f))
                ModelMiniChip("Erle", pollenText(aq.alderPollen), Modifier.weight(1f))
                ModelMiniChip("Ambrosia", pollenText(aq.ragweedPollen), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SkyAndHistoryCard(
    info: SkyAndHistoryInfo,
    useFahrenheit: Boolean
) {
    val starColor = when {
        info.stargazingScore >= 65 -> AuroraMint
        info.stargazingScore >= 35 -> SunGold
        else -> MistSilver
    }

    GlassWeatherCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pro_sky_history_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NightsStay,
                        contentDescription = null,
                        tint = Color(0xFFA78BFA),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Himmel, Licht & Zeitreise",
                        style = MaterialTheme.typography.titleMedium,
                        color = FrostWhite
                    )
                }
                ProBadgePill("Sterne ${info.stargazingScore}%", starColor)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0x14FFFFFF),
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.WbTwilight, null, tint = SunGold, modifier = Modifier.size(15.dp))
                            Text("Goldene Stunde", style = MaterialTheme.typography.labelSmall, color = MistSilver)
                        }
                        Text(
                            text = info.eveningGoldenHour,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = FrostWhite
                        )
                        Text(
                            text = "Morgens: ${info.morningGoldenHour}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MistSilver
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0x14FFFFFF),
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Sternengucker", style = MaterialTheme.typography.labelSmall, color = MistSilver)
                        Text(
                            text = info.stargazingLabel,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = FrostWhite
                        )
                        Text(
                            text = "${info.tonightCloudCover}% Wolken · ${info.visibilityKm.roundToInt()} km · ${info.moonPhaseLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MistSilver
                        )
                    }
                }
            }

            if (info.lastYearDateLabel != null && info.lastYearMaxC != null && info.lastYearMinC != null) {
                val delta = info.tempDeltaVsLastYearC?.roundToInt() ?: 0
                val deltaText = when {
                    delta == 0 -> "genau so warm wie letztes Jahr"
                    delta > 0 -> "${delta}° wärmer als vor 1 Jahr"
                    else -> "${abs(delta)}° kälter als vor 1 Jahr"
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0x18FFFFFF),
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.History, null, tint = RainAqua, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Heute vor 1 Jahr (${info.lastYearDateLabel}): ${formatTemperature(info.lastYearMaxC, useFahrenheit)} / ${formatTemperature(info.lastYearMinC, useFahrenheit)} – heute $deltaText.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FrostWhite
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoritesWeekendCard(
    items: List<FavoritePlaceWeather>,
    isCurrentSaved: Boolean,
    useFahrenheit: Boolean,
    onToggleCurrentFavorite: () -> Unit,
    onAddFavoriteByQuery: (String) -> Unit,
    onSelectFavorite: (FavoritePlace) -> Unit,
    onRemoveFavorite: (FavoritePlace) -> Unit
) {
    val winner = items.maxByOrNull { it.weekendScore } ?: return
    var quickPlaceQuery by remember { mutableStateOf("") }

    GlassWeatherCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pro_favorites_weekend_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Star, null, tint = SunGold, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Gespeicherte Orte & Wochenende",
                        style = MaterialTheme.typography.titleMedium,
                        color = FrostWhite
                    )
                }

                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onToggleCurrentFavorite)
                        .testTag("toggle_favorite_place_button"),
                    shape = CircleShape,
                    color = RainAqua.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, RainAqua.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isCurrentSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Aktuellen Ort als Favorit speichern",
                            tint = FrostWhite,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isCurrentSaved) "Gemerkt" else "+ Merken",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = FrostWhite
                        )
                    }
                }
            }

            // Direct inline "+ Weiteren Ort speichern" row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = quickPlaceQuery,
                    onValueChange = { quickPlaceQuery = it },
                    singleLine = true,
                    placeholder = { Text("Ort speichern (z. B. Klagenfurt, Berlin)…", color = MistSilver) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        if (quickPlaceQuery.trim().length >= 2) {
                            onAddFavoriteByQuery(quickPlaceQuery)
                            quickPlaceQuery = ""
                        }
                    }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = FrostWhite,
                        unfocusedTextColor = FrostWhite,
                        focusedBorderColor = RainAqua,
                        unfocusedBorderColor = GlassBorder,
                        focusedContainerColor = Color(0x44081122),
                        unfocusedContainerColor = Color(0x44081122)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("favorite_quick_add_input")
                )

                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (quickPlaceQuery.trim().length >= 2) {
                                onAddFavoriteByQuery(quickPlaceQuery)
                                quickPlaceQuery = ""
                            }
                        }
                        .testTag("favorite_quick_add_button"),
                    shape = RoundedCornerShape(12.dp),
                    color = RainAqua.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, RainAqua.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "+ Ort",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = FrostWhite,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SunGold.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, SunGold.copy(alpha = 0.4f))
            ) {
                Text(
                    text = "Wochenend-Tipp (${winner.weekendLabel}): ${winner.place.name} · ${formatTemperature(winner.weekendMaxTempC, useFahrenheit)} · ${winner.weekendRainChance}% Regen",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFFFEF3C7),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }

            // 2-column grid of favorite places
            items.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { item ->
                        val isWinner = item.place.name == winner.place.name
                        val symbol = weatherSymbolFor(item.currentWeatherCode, true)
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(15.dp))
                                .clickable { onSelectFavorite(item.place) },
                            shape = RoundedCornerShape(15.dp),
                            color = if (isWinner) SunGold.copy(alpha = 0.11f) else Color(0x14FFFFFF),
                            border = BorderStroke(
                                1.dp,
                                if (isWinner) SunGold.copy(alpha = 0.5f) else GlassBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.place.name,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = FrostWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (items.size > 1) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "${item.place.name} entfernen",
                                            tint = MistSilver,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable { onRemoveFavorite(item.place) }
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(symbol.icon, null, tint = symbol.tint, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = formatTemperature(item.currentTempC, useFahrenheit),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = FrostWhite
                                    )
                                }
                                Text(
                                    text = "${item.weekendLabel}: ${formatTemperature(item.weekendMaxTempC, useFahrenheit)} · ${item.weekendRainChance}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MistSilver,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Box(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
