package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DailyForecastItem
import com.example.data.model.HourlyPoint
import com.example.data.model.WeatherCodeMapper
import com.example.data.model.WeatherSnapshot
import com.example.data.model.formatTemperature
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.LocalAtmosphereColors
import com.example.ui.theme.MistSilver
import com.example.ui.theme.RainAqua
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StormViolet
import com.example.ui.theme.SunAmber
import com.example.ui.theme.SunGold
import com.example.ui.theme.WarmCoral
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GlassWeatherCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val atmosphere = LocalAtmosphereColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        color = atmosphere.cardTint,
        border = BorderStroke(1.dp, GlassBorder),
        tonalElevation = 2.dp
    ) {
        content()
    }
}

@Composable
fun CardHeader(
    icon: ImageVector,
    title: String,
    iconTint: Color = LocalAtmosphereColors.current.accentPrimary,
    trailing: @Composable (() -> Unit)? = null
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
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = FrostWhite
            )
        }
        trailing?.invoke()
    }
}

/**
 * Interactive 24-hour Bezier temperature spline chart with precipitation micro-bars and hour pills.
 */
@Composable
fun HourlyTemperatureSplineCard(
    hourly: List<HourlyPoint>,
    useFahrenheit: Boolean,
    modifier: Modifier = Modifier
) {
    if (hourly.isEmpty()) return
    val atmosphere = LocalAtmosphereColors.current
    var selectedIndex by remember(hourly) { mutableIntStateOf(0) }
    val safeIndex = selectedIndex.coerceIn(0, hourly.lastIndex)
    val selected = hourly[safeIndex]
    val selectedSymbol = weatherSymbolFor(selected.weatherCode, selected.isDay)

    GlassWeatherCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hourly_spline_card")
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            CardHeader(
                icon = Icons.Rounded.WbSunny,
                title = stringResource(R.string.section_hourly_title),
                trailing = {
                    Surface(
                        shape = CircleShape,
                        color = Color(0x40FFFFFF),
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = selectedSymbol.icon,
                                contentDescription = null,
                                tint = selectedSymbol.tint,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${selected.hourLabel} · ${formatTemperature(selected.temperatureC, useFahrenheit)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = FrostWhite
                            )
                            if (selected.precipitationChance > 0) {
                                Text(
                                    text = "${selected.precipitationChance}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RainAqua
                                )
                            }
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.section_hourly_hint),
                style = MaterialTheme.typography.labelMedium,
                color = SlateMuted
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Custom Canvas Bezier temperature curve + precipitation bar overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .pointerInput(hourly) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            selectedIndex = (frac * hourly.lastIndex).roundToInt()
                        }
                    }
                    .pointerInput(hourly) {
                        detectHorizontalDragGestures { change, _ ->
                            val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            selectedIndex = (frac * hourly.lastIndex).roundToInt()
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val padH = 14.dp.toPx()
                    val padTop = 18.dp.toPx()
                    val padBottom = 26.dp.toPx()
                    val chartW = (size.width - padH * 2).coerceAtLeast(1f)
                    val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

                    val minT = hourly.minOf { it.temperatureC }
                    val maxT = hourly.maxOf { it.temperatureC }
                    val span = max(maxT - minT, 3.0)

                    // Subtle dotted horizontal gridlines
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f))
                    for (step in 0..2) {
                        val y = padTop + chartH * (step / 2f)
                        drawLine(
                            color = Color.White.copy(alpha = 0.10f),
                            start = Offset(padH, y),
                            end = Offset(padH + chartW, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dashEffect
                        )
                    }

                    // Compute points
                    val points = hourly.mapIndexed { i, point ->
                        val x = padH + (i.toFloat() / max(hourly.lastIndex, 1)) * chartW
                        val normY = ((point.temperatureC - minT) / span).toFloat()
                        val y = padTop + chartH * (1f - normY)
                        Offset(x, y)
                    }

                    // Precipitation micro-bars along the bottom
                    val barW = (chartW / hourly.size) * 0.42f
                    hourly.forEachIndexed { i, pt ->
                        if (pt.precipitationChance > 0) {
                            val barH = (pt.precipitationChance / 100f) * (chartH * 0.34f)
                            val cx = points[i].x
                            drawRoundRect(
                                color = RainAqua.copy(alpha = if (i == safeIndex) 0.72f else 0.28f),
                                topLeft = Offset(cx - barW / 2f, padTop + chartH - barH),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                        }
                    }

                    // Smooth cubic Bezier path
                    val linePath = Path()
                    val fillPath = Path()
                    points.forEachIndexed { index, pt ->
                        if (index == 0) {
                            linePath.moveTo(pt.x, pt.y)
                            fillPath.moveTo(pt.x, padTop + chartH)
                            fillPath.lineTo(pt.x, pt.y)
                        } else {
                            val prev = points[index - 1]
                            val ctrlX = (prev.x + pt.x) / 2f
                            linePath.cubicTo(ctrlX, prev.y, ctrlX, pt.y, pt.x, pt.y)
                            fillPath.cubicTo(ctrlX, prev.y, ctrlX, pt.y, pt.x, pt.y)
                        }
                    }
                    fillPath.lineTo(points.last().x, padTop + chartH)
                    fillPath.close()

                    // Gradient area fill
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                atmosphere.chartGlow.copy(alpha = 0.36f),
                                atmosphere.accentSecondary.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            startY = padTop,
                            endY = padTop + chartH
                        )
                    )

                    // Outer soft glow stroke
                    drawPath(
                        path = linePath,
                        color = atmosphere.chartGlow.copy(alpha = 0.32f),
                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Crisp main curve
                    drawPath(
                        path = linePath,
                        brush = Brush.horizontalGradient(
                            listOf(atmosphere.accentPrimary, atmosphere.chartGlow, atmosphere.accentSecondary)
                        ),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Selected hour marker line and glowing orb
                    val activePt = points[safeIndex]
                    drawLine(
                        color = FrostWhite.copy(alpha = 0.38f),
                        start = Offset(activePt.x, padTop - 4.dp.toPx()),
                        end = Offset(activePt.x, padTop + chartH),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                    drawCircle(
                        color = atmosphere.chartGlow.copy(alpha = 0.35f),
                        radius = 12.dp.toPx(),
                        center = activePt
                    )
                    drawCircle(
                        color = FrostWhite,
                        radius = 5.5.dp.toPx(),
                        center = activePt
                    )
                    drawCircle(
                        color = atmosphere.accentPrimary,
                        radius = 3.dp.toPx(),
                        center = activePt
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Selectable hourly chips row
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                itemsIndexed(hourly) { index, point ->
                    val isSelected = index == safeIndex
                    val symbol = weatherSymbolFor(point.weatherCode, point.isDay)
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { selectedIndex = index }
                            .testTag("hour_chip_$index"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) {
                            atmosphere.accentPrimary.copy(alpha = 0.24f)
                        } else {
                            Color(0x22FFFFFF)
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) atmosphere.accentPrimary else Color(0x18FFFFFF)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = point.hourLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) FrostWhite else MistSilver
                            )
                            Icon(
                                imageVector = symbol.icon,
                                contentDescription = null,
                                tint = symbol.tint,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = formatTemperature(point.temperatureC, useFahrenheit),
                                style = MaterialTheme.typography.labelLarge,
                                color = FrostWhite
                            )
                            Text(
                                text = if (point.precipitationChance > 0) "${point.precipitationChance}%" else "·",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (point.precipitationChance > 0) RainAqua else SlateMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Animated meteorological Wind Compass graphic.
 */
@Composable
fun WindCompassCard(
    windSpeedKmh: Int,
    windGustsKmh: Int,
    windDirectionDeg: Int,
    modifier: Modifier = Modifier
) {
    val atmosphere = LocalAtmosphereColors.current
    val animatedDeg by animateFloatAsState(
        targetValue = windDirectionDeg.toFloat(),
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 120f),
        label = "wind_direction_anim"
    )
    val cardinal = WeatherCodeMapper.toCompassDirectionGerman(windDirectionDeg)

    GlassWeatherCard(
        modifier = modifier
            .height(216.dp)
            .testTag("wind_compass_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            CardHeader(
                icon = Icons.Rounded.Air,
                title = stringResource(R.string.metric_wind_title),
                iconTint = atmosphere.accentPrimary
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(114.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(110.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerR = size.minDimension / 2f - 4.dp.toPx()

                    // Outer dashed ring
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f),
                        radius = outerR,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )

                    // 24 compass degree ticks
                    for (i in 0 until 24) {
                        val angleRad = Math.toRadians((i * 15 - 90).toDouble())
                        val isCardinal = i % 6 == 0
                        val tickLen = if (isCardinal) 9.dp.toPx() else 4.5.dp.toPx()
                        val start = Offset(
                            center.x + cos(angleRad).toFloat() * (outerR - tickLen),
                            center.y + sin(angleRad).toFloat() * (outerR - tickLen)
                        )
                        val end = Offset(
                            center.x + cos(angleRad).toFloat() * outerR,
                            center.y + sin(angleRad).toFloat() * outerR
                        )
                        drawLine(
                            color = if (isCardinal) FrostWhite.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.24f),
                            start = start,
                            end = end,
                            strokeWidth = if (isCardinal) 2.2.dp.toPx() else 1.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Directional wind pointer arrow
                    val rad = Math.toRadians((animatedDeg - 90.0))
                    val tip = Offset(
                        center.x + cos(rad).toFloat() * (outerR - 6.dp.toPx()),
                        center.y + sin(rad).toFloat() * (outerR - 6.dp.toPx())
                    )
                    val tail = Offset(
                        center.x - cos(rad).toFloat() * (outerR - 14.dp.toPx()),
                        center.y - sin(rad).toFloat() * (outerR - 14.dp.toPx())
                    )
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = 0.2f), atmosphere.accentPrimary),
                            start = tail,
                            end = tip
                        ),
                        start = tail,
                        end = tip,
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = atmosphere.accentPrimary,
                        radius = 4.5.dp.toPx(),
                        center = tip
                    )
                    drawCircle(
                        color = Color(0xE60B1629),
                        radius = 24.dp.toPx(),
                        center = center
                    )
                    drawCircle(
                        color = atmosphere.accentPrimary.copy(alpha = 0.4f),
                        radius = 24.dp.toPx(),
                        center = center,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$windSpeedKmh",
                        style = MaterialTheme.typography.titleLarge,
                        color = FrostWhite
                    )
                    Text(
                        text = "km/h · $cardinal",
                        style = MaterialTheme.typography.labelMedium,
                        color = MistSilver
                    )
                }
            }

            Text(
                text = stringResource(R.string.metric_wind_gusts, windGustsKmh),
                style = MaterialTheme.typography.bodyMedium,
                color = MistSilver
            )
        }
    }
}

