package com.example.ui.components

import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GeoGridPoint
import com.example.data.model.RadarDataBundle
import com.example.data.model.RadarLayer
import com.example.data.model.WeatherSnapshot
import com.example.data.remote.OpenMeteoNetwork
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.LocalAtmosphereColors
import com.example.ui.theme.MistSilver
import com.example.ui.theme.SkyObsidian
import com.example.ui.theme.SunGold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

private object RadarTileCache {
    private val cache = ConcurrentHashMap<String, ImageBitmap>()

    fun get(url: String): ImageBitmap? = cache[url]

    suspend fun load(url: String): ImageBitmap? {
        cache[url]?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder().url(url).build()
                OpenMeteoNetwork.sharedHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@runCatching null
                    val bytes = response.body?.bytes() ?: return@runCatching null
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
                    val imageBitmap = bmp.asImageBitmap()
                    if (cache.size > 140) {
                        cache.clear()
                    }
                    cache[url] = imageBitmap
                    imageBitmap
                }
            }.getOrNull()
        }
    }
}

private fun lonToTileX(lon: Double, zoom: Int): Double =
    (lon + 180.0) / 360.0 * 2.0.pow(zoom)

private fun latToTileY(lat: Double, zoom: Int): Double {
    val rad = lat.coerceIn(-85.0511, 85.0511) * PI / 180.0
    return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * 2.0.pow(zoom)
}

private fun tempToHeatmapColor(tempC: Double): Color = when {
    tempC <= -4.0 -> Color(0xFF38BDF8)
    tempC <= 4.0 -> Color(0xFF2DD4BF)
    tempC <= 12.0 -> Color(0xFF4ADE80)
    tempC <= 20.0 -> Color(0xFFFACC15)
    tempC <= 27.0 -> Color(0xFFFB923C)
    else -> Color(0xFFF87171)
}

private fun windSpeedToColor(speedKmh: Double): Color = when {
    speedKmh < 15.0 -> Color(0xFF38BDF8)
    speedKmh < 35.0 -> Color(0xFF2DD4BF)
    speedKmh < 55.0 -> Color(0xFFFACC15)
    else -> Color(0xFFF87171)
}

