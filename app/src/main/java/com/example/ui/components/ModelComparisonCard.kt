package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ForecastConfidenceInfo
import com.example.data.model.WeatherProInsights
import com.example.data.model.WeatherSnapshot
import com.example.data.model.formatTemperature
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MistSilver
import com.example.ui.theme.RainAqua
import com.example.ui.theme.SkyObsidian
import com.example.ui.theme.SnowIce
import com.example.ui.theme.SunGold
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val ModelIconColor = Color(0xFF38BDF8)
private val ModelEcmwfColor = Color(0xFFFFB547)
private val ModelAromeColor = Color(0xFFC4B5FD)
private val ModelIncaColor = Color(0xFF34D399)

@Composable
fun TodayDecisionStrip(
    snapshot: WeatherSnapshot,
    insights: WeatherProInsights?,
    onJumpToModels: () -> Unit,
    onJumpToRadar: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 1. Umbrella decision from next 12 hours
    val next12 = snapshot.hourlyForecast.take(12)
    val wetHour = next12.firstOrNull {
        val isWetCode = it.weatherCode in 51..67 ||
            it.weatherCode in 71..77 ||
            it.weatherCode in 80..86 ||
            it.weatherCode in 95..99
        it.precipitationChance >= 45 || (isWetCode && it.precipitationChance >= 30)
    }
    val umbrellaText = when {
        wetHour == null -> "Kein Schirm nötig"
        wetHour.hourLabel == "Jetzt" -> "Regen jetzt (${wetHour.precipitationChance}%)"
        else -> "Schirm ab ${wetHour.hourLabel}"
    }
    val umbrellaAccent = if (wetHour == null) AuroraMint else SunGold

    // 2. Ice scraper or UV/Wind decision
    val ice = insights?.iceScraper
    val secondIcon: ImageVector
    val secondText: String
    val secondAccent: Color
    if (ice != null && ice.minNightTempC <= 4.0) {
        secondIcon = Icons.Rounded.AcUnit
        secondText = when (ice.severity) {
            2 -> "Eiskratzen (+${ice.extraMinutes}m)"
            1 -> "Reif möglich"
            else -> "Kein Eiskratzen"
        }
        secondAccent = when (ice.severity) {
            2 -> Color(0xFFF87171)
            1 -> SunGold
            else -> AuroraMint
        }
    } else if (snapshot.currentUvIndex >= 4.0) {
        secondIcon = Icons.Rounded.WbSunny
        secondText = "UV ${snapshot.currentUvIndex.roundToInt()} · Schutz"
        secondAccent = SunGold
    } else {
        secondIcon = Icons.Rounded.AcUnit
        secondText = if (snapshot.todayLowC <= 1.0) "Frost möglich" else "Kein Eiskratzen"
        secondAccent = if (snapshot.todayLowC <= 1.0) SunGold else AuroraMint
    }

    // 3. Dry window decision
    val dry = insights?.dryWindow
    val dryText = when {
        dry == null -> if (wetHour == null) "Heute meist trocken" else "Lücken prüfen"
        dry.isAllDayDry -> "24h trocken"
        else -> "Trocken ${dry.startLabel}–${dry.endLabel}"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("today_decision_strip"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DecisionChip(
            icon = Icons.Rounded.Umbrella,
            text = umbrellaText,
            accent = umbrellaAccent,
            onClick = onJumpToRadar,
            testTagName = "decision_umbrella_chip"
        )
        DecisionChip(
            icon = secondIcon,
            text = secondText,
            accent = secondAccent,
            onClick = onJumpToModels,
            testTagName = "decision_ice_chip"
        )
        DecisionChip(
            icon = Icons.Rounded.DirectionsWalk,
            text = dryText,
            accent = RainAqua,
            onClick = onJumpToModels,
            testTagName = "decision_dry_chip"
        )
    }
}

@Composable
private fun DecisionChip(
    icon: ImageVector,
    text: String,
    accent: Color,
    onClick: () -> Unit,
    testTagName: String
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTagName),
        shape = CircleShape,
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = FrostWhite,
                maxLines = 1
            )
        }
    }
}