/**
 * Custom Canvas parabolic Sun Arc daylight progress graphic.
 */
@Composable
fun SunArcCard(
    sunriseLabel: String,
    sunsetLabel: String,
    sunProgress: Float,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = sunProgress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 90f),
        label = "sun_progress_anim"
    )

    GlassWeatherCard(
        modifier = modifier
            .height(216.dp)
            .testTag("sun_arc_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            CardHeader(
                icon = Icons.Rounded.WbTwilight,
                title = stringResource(R.string.metric_sun_title),
                iconTint = SunAmber
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
            ) {
                val padX = 12.dp.toPx()
                val horizonY = size.height * 0.78f
                val peakY = size.height * 0.16f
                val arcW = size.width - padX * 2
                val arcH = horizonY - peakY

                // Horizon dashed line
                drawLine(
                    color = Color.White.copy(alpha = 0.24f),
                    start = Offset(4.dp.toPx(), horizonY),
                    end = Offset(size.width - 4.dp.toPx(), horizonY),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                )

                // Full track arc
                val fullPath = Path()
                val steps = 40
                for (i in 0..steps) {
                    val t = i / steps.toFloat()
                    val x = padX + t * arcW
                    val y = horizonY - sin(t * PI).toFloat() * arcH
                    if (i == 0) fullPath.moveTo(x, y) else fullPath.lineTo(x, y)
                }
                drawPath(
                    path = fullPath,
                    color = Color.White.copy(alpha = 0.18f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                // Elapsed daylight arc + warm golden fill
                val activeSteps = (steps * animatedProgress).roundToInt().coerceAtLeast(1)
                val activePath = Path()
                val fillPath = Path()
                for (i in 0..activeSteps) {
                    val t = (i / steps.toFloat()).coerceAtMost(animatedProgress)
                    val x = padX + t * arcW
                    val y = horizonY - sin(t * PI).toFloat() * arcH
                    if (i == 0) {
                        activePath.moveTo(x, y)
                        fillPath.moveTo(x, horizonY)
                        fillPath.lineTo(x, y)
                    } else {
                        activePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
                val sunX = padX + animatedProgress * arcW
                val sunY = horizonY - sin(animatedProgress * PI).toFloat() * arcH
                fillPath.lineTo(sunX, horizonY)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(SunGold.copy(alpha = 0.28f), Color.Transparent),
                        startY = peakY,
                        endY = horizonY
                    )
                )
                drawPath(
                    path = activePath,
                    brush = Brush.horizontalGradient(listOf(SunAmber, SunGold)),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                )

                // Glowing sun orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SunGold.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(sunX, sunY),
                        radius = 16.dp.toPx()
                    ),
                    radius = 16.dp.toPx(),
                    center = Offset(sunX, sunY)
                )
                drawCircle(
                    color = FrostWhite,
                    radius = 5.5.dp.toPx(),
                    center = Offset(sunX, sunY)
                )
                drawCircle(
                    color = SunAmber,
                    radius = 3.5.dp.toPx(),
                    center = Offset(sunX, sunY)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.metric_sunrise),
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateMuted
                    )
                    Text(
                        text = sunriseLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = FrostWhite
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.metric_sunset),
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateMuted
                    )
                    Text(
                        text = sunsetLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = FrostWhite
                    )
                }
            }
        }
    }
}