@Composable
fun LiveRadarCard(
    snapshot: WeatherSnapshot,
    radarData: RadarDataBundle,
    activeLayer: RadarLayer,
    useFahrenheit: Boolean,
    onSelectLayer: (RadarLayer) -> Unit,
    modifier: Modifier = Modifier
) {
    val atmosphere = LocalAtmosphereColors.current
    var zoom by remember { mutableIntStateOf(10) }
    var isPlaying by remember { mutableStateOf(true) }
    var frameIndex by remember(radarData.frames) {
        mutableIntStateOf((radarData.frames.size - 1).coerceAtLeast(0))
    }

    val loadedTiles = remember { mutableStateMapOf<String, ImageBitmap>() }

    val centerLat = snapshot.location.latitude
    val centerLon = snapshot.location.longitude
    val centerTileX = remember(centerLat, centerLon, zoom) { lonToTileX(centerLon, zoom) }
    val centerTileY = remember(centerLat, centerLon, zoom) { latToTileY(centerLat, zoom) }

    val activeFrame = radarData.frames.getOrNull(frameIndex)

    // Animate RainViewer frames while playing on the RAIN layer
    LaunchedEffect(isPlaying, activeLayer, radarData.frames) {
        if (activeLayer == RadarLayer.RAIN && isPlaying && radarData.frames.size > 1) {
            while (true) {
                delay(780L)
                frameIndex = (frameIndex + 1) % radarData.frames.size
            }
        }
    }

    // Load keyless Esri World Dark Gray Base + Reference label tiles around the center ({z}/{y}/{x})
    LaunchedEffect(centerTileX.toInt(), centerTileY.toInt(), zoom) {
        val cx = floor(centerTileX).toInt()
        val cy = floor(centerTileY).toInt()
        val maxTile = (1 shl zoom) - 1
        for (dy in -1..1) {
            for (dx in -1..1) {
                val tx = ((cx + dx) % (maxTile + 1) + (maxTile + 1)) % (maxTile + 1)
                val ty = (cy + dy).coerceIn(0, maxTile)
                val baseUrl = "https://services.arcgisonline.com/arcgis/rest/services/Canvas/World_Dark_Gray_Base/MapServer/tile/$zoom/$ty/$tx"
                val refUrl = "https://services.arcgisonline.com/arcgis/rest/services/Canvas/World_Dark_Gray_Reference/MapServer/tile/$zoom/$ty/$tx"
                for (url in listOf(baseUrl, refUrl)) {
                    if (!loadedTiles.containsKey(url)) {
                        val cached = RadarTileCache.get(url)
                        if (cached != null) {
                            loadedTiles[url] = cached
                        } else {
                            val bmp = RadarTileCache.load(url)
                            if (bmp != null) loadedTiles[url] = bmp
                        }
                    }
                }
            }
        }
    }

    // Load RainViewer radar tiles capped at max zoom 7 (free tier limit) and overscaled onto zoomed maps
    val rvZoom = zoom.coerceAtMost(7)
    val rvCenterTileX = remember(centerLat, centerLon, rvZoom) { lonToTileX(centerLon, rvZoom) }
    val rvCenterTileY = remember(centerLat, centerLon, rvZoom) { latToTileY(centerLat, rvZoom) }

    LaunchedEffect(activeLayer, activeFrame?.path, rvCenterTileX.toInt(), rvCenterTileY.toInt(), rvZoom) {
        if (activeLayer != RadarLayer.RAIN || activeFrame == null) return@LaunchedEffect
        val rcx = floor(rvCenterTileX).toInt()
        val rcy = floor(rvCenterTileY).toInt()
        val rvMaxTile = (1 shl rvZoom) - 1
        val framesToLoad = buildList {
            add(activeFrame)
            if (radarData.frames.size > 1) {
                add(radarData.frames[(frameIndex + 1) % radarData.frames.size])
            }
        }
        for (frame in framesToLoad) {
            for (dy in -1..1) {
                for (dx in -1..1) {
                    val tx = ((rcx + dx) % (rvMaxTile + 1) + (rvMaxTile + 1)) % (rvMaxTile + 1)
                    val ty = (rcy + dy).coerceIn(0, rvMaxTile)
                    val rainUrl = "${radarData.rainViewerHost}${frame.path}/256/$rvZoom/$tx/$ty/2/1_1.png"
                    if (!loadedTiles.containsKey(rainUrl)) {
                        val cached = RadarTileCache.get(rainUrl)
                        if (cached != null) {
                            loadedTiles[rainUrl] = cached
                        } else {
                            val bmp = RadarTileCache.load(rainUrl)
                            if (bmp != null) loadedTiles[rainUrl] = bmp
                        }
                    }
                }
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "radar_anim")
    val animPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wind_flow"
    )
    val pinPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pin_pulse"
    )

    val timeLabel = remember(activeLayer, activeFrame, radarData.isGeoSphereGrid) {
        when (activeLayer) {
            RadarLayer.RAIN -> {
                if (activeFrame != null) {
                    val fmt = SimpleDateFormat("HH:mm", Locale.GERMAN)
                    val hm = fmt.format(Date(activeFrame.epochSeconds * 1000L))
                    if (activeFrame.isNowcast) "Vorschau · $hm" else "Radar · $hm"
                } else {
                    "RainViewer wird geladen…"
                }
            }
            RadarLayer.WIND -> {
                if (radarData.isGeoSphereGrid) "GeoSphere NWP · 2,5 km" else "Live Wind · ${snapshot.windSpeedKmh} km/h"
            }
            RadarLayer.TEMP -> {
                if (radarData.isGeoSphereGrid) "GeoSphere Thermal · 2,5 km" else "Lokal · ${snapshot.currentTempC.roundToInt()}°C"
            }
        }
    }

    GlassWeatherCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Radar,
                        contentDescription = null,
                        tint = atmosphere.accentPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.radar_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = FrostWhite
                        )
                        Text(
                            text = when (activeLayer) {
                                RadarLayer.RAIN -> stringResource(R.string.radar_subtitle_rain)
                                RadarLayer.WIND -> stringResource(R.string.radar_subtitle_wind)
                                RadarLayer.TEMP -> stringResource(R.string.radar_subtitle_temp)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MistSilver,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Live time badge
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0x3008111F),
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFBAE6FD),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // 3 Layer Switcher Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RadarLayer.entries.forEach { layer ->
                    val selected = layer == activeLayer
                    val icon = when (layer) {
                        RadarLayer.RAIN -> Icons.Rounded.WaterDrop
                        RadarLayer.WIND -> Icons.Rounded.Air
                        RadarLayer.TEMP -> Icons.Rounded.DeviceThermostat
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectLayer(layer) }
                            .testTag("radar_layer_${layer.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) atmosphere.accentPrimary else Color(0x22FFFFFF),
                        border = BorderStroke(
                            1.dp,
                            if (selected) atmosphere.accentPrimary else GlassBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) SkyObsidian else FrostWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = layer.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) SkyObsidian else FrostWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Interactive Radar Map Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(265.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF0A1220))
            ) {
                val textPaint = remember {
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.WHITE
                        textSize = 26f
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        setShadowLayer(4f, 0f, 1.5f, android.graphics.Color.BLACK)
                    }
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val tilePx = 256f
                    val halfW = size.width / 2f
                    val halfH = size.height / 2f
                    val cx = floor(centerTileX).toInt()
                    val cy = floor(centerTileY).toInt()
                    val maxTile = (1 shl zoom) - 1

                    // 1. Keyless Esri World Dark Gray Base Street Map Tiles ({z}/{y}/{x})
                    for (dy in -1..1) {
                        for (dx in -1..1) {
                            val tx = ((cx + dx) % (maxTile + 1) + (maxTile + 1)) % (maxTile + 1)
                            val ty = (cy + dy).coerceIn(0, maxTile)
                            val left = (halfW + ((cx + dx) - centerTileX) * tilePx).roundToInt()
                            val top = (halfH + ((cy + dy) - centerTileY) * tilePx).roundToInt()
                            val baseUrl = "https://services.arcgisonline.com/arcgis/rest/services/Canvas/World_Dark_Gray_Base/MapServer/tile/$zoom/$ty/$tx"
                            val baseBmp = loadedTiles[baseUrl]
                            if (baseBmp != null) {
                                drawImage(
                                    image = baseBmp,
                                    dstOffset = IntOffset(left, top),
                                    dstSize = IntSize(tilePx.roundToInt() + 1, tilePx.roundToInt() + 1)
                                )
                            }
                        }
                    }

                    // 2. Active Weather Layer Overlay
                    when (activeLayer) {
                        RadarLayer.RAIN -> {
                            if (activeFrame != null) {
                                val rvScale = 2.0.pow(zoom - rvZoom).toFloat()
                                val rvTileSpan = tilePx * rvScale
                                val rcx = floor(rvCenterTileX).toInt()
                                val rcy = floor(rvCenterTileY).toInt()
                                val rvMaxTile = (1 shl rvZoom) - 1
                                for (dy in -1..1) {
                                    for (dx in -1..1) {
                                        val tx = ((rcx + dx) % (rvMaxTile + 1) + (rvMaxTile + 1)) % (rvMaxTile + 1)
                                        val ty = (rcy + dy).coerceIn(0, rvMaxTile)
                                        val left = (halfW + ((rcx + dx) - rvCenterTileX) * rvTileSpan).roundToInt()
                                        val top = (halfH + ((rcy + dy) - rvCenterTileY) * rvTileSpan).roundToInt()
                                        val rainUrl = "${radarData.rainViewerHost}${activeFrame.path}/256/$rvZoom/$tx/$ty/2/1_1.png"
                                        val rainBmp = loadedTiles[rainUrl]
                                        if (rainBmp != null) {
                                            drawImage(
                                                image = rainBmp,
                                                dstOffset = IntOffset(left, top),
                                                dstSize = IntSize(rvTileSpan.roundToInt() + 1, rvTileSpan.roundToInt() + 1),
                                                alpha = 0.82f
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        RadarLayer.WIND -> {
                            val gridPts: List<GeoGridPoint> = radarData.geoGridPoints
                            // Flowing background wind streamlines
                            val fallbackRad = ((snapshot.windDirectionDeg + 180) % 360) * PI / 180.0
                            val baseVx = sin(fallbackRad).toFloat()
                            val baseVy = -cos(fallbackRad).toFloat()
                            val flowColor = windSpeedToColor(snapshot.windSpeedKmh.toDouble())
                            val streamCount = 26
                            for (i in 0 until streamCount) {
                                val seedX = ((i * 73) % 100) / 100f
                                val seedY = ((i * 41 + 17) % 100) / 100f
                                val t = (animPhase + (i * 0.13f)) % 1f
                                val startX = ((seedX * size.width + baseVx * t * 140f) % size.width + size.width) % size.width
                                val startY = ((seedY * size.height + baseVy * t * 140f) % size.height + size.height) % size.height
                                val len = (22f + snapshot.windSpeedKmh * 0.8f).coerceIn(22f, 64f)
                                val endX = startX + baseVx * len
                                val endY = startY + baseVy * len
                                val fade = sin(t * PI).toFloat().coerceIn(0.15f, 0.85f)
                                drawLine(
                                    color = flowColor.copy(alpha = fade * 0.65f),
                                    start = Offset(startX, startY),
                                    end = Offset(endX, endY),
                                    strokeWidth = 3f,
                                    cap = StrokeCap.Round
                                )
                            }

                            // GeoSphere real spatial wind vectors if available
                            if (gridPts.isNotEmpty()) {
                                for (pt in gridPts) {
                                    val px = (halfW + (lonToTileX(pt.lon, zoom) - centerTileX) * tilePx).toFloat()
                                    val py = (halfH + (latToTileY(pt.lat, zoom) - centerTileY) * tilePx).toFloat()
                                    if (px < -16f || px > size.width + 16f || py < -16f || py > size.height + 16f) continue
                                    val speedMs = hypot(pt.uWind, pt.vWind)
                                    val speedKmh = speedMs * 3.6
                                    val angle = atan2(-pt.vWind, pt.uWind)
                                    val arrowLen = (14.0 + speedKmh * 0.5).coerceIn(14.0, 38.0).toFloat()
                                    val ex = px + cos(angle).toFloat() * arrowLen
                                    val ey = py + sin(angle).toFloat() * arrowLen
                                    val vecColor = windSpeedToColor(speedKmh)
                                    drawLine(
                                        color = vecColor.copy(alpha = 0.9f),
                                        start = Offset(px, py),
                                        end = Offset(ex, ey),
                                        strokeWidth = 3.2f,
                                        cap = StrokeCap.Round
                                    )
                                    drawCircle(
                                        color = vecColor,
                                        radius = 3.5f,
                                        center = Offset(ex, ey)
                                    )
                                }
                            }
                        }

                        RadarLayer.TEMP -> {
                            val gridPts = radarData.geoGridPoints
                            if (gridPts.isNotEmpty()) {
                                for (pt in gridPts) {
                                    val px = (halfW + (lonToTileX(pt.lon, zoom) - centerTileX) * tilePx).toFloat()
                                    val py = (halfH + (latToTileY(pt.lat, zoom) - centerTileY) * tilePx).toFloat()
                                    if (px < -60f || px > size.width + 60f || py < -60f || py > size.height + 60f) continue
                                    val c = tempToHeatmapColor(pt.tempC)
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(c.copy(alpha = 0.42f), Color.Transparent),
                                            center = Offset(px, py),
                                            radius = 74f
                                        ),
                                        radius = 74f,
                                        center = Offset(px, py)
                                    )
                                }
                                // Crisp temperature badges on a subset of grid points
                                val stride = (gridPts.size / 12).coerceAtLeast(1)
                                drawIntoCanvas { canvas ->
                                    for (i in gridPts.indices step stride) {
                                        val pt = gridPts[i]
                                        val px = (halfW + (lonToTileX(pt.lon, zoom) - centerTileX) * tilePx).toFloat()
                                        val py = (halfH + (latToTileY(pt.lat, zoom) - centerTileY) * tilePx).toFloat()
                                        if (px < 24f || px > size.width - 24f || py < 24f || py > size.height - 24f) continue
                                        val displayVal = if (useFahrenheit) {
                                            (pt.tempC * 9.0 / 5.0 + 32.0).roundToInt()
                                        } else {
                                            pt.tempC.roundToInt()
                                        }
                                        canvas.nativeCanvas.drawText("${displayVal}°", px, py + 8f, textPaint)
                                    }
                                }
                            } else {
                                val c = tempToHeatmapColor(snapshot.currentTempC)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(c.copy(alpha = 0.46f), Color.Transparent),
                                        center = Offset(halfW, halfH),
                                        radius = size.minDimension * 0.65f
                                    ),
                                    radius = size.minDimension * 0.65f,
                                    center = Offset(halfW, halfH)
                                )
                            }
                        }
                    }

                    // 2b. Keyless Esri Dark Gray Reference Labels (City / District / Road names on top)
                    for (dy in -1..1) {
                        for (dx in -1..1) {
                            val tx = ((cx + dx) % (maxTile + 1) + (maxTile + 1)) % (maxTile + 1)
                            val ty = (cy + dy).coerceIn(0, maxTile)
                            val left = (halfW + ((cx + dx) - centerTileX) * tilePx).roundToInt()
                            val top = (halfH + ((cy + dy) - centerTileY) * tilePx).roundToInt()
                            val refUrl = "https://services.arcgisonline.com/arcgis/rest/services/Canvas/World_Dark_Gray_Reference/MapServer/tile/$zoom/$ty/$tx"
                            val refBmp = loadedTiles[refUrl]
                            if (refBmp != null) {
                                drawImage(
                                    image = refBmp,
                                    dstOffset = IntOffset(left, top),
                                    dstSize = IntSize(tilePx.roundToInt() + 1, tilePx.roundToInt() + 1),
                                    alpha = 0.92f
                                )
                            }
                        }
                    }

                    // 3. Pulsing GPS Location Pin at Center
                    val pulseRadius = 10f + pinPulse * 22f
                    drawCircle(
                        color = Color(0xFF38BDF8).copy(alpha = (1f - pinPulse) * 0.55f),
                        radius = pulseRadius,
                        center = Offset(halfW, halfH)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 7.5f,
                        center = Offset(halfW, halfH)
                    )
                    drawCircle(
                        color = Color(0xFF0EA5E9),
                        radius = 5f,
                        center = Offset(halfW, halfH)
                    )
                }

                // Zoom Controls Overlay (Top-Right)
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC0D1829),
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        IconButton(
                            onClick = { if (zoom < 13) zoom++ },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("radar_zoom_in")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_radar_zoom_in),
                                tint = FrostWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC0D1829),
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        IconButton(
                            onClick = { if (zoom > 7) zoom-- },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("radar_zoom_out")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = stringResource(R.string.cd_radar_zoom_out),
                                tint = FrostWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Location Pill Overlay (Top-Left)
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xCC0D1829),
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Text(
                        text = snapshot.location.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = FrostWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // RainViewer Play/Pause + Timeline Slider
            if (activeLayer == RadarLayer.RAIN && radarData.frames.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = atmosphere.accentPrimary.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, atmosphere.accentPrimary.copy(alpha = 0.6f))
                    ) {
                        IconButton(
                            onClick = { isPlaying = !isPlaying },
                            modifier = Modifier.testTag("radar_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.cd_radar_play_pause),
                                tint = atmosphere.accentPrimary
                            )
                        }
                    }
                    Slider(
                        value = frameIndex.toFloat(),
                        onValueChange = {
                            isPlaying = false
                            frameIndex = it.roundToInt().coerceIn(0, radarData.frames.lastIndex)
                        },
                        valueRange = 0f..radarData.frames.lastIndex.toFloat(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("radar_timeline_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = atmosphere.accentPrimary,
                            activeTrackColor = atmosphere.accentPrimary,
                            inactiveTrackColor = Color(0x33FFFFFF)
                        )
                    )
                }
            }

            // Dynamic Legend Bar
            RadarLegendBar(activeLayer = activeLayer)
        }
    }
}

@Composable
private fun RadarLegendBar(activeLayer: RadarLayer) {
    val (leftLabel, rightLabel, gradientColors) = when (activeLayer) {
        RadarLayer.RAIN -> Triple(
            "Leicht",
            "Starkregen / Hagel",
            listOf(Color(0xFF38BDF8), Color(0xFF2563EB), Color(0xFFFACC15), Color(0xFFEF4444))
        )
        RadarLayer.WIND -> Triple(
            "Brise",
            "Sturm > 60 km/h",
            listOf(Color(0xFF38BDF8), Color(0xFF2DD4BF), Color(0xFFFACC15), Color(0xFFF87171))
        )
        RadarLayer.TEMP -> Triple(
            "Kalt (-4°)",
            "Heiß (+28°)",
            listOf(Color(0xFF38BDF8), Color(0xFF2DD4BF), Color(0xFF4ADE80), Color(0xFFFACC15), Color(0xFFF87171))
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Brush.horizontalGradient(gradientColors))
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = leftLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MistSilver
            )
            Text(
                text = rightLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MistSilver
            )
        }
    }
}