private enum class ModelMetricMode(val label: String) {
    TEMPERATURE("Temperatur"),
    PRECIPITATION("Regen (mm)")
}

private enum class ModelFilter(val label: String) {
    ALL("Alle 3"),
    ICON("ICON-D2"),
    ECMWF("ECMWF"),
    AROME("AROME")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiModelComparisonCard(
    confidence: ForecastConfidenceInfo,
    useFahrenheit: Boolean,
    modifier: Modifier = Modifier
) {
    var metricMode by remember { mutableStateOf(ModelMetricMode.TEMPERATURE) }
    var activeFilter by remember { mutableStateOf(ModelFilter.ALL) }

    val statusColor = when {
        confidence.confidencePercent >= 84 -> AuroraMint
        confidence.confidencePercent >= 70 -> SunGold
        else -> Color(0xFFF87171)
    }

    fun fmtMm(v: Double): String = String.format(Locale.GERMAN, "%.1f mm", v)

    GlassWeatherCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("multi_model_comparison_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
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
                        tint = statusColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Wettermodelle im Vergleich",
                            style = MaterialTheme.typography.titleMedium,
                            color = FrostWhite
                        )
                        Text(
                            text = "36h Kurven · ICON-D2 · ECMWF · AROME",
                            style = MaterialTheme.typography.labelSmall,
                            color = MistSilver
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = statusColor.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "${confidence.confidencePercent}% · ${confidence.ratingLabel}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Plain-German Consensus Verdict Banner
            if (confidence.verdictHeadline.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = statusColor.copy(alpha = 0.13f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.42f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = confidence.verdictHeadline,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = FrostWhite
                        )
                        Text(
                            text = confidence.verdictDetail,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFDCEBFF)
                        )
                    }
                }
            }

            // Metric toggle + Model filter chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModelMetricMode.entries.forEach { mode ->
                    val sel = metricMode == mode
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { metricMode = mode }
                            .testTag("model_metric_${mode.name.lowercase()}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) RainAqua.copy(alpha = 0.28f) else Color(0x14FFFFFF),
                        border = BorderStroke(1.dp, if (sel) RainAqua else GlassBorder)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (sel) FrostWhite else MistSilver
                            )
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                ModelFilter.entries.forEach { filter ->
                    val sel = activeFilter == filter
                    val dotColor = when (filter) {
                        ModelFilter.ALL -> FrostWhite
                        ModelFilter.ICON -> ModelIconColor
                        ModelFilter.ECMWF -> ModelEcmwfColor
                        ModelFilter.AROME -> ModelAromeColor
                    }
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { activeFilter = filter }
                            .testTag("model_filter_${filter.name.lowercase()}"),
                        shape = CircleShape,
                        color = if (sel) dotColor.copy(alpha = 0.24f) else Color(0x12FFFFFF),
                        border = BorderStroke(1.dp, if (sel) dotColor else Color(0x28FFFFFF))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (sel) FrostWhite else MistSilver
                            )
                        }
                    }
                }
            }

            // Multi-Model Overlay Chart
            if (confidence.hourlySeries.size >= 2) {
                val series = confidence.hourlySeries
                val minY: Double
                val maxY: Double
                if (metricMode == ModelMetricMode.TEMPERATURE) {
                    val allTemps = series.flatMap { listOfNotNull(it.iconTempC, it.ecmwfTempC, it.aromeTempC, it.incaTempC) }
                    val lo = allTemps.minOrNull() ?: 0.0
                    val hi = allTemps.maxOrNull() ?: 15.0
                    minY = lo - 1.5
                    maxY = max(lo + 3.0, hi + 1.5)
                } else {
                    val allMm = series.flatMap { listOf(it.iconPrecipMm, it.ecmwfPrecipMm, it.aromePrecipMm) }
                    minY = 0.0
                    maxY = max(2.0, (allMm.maxOrNull() ?: 0.0) * 1.2)
                }

                val topLabel = if (metricMode == ModelMetricMode.TEMPERATURE) {
                    formatTemperature(maxY, useFahrenheit)
                } else {
                    String.format(Locale.GERMAN, "%.1f mm", maxY)
                }
                val bottomLabel = if (metricMode == ModelMetricMode.TEMPERATURE) {
                    formatTemperature(minY, useFahrenheit)
                } else {
                    "0 mm"
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0x52061020),
                    border = BorderStroke(1.dp, Color(0x24FFFFFF))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(topLabel, style = MaterialTheme.typography.labelSmall, color = MistSilver)
                            Text(
                                text = if (confidence.isGeoSphereIncaActive) "● grün = GeoSphere INCA 1×1 km (0–3h)" else "36-Stunden-Verlauf",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (confidence.isGeoSphereIncaActive) ModelIncaColor else MistSilver
                            )
                        }

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(145.dp)
                        ) {
                            val w = size.width
                            val h = size.height
                            if (w < 10f || h < 10f) return@Canvas
                            val padX = 6f
                            val padY = 8f
                            val plotW = w - padX * 2f
                            val plotH = h - padY * 2f
                            val count = series.size

                            // Horizontal guide lines
                            for (g in 0..2) {
                                val gy = padY + plotH * (g / 2f)
                                drawLine(
                                    color = Color(0x24FFFFFF),
                                    start = Offset(padX, gy),
                                    end = Offset(w - padX, gy),
                                    strokeWidth = 1f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                                )
                            }

                            fun xFor(i: Int): Float = padX + (i.toFloat() / max(1, count - 1)) * plotW
                            fun yFor(v: Double): Float {
                                val norm = ((v - minY) / max(0.01, maxY - minY)).toFloat().coerceIn(0f, 1f)
                                return padY + plotH * (1f - norm)
                            }

                            fun drawSeries(values: List<Double?>, color: Color, strokeDp: Float, alpha: Float) {
                                val path = Path()
                                var started = false
                                values.forEachIndexed { idx, v ->
                                    if (v != null) {
                                        val pt = Offset(xFor(idx), yFor(v))
                                        if (!started) {
                                            path.moveTo(pt.x, pt.y)
                                            started = true
                                        } else {
                                            path.lineTo(pt.x, pt.y)
                                        }
                                    }
                                }
                                if (started) {
                                    drawPath(
                                        path = path,
                                        color = color.copy(alpha = alpha),
                                        style = Stroke(
                                            width = strokeDp.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }

                            val iconVals = series.map { if (metricMode == ModelMetricMode.TEMPERATURE) it.iconTempC else it.iconPrecipMm }
                            val ecmwfVals = series.map { if (metricMode == ModelMetricMode.TEMPERATURE) it.ecmwfTempC else it.ecmwfPrecipMm }
                            val aromeVals = series.map { if (metricMode == ModelMetricMode.TEMPERATURE) it.aromeTempC else it.aromePrecipMm }

                            drawSeries(
                                values = aromeVals,
                                color = ModelAromeColor,
                                strokeDp = if (activeFilter == ModelFilter.AROME) 3.2f else 2.0f,
                                alpha = if (activeFilter == ModelFilter.ALL || activeFilter == ModelFilter.AROME) 0.95f else 0.22f
                            )
                            drawSeries(
                                values = ecmwfVals,
                                color = ModelEcmwfColor,
                                strokeDp = if (activeFilter == ModelFilter.ECMWF) 3.2f else 2.2f,
                                alpha = if (activeFilter == ModelFilter.ALL || activeFilter == ModelFilter.ECMWF) 0.95f else 0.22f
                            )
                            drawSeries(
                                values = iconVals,
                                color = ModelIconColor,
                                strokeDp = if (activeFilter == ModelFilter.ICON) 3.4f else 2.6f,
                                alpha = if (activeFilter == ModelFilter.ALL || activeFilter == ModelFilter.ICON) 1.0f else 0.22f
                            )

                            // GeoSphere INCA 1x1 km live dots for 0..3h in Austria (Temperature mode)
                            if (metricMode == ModelMetricMode.TEMPERATURE) {
                                series.forEachIndexed { idx, pt ->
                                    val inca = pt.incaTempC
                                    if (inca != null) {
                                        val center = Offset(xFor(idx), yFor(inca))
                                        drawCircle(color = ModelIncaColor, radius = 4.5.dp.toPx(), center = center)
                                        drawCircle(color = SkyObsidian, radius = 2.dp.toPx(), center = center)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(bottomLabel, style = MaterialTheme.typography.labelSmall, color = MistSilver)
                            Text(series.firstOrNull()?.hourLabel ?: "Jetzt", style = MaterialTheme.typography.labelSmall, color = MistSilver)
                            Text(series.getOrNull(min(12, series.lastIndex))?.hourLabel ?: "+12h", style = MaterialTheme.typography.labelSmall, color = MistSilver)
                            Text(series.getOrNull(min(24, series.lastIndex))?.hourLabel ?: "+24h", style = MaterialTheme.typography.labelSmall, color = MistSilver)
                            Text(series.lastOrNull()?.hourLabel ?: "+36h", style = MaterialTheme.typography.labelSmall, color = MistSilver)
                        }
                    }
                }
            }

            // Per-model breakdown cards (Temp + 24h Rain)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModelSummaryBox(
                    name = "ICON-D2",
                    temp = confidence.iconTempC?.let { formatTemperature(it, useFahrenheit) } ?: "—",
                    rain24h = fmtMm(confidence.iconRain24hMm),
                    accent = ModelIconColor,
                    modifier = Modifier.weight(1f)
                )
                ModelSummaryBox(
                    name = "ECMWF",
                    temp = confidence.ecmwfTempC?.let { formatTemperature(it, useFahrenheit) } ?: "—",
                    rain24h = fmtMm(confidence.ecmwfRain24hMm),
                    accent = ModelEcmwfColor,
                    modifier = Modifier.weight(1f)
                )
                ModelSummaryBox(
                    name = "AROME",
                    temp = confidence.aromeTempC?.let { formatTemperature(it, useFahrenheit) } ?: "—",
                    rain24h = fmtMm(confidence.aromeRain24hMm),
                    accent = ModelAromeColor,
                    modifier = Modifier.weight(1f)
                )
            }

            // Plain-German "Welches Modell wann?" guide
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0x14FFFFFF),
                border = BorderStroke(1.dp, Color(0x26FFFFFF))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Welches Modell ist wofür am stärksten?",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = FrostWhite
                    )
                    Text(
                        text = "• 0–3 Std.: GeoSphere INCA (1×1 km) — echtes Radar & Messstationen",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (confidence.isGeoSphereIncaActive) ModelIncaColor else MistSilver
                    )
                    Text(
                        text = "• 3–48 Std.: ICON-D2 (2,2 km) & AROME — Alpen, Täler & Gewitter",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD4E7FF)
                    )
                    Text(
                        text = "• Tag 3–7: ECMWF (9 km) — stabilster Europa- & Wochenend-Trend",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFDE68A)
                    )
                }
            }

            // Snowline & Freezing level row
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
private fun ModelSummaryBox(
    name: String,
    temp: String,
    rain24h: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = temp,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = FrostWhite,
                maxLines = 1
            )
            Text(
                text = "24h: $rain24h",
                style = MaterialTheme.typography.labelSmall,
                color = MistSilver,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