/**
 * Custom Canvas UV Index Spectrum Arc Gauge.
 */
@Composable
fun UvIndexGaugeCard(
    uvIndex: Double,
    modifier: Modifier = Modifier
) {
    val fraction = (uvIndex / 11.0).toFloat().coerceIn(0f, 1f)
    val animatedFrac by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 110f),
        label = "uv_gauge_anim"
    )
    val uvLabel = when {
        uvIndex < 3.0 -> stringResource(R.string.uv_low)
        uvIndex < 6.0 -> stringResource(R.string.uv_moderate)
        uvIndex < 8.0 -> stringResource(R.string.uv_high)
        uvIndex < 11.0 -> stringResource(R.string.uv_very_high)
        else -> stringResource(R.string.uv_extreme)
    }

    GlassWeatherCard(
        modifier = modifier
            .height(198.dp)
            .testTag("uv_gauge_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            CardHeader(
                icon = Icons.Rounded.WbSunny,
                title = stringResource(R.string.metric_uv_title),
                iconTint = SunGold
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(108.dp)) {
                    val stroke = 9.dp.toPx()
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    val topLeft = Offset(stroke / 2f, stroke / 2f)

                    // Track
                    drawArc(
                        color = Color.White.copy(alpha = 0.14f),
                        startAngle = 145f,
                        sweepAngle = 250f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )

                    // Spectrum sweep
                    drawArc(
                        brush = Brush.sweepGradient(
                            0.0f to AuroraMint,
                            0.35f to SunGold,
                            0.60f to SunAmber,
                            0.80f to WarmCoral,
                            1.0f to StormViolet
                        ),
                        startAngle = 145f,
                        sweepAngle = 250f * animatedFrac.coerceAtLeast(0.03f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )

                    // Indicator bead
                    val angleDeg = 145f + 250f * animatedFrac
                    val rad = Math.toRadians(angleDeg.toDouble())
                    val r = (size.minDimension - stroke) / 2f
                    val bead = Offset(
                        size.width / 2f + cos(rad).toFloat() * r,
                        size.height / 2f + sin(rad).toFloat() * r
                    )
                    drawCircle(color = FrostWhite, radius = 6.dp.toPx(), center = bead)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = String.format(java.util.Locale.GERMAN, "%.1f", uvIndex),
                        style = MaterialTheme.typography.headlineMedium,
                        color = FrostWhite
                    )
                    Text(
                        text = uvLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MistSilver
                    )
                }
            }
        }
    }
}

