package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.WeatherAtmosphere
import com.example.data.model.WeatherSnapshot
import com.example.data.model.formatTemperature
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.LocalAtmosphereColors
import com.example.ui.theme.MistSilver
import com.example.ui.theme.RainAqua
import com.example.ui.theme.SnowIce
import com.example.ui.theme.SunGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WeatherHeroCard(
    snapshot: WeatherSnapshot,
    useFahrenheit: Boolean,
    modifier: Modifier = Modifier
) {
    val atmosphereColors = LocalAtmosphereColors.current
    val symbol = weatherSymbolFor(snapshot.weatherCode, snapshot.isDay)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("weather_hero_card"),
        shape = RoundedCornerShape(32.dp),
        color = atmosphereColors.cardTint,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 12.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Illustrated weather hero artwork with smooth crossfade
            Crossfade(
                targetState = snapshot.heroArtworkRes,
                animationSpec = tween(durationMillis = 650),
                label = "hero_artwork_crossfade",
                modifier = Modifier.matchParentSize()
            ) { drawableRes ->
                Image(
                    painter = painterResource(id = drawableRes),
                    contentDescription = stringResource(R.string.cd_weather_scene),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Atmospheric animated live particle overlay
            LiveWeatherCanvasOverlay(
                atmosphere = snapshot.atmosphere,
                modifier = Modifier.matchParentSize()
            )

            // Light editorial scrim: keeps illustration vivid and sharp while preserving contrast
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0x66060E1C),
                            0.36f to Color(0x12081224),
                            0.72f to Color(0x94081122),
                            1.0f to Color(0xE0070F1D)
                        )
                    )
            )

            // Foreground editorial content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 420.dp)
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top location, exact street line & condition pill
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f, fill = false),
                            shape = CircleShape,
                            color = Color(0x8A091326),
                            border = BorderStroke(1.dp, Color(0x40FFFFFF))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (snapshot.location.isGps) {
                                        Icons.Rounded.MyLocation
                                    } else {
                                        Icons.Rounded.Place
                                    },
                                    contentDescription = null,
                                    tint = atmosphereColors.accentPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = snapshot.location.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = FrostWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.size(8.dp))

                        Surface(
                            shape = CircleShape,
                            color = Color(0x8A091326),
                            border = BorderStroke(1.dp, Color(0x36FFFFFF))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = symbol.icon,
                                    contentDescription = null,
                                    tint = symbol.tint,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = snapshot.conditionLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FrostWhite,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (snapshot.location.region.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x78091326),
                            border = BorderStroke(1.dp, Color(0x28FFFFFF))
                        ) {
                            Text(
                                text = snapshot.location.region,
                                style = MaterialTheme.typography.labelMedium,
                                color = MistSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Bottom section: Peppy 24h Quote directly ABOVE the giant temperature
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    HeroWeatherQuoteOverlay(
                        snapshot = snapshot,
                        useFahrenheit = useFahrenheit
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = formatTemperature(snapshot.currentTempC, useFahrenheit),
                                style = MaterialTheme.typography.displayLarge,
                                color = FrostWhite,
                                modifier = Modifier.testTag("current_temperature_text")
                            )
                            if (snapshot.location.region.isNotBlank()) {
                                Text(
                                    text = snapshot.location.region,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MistSilver,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.label_high_low,
                                    formatTemperature(snapshot.todayHighC, useFahrenheit),
                                    formatTemperature(snapshot.todayLowC, useFahrenheit)
                                ),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = FrostWhite
                            )
                            Text(
                                text = stringResource(
                                    R.string.label_feels_like,
                                    formatTemperature(snapshot.feelsLikeC, useFahrenheit)
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MistSilver
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Compact live 2x2 micro-grid inside hero (Regenrisiko, Rel. Feuchte, Taupunkt, Aktualisiert)
                    val dewPointC = snapshot.hourlyForecast.firstOrNull { it.isCurrentHour }?.dewPointC
                        ?: snapshot.hourlyForecast.firstOrNull()?.dewPointC
                        ?: (snapshot.currentTempC - 3.0)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeroStatChip(
                                icon = Icons.Rounded.WaterDrop,
                                tint = RainAqua,
                                label = stringResource(R.string.hero_rain_chance_label),
                                value = "${snapshot.currentRainChance}%",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("hero_rain_chance_chip")
                            )
                            HeroStatChip(
                                icon = Icons.Rounded.WaterDrop,
                                tint = atmosphereColors.accentPrimary,
                                label = stringResource(R.string.hero_rel_humidity_label),
                                value = "${snapshot.humidityPercent}%",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("hero_rel_humidity_chip")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeroStatChip(
                                icon = Icons.Rounded.Thermostat,
                                tint = SnowIce,
                                label = stringResource(R.string.hero_dew_point_label),
                                value = formatTemperature(dewPointC, useFahrenheit),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("hero_dew_point_chip")
                            )
                            HeroStatChip(
                                icon = symbol.icon,
                                tint = SunGold,
                                label = stringResource(R.string.hero_updated_label),
                                value = snapshot.updatedAtLabel,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("hero_updated_chip")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color(0x780B1528),
        border = BorderStroke(1.dp, Color(0x28FFFFFF))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MistSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
}

@Composable
private fun LiveWeatherCanvasOverlay(
    atmosphere: WeatherAtmosphere,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "weather_particles")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particle_phase"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sun_pulse"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (atmosphere) {
            WeatherAtmosphere.SUNNY -> {
                val sunCenter = Offset(w * 0.62f, h * 0.24f)
                val maxR = w * 0.34f * pulse
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SunGold.copy(alpha = 0.30f),
                            SunGold.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = sunCenter,
                        radius = maxR
                    ),
                    radius = maxR,
                    center = sunCenter
                )
                // Floating golden dust motes
                for (i in 0 until 12) {
                    val x = ((i * 0.091f + phase * 0.08f) % 1f) * w
                    val y = ((i * 0.173f + sin((phase + i * 0.1f) * 2 * PI).toFloat() * 0.03f) % 0.65f) * h
                    drawCircle(
                        color = SunGold.copy(alpha = 0.28f),
                        radius = (2.5f + (i % 3) * 1.5f),
                        center = Offset(x, y.coerceAtLeast(10f))
                    )
                }
            }
            WeatherAtmosphere.RAIN_STORM -> {
                for (i in 0 until 34) {
                    val seedX = ((i * 37) % 100) / 100f
                    val speed = 1f + (i % 3) * 0.45f
                    val progress = (phase * speed + (i * 0.13f)) % 1f
                    val startX = (seedX * w) - progress * w * 0.12f
                    val startY = progress * (h + 80f) - 40f
                    val length = 26f + (i % 4) * 10f
                    drawLine(
                        color = RainAqua.copy(alpha = 0.32f),
                        start = Offset(startX, startY),
                        end = Offset(startX - length * 0.24f, startY + length),
                        strokeWidth = 2.2f,
                        cap = StrokeCap.Round
                    )
                }
            }
            WeatherAtmosphere.SNOW -> {
                for (i in 0 until 28) {
                    val seedX = ((i * 43) % 100) / 100f
                    val progress = (phase + i * 0.097f) % 1f
                    val sway = sin((progress * 2 * PI + i).toDouble()).toFloat() * 18f
                    val cx = seedX * w + sway
                    val cy = progress * h
                    drawCircle(
                        color = SnowIce.copy(alpha = 0.45f + (i % 3) * 0.15f),
                        radius = 2.5f + (i % 4) * 1.3f,
                        center = Offset(cx, cy)
                    )
                }
            }
            WeatherAtmosphere.CLEAR_NIGHT -> {
                for (i in 0 until 22) {
                    val cx = (((i * 29 + 7) % 96) / 100f) * w
                    val cy = (((i * 19 + 5) % 52) / 100f) * h
                    val twinkle = (0.35f + 0.65f * ((sin((phase * 2 * PI + i * 1.3).toDouble()).toFloat() + 1f) / 2f))
                    drawCircle(
                        color = FrostWhite.copy(alpha = twinkle * 0.72f),
                        radius = 1.8f + (i % 3) * 1.1f,
                        center = Offset(cx, cy)
                    )
                }
            }
            WeatherAtmosphere.PARTLY_CLOUDY,
            WeatherAtmosphere.CLOUDY_FOG -> {
                val shift = cos((phase * 2 * PI).toDouble()).toFloat() * w * 0.05f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(w * 0.3f + shift, h * 0.35f),
                        radius = w * 0.45f
                    ),
                    radius = w * 0.45f,
                    center = Offset(w * 0.3f + shift, h * 0.35f)
                )
            }
        }
    }
}