/**
 * Custom Canvas Animated Liquid Wave Humidity Gauge.
 */
@Composable
fun HumidityWaveCard(
    humidityPercent: Int,
    precipitationMm: Double,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "humidity_wave")
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val fillFrac = (humidityPercent / 100f).coerceIn(0.08f, 0.96f)

    GlassWeatherCard(
        modifier = modifier
            .height(198.dp)
            .testTag("humidity_wave_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            CardHeader(
                icon = Icons.Rounded.WaterDrop,
                title = stringResource(R.string.metric_humidity_title),
                iconTint = RainAqua
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(98.dp)) {
                    val radius = size.minDimension / 2f - 2.dp.toPx()
                    val circlePath = Path().apply {
                        addOval(
                            androidx.compose.ui.geometry.Rect(
                                left = 2.dp.toPx(),
                                top = 2.dp.toPx(),
                                right = size.width - 2.dp.toPx(),
                                bottom = size.height - 2.dp.toPx()
                            )
                        )
                    }

                    clipPath(circlePath) {
                        val waterY = size.height * (1f - fillFrac)

                        // Back wave
                        val backWave = Path().apply {
                            moveTo(0f, size.height)
                            var x = 0f
                            while (x <= size.width) {
                                val y = waterY + sin((x / size.width) * 2 * PI + wavePhase + 1.4).toFloat() * 5.dp.toPx()
                                lineTo(x, y)
                                x += 4f
                            }
                            lineTo(size.width, size.height)
                            close()
                        }
                        drawPath(path = backWave, color = SkyCyan.copy(alpha = 0.28f))

                        // Front wave
                        val frontWave = Path().apply {
                            moveTo(0f, size.height)
                            var x = 0f
                            while (x <= size.width) {
                                val y = waterY + sin((x / size.width) * 2 * PI + wavePhase).toFloat() * 4.5.dp.toPx()
                                lineTo(x, y)
                                x += 4f
                            }
                            lineTo(size.width, size.height)
                            close()
                        }
                        drawPath(
                            path = frontWave,
                            brush = Brush.verticalGradient(
                                listOf(RainAqua.copy(alpha = 0.65f), SkyCyan.copy(alpha = 0.45f))
                            )
                        )
                    }

                    drawCircle(
                        color = RainAqua.copy(alpha = 0.5f),
                        radius = radius,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                Text(
                    text = stringResource(R.string.percent_unit, humidityPercent),
                    style = MaterialTheme.typography.titleLarge,
                    color = FrostWhite
                )
            }

            Text(
                text = stringResource(R.string.metric_precipitation_now, precipitationMm),
                style = MaterialTheme.typography.labelMedium,
                color = MistSilver
            )
        }
    }
}

/**
 * Dual compact atmospheric dial strip: Barometric Pressure & Cloud Cover.
 */
@Composable
fun PressureAndCloudsRow(
    pressureHpa: Int,
    cloudCoverPercent: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Barometric Pressure Gauge
        val pressureFrac = ((pressureHpa - 960f) / 90f).coerceIn(0f, 1f)
        GlassWeatherCard(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Compress,
                            contentDescription = null,
                            tint = StormViolet,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.metric_pressure_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = MistSilver
                        )
                    }
                    Text(
                        text = stringResource(R.string.pressure_unit, pressureHpa),
                        style = MaterialTheme.typography.titleLarge,
                        color = FrostWhite
                    )
                }

                Canvas(modifier = Modifier.size(48.dp)) {
                    val stroke = 5.dp.toPx()
                    drawArc(
                        color = Color.White.copy(alpha = 0.14f),
                        startAngle = 140f,
                        sweepAngle = 260f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = StormViolet,
                        startAngle = 140f,
                        sweepAngle = 260f * pressureFrac,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
        }

        // Cloud Cover Gauge
        val cloudFrac = (cloudCoverPercent / 100f).coerceIn(0f, 1f)
        GlassWeatherCard(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cloud,
                            contentDescription = null,
                            tint = SkyCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.metric_clouds_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = MistSilver
                        )
                    }
                    Text(
                        text = stringResource(R.string.percent_unit, cloudCoverPercent),
                        style = MaterialTheme.typography.titleLarge,
                        color = FrostWhite
                    )
                }

                Canvas(modifier = Modifier.size(48.dp)) {
                    val stroke = 5.dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f),
                        style = Stroke(width = stroke)
                    )
                    drawArc(
                        color = SkyCyan,
                        startAngle = -90f,
                        sweepAngle = 360f * cloudFrac,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}

/**
 * 7-Day Forecast Card with accurately scaled Canvas temperature range bars.
 */
@Composable
fun DailyForecastCard(
    daily: List<DailyForecastItem>,
    currentTempC: Double,
    useFahrenheit: Boolean,
    modifier: Modifier = Modifier
) {
    if (daily.isEmpty()) return
    val weekMin = daily.minOf { it.minTempC }
    val weekMax = daily.maxOf { it.maxTempC }
    val weekSpan = max(weekMax - weekMin, 1.0)

    GlassWeatherCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_forecast_card")
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CardHeader(
                icon = Icons.Rounded.WbSunny,
                title = stringResource(R.string.section_daily_title),
                iconTint = LocalAtmosphereColors.current.accentSecondary
            )

            daily.forEachIndexed { index, item ->
                val symbol = weatherSymbolFor(item.weatherCode, isDay = true)
                val startFrac = ((item.minTempC - weekMin) / weekSpan).toFloat().coerceIn(0f, 1f)
                val endFrac = ((item.maxTempC - weekMin) / weekSpan).toFloat().coerceIn(startFrac, 1f)
                val currentDotFrac = if (index == 0) {
                    ((currentTempC - weekMin) / weekSpan).toFloat().coerceIn(startFrac, endFrac)
                } else null

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = item.dayLabel,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = if (index == 0) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = FrostWhite,
                        modifier = Modifier.width(64.dp)
                    )

                    Row(
                        modifier = Modifier.width(58.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = symbol.icon,
                            contentDescription = null,
                            tint = symbol.tint,
                            modifier = Modifier.size(20.dp)
                        )
                        if (item.precipitationChance >= 15) {
                            Text(
                                text = "${item.precipitationChance}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = RainAqua
                            )
                        }
                    }

                    Text(
                        text = formatTemperature(item.minTempC, useFahrenheit),
                        style = MaterialTheme.typography.labelLarge,
                        color = MistSilver,
                        modifier = Modifier.width(34.dp)
                    )

                    // Gradient temperature range bar
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                    ) {
                        val barH = 6.dp.toPx()
                        val topY = (size.height - barH) / 2f
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.12f),
                            topLeft = Offset(0f, topY),
                            size = Size(size.width, barH),
                            cornerRadius = CornerRadius(barH / 2f, barH / 2f)
                        )

                        val barLeft = size.width * startFrac
                        val barRight = size.width * endFrac
                        val barW = (barRight - barLeft).coerceAtLeast(barH)
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(SkyCyan, RainAqua, SunGold, SunAmber),
                                startX = 0f,
                                endX = size.width
                            ),
                            topLeft = Offset(barLeft, topY),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barH / 2f, barH / 2f)
                        )

                        currentDotFrac?.let { frac ->
                            val cx = (size.width * frac).coerceIn(barH / 2f, size.width - barH / 2f)
                            drawCircle(
                                color = FrostWhite,
                                radius = 4.5.dp.toPx(),
                                center = Offset(cx, size.height / 2f)
                            )
                        }
                    }

                    Text(
                        text = formatTemperature(item.maxTempC, useFahrenheit),
                        style = MaterialTheme.typography.labelLarge,
                        color = FrostWhite,
                        modifier = Modifier.width(34.dp)
                    )
                }
            }
        }
    }
}
