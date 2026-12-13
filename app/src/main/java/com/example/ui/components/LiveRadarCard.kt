package com.example.ui.components

import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.RectF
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
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.rounded.MyLocation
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
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.LocalAtmosphereColors
import com.example.ui.theme.MistSilver
import com.example.ui.theme.SkyObsidian
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

private object RadarTileCache {
    private val cache = ConcurrentHashMap<String, ImageBitmap>()

    fun get(url: String): ImageBitmap? = cache[url]

    suspend fun load(primaryUrl: String, fallbackUrl: String? = null): ImageBitmap? {
        cache[primaryUrl]?.let { return it }
        return withContext(Dispatchers.IO) {
            fetchOne(primaryUrl)?.also {
                if (cache.size > 160) cache.clear()
                cache[primaryUrl] = it
            } ?: fallbackUrl?.let { fb ->
                fetchOne(fb)?.also {
                    if (cache.size > 160) cache.clear()
                    cache[primaryUrl] = it
                }
            }
        }
    }

    private fun fetchOne(url: String): ImageBitmap? = runCatching {
        val request = Request.Builder().url(url).build()
        OpenMeteoNetwork.sharedHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@runCatching null
            val bytes = response.body?.bytes() ?: return@runCatching null
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }
    }.getOrNull()
}

private fun isTileInsideAustriaStrict(lat: Double, lon: Double): Boolean =
    lat in 46.38..49.01 && lon in 9.53..17.15

private fun lonToTileX(lon: Double, zoom: Int): Double =
    (lon + 180.0) / 360.0 * 2.0.pow(zoom)

private fun latToTileY(lat: Double, zoom: Int): Double {
    val rad = lat.coerceIn(-85.0511, 85.0511) * PI / 180.0
    return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * 2.0.pow(zoom)
}

private fun tileToLatLon(tileX: Double, tileY: Double, zoom: Int): Pair<Double, Double> {
    val n = 2.0.pow(zoom)
    val lon = ((tileX / n) * 360.0 - 180.0 + 540.0) % 360.0 - 180.0
    val nRad = PI - (2.0 * PI * tileY) / n
    val lat = (180.0 / PI * atan(0.5 * (exp(nRad) - exp(-nRad)))).coerceIn(-82.0, 82.0)
    return lat to lon
}

private fun tempToBadgeColor(tempC: Double): Color = when {
    tempC <= -4.0 -> Color(0xFF2563EB)
    tempC <= 2.0 -> Color(0xFF0284C7)
    tempC <= 9.0 -> Color(0xFF059669)
    tempC <= 16.0 -> Color(0xFF65A30D)
    tempC <= 23.0 -> Color(0xFFD97706)
    else -> Color(0xFFDC2626)
}

private fun windSpeedToColor(speedKmh: Double): Color = when {
    speedKmh < 12.0 -> Color(0xFF0284C7)
    speedKmh < 28.0 -> Color(0xFF0D9488)
    speedKmh < 48.0 -> Color(0xFFD97706)
    else -> Color(0xFFDC2626)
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
    val homeLat = snapshot.location.latitude
    val homeLon = snapshot.location.longitude

    var zoom by remember { mutableIntStateOf(11) }
    var viewLat by remember(homeLat, homeLon) { mutableDoubleStateOf(homeLat) }
    var viewLon by remember(homeLat, homeLon) { mutableDoubleStateOf(homeLon) }
    var isPlaying by remember { mutableStateOf(true) }
    var frameIndex by remember(radarData.frames) {
        mutableIntStateOf((radarData.frames.size - 1).coerceAtLeast(0))
    }

    val loadedTiles = remember { mutableStateMapOf<String, ImageBitmap>() }
    val centerTileX = remember(viewLat, viewLon, zoom) { lonToTileX(viewLon, zoom) }
    val centerTileY = remember(viewLat, viewLon, zoom) { latToTileY(viewLat, zoom) }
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

    // Load razor-sharp basemap.at street tiles per-tile inside Austria (with OpenStreetMap fallback / global)
    LaunchedEffect(centerTileX.toInt(), centerTileY.toInt(), zoom) {
        val cx = floor(centerTileX).toInt()
        val cy = floor(centerTileY).toInt()
        val maxTile = (1 shl zoom) - 1
        for (dy in -1..1) {
            for (dx in -1..1) {
                val tx = ((cx + dx) % (maxTile + 1) + (maxTile + 1)) % (maxTile + 1)
                val ty = (cy + dy).coerceIn(0, maxTile)
                val (tileLat, tileLon) = tileToLatLon(tx + 0.5, ty + 0.5, zoom)
                val tileInAustria = isTileInsideAustriaStrict(tileLat, tileLon)
                val osmUrl = "https://tile.openstreetmap.org/$zoom/$tx/$ty.png"
                val primaryUrl = if (tileInAustria) {
                    "https://mapsneu.wien.gv.at/basemap/geolandbasemap/normal/google3857/$zoom/$ty/$tx.png"
                } else {
                    osmUrl
                }
                if (!loadedTiles.containsKey(primaryUrl)) {
                    val cached = RadarTileCache.get(primaryUrl)
                    if (cached != null) {
                        loadedTiles[primaryUrl] = cached
                    } else {
                        val bmp = RadarTileCache.load(primaryUrl, if (tileInAustria) osmUrl else null)
                        if (bmp != null) loadedTiles[primaryUrl] = bmp
                    }
                }
            }
        }
    }

    // Load RainViewer radar tiles capped at max zoom 7 (free tier limit) and overscaled smoothly
    val rvZoom = zoom.coerceAtMost(7)
    val rvCenterTileX = remember(viewLat, viewLon, rvZoom) { lonToTileX(viewLon, rvZoom) }
    val rvCenterTileY = remember(viewLat, viewLon, rvZoom) { latToTileY(viewLat, rvZoom) }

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
            animation = tween(durationMillis = 4200, easing = LinearEasing),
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

    val statusPillText = remember(activeLayer, activeFrame, snapshot.precipitationMm, snapshot.windSpeedKmh, snapshot.currentTempC, zoom, useFahrenheit) {
        when (activeLayer) {
            RadarLayer.RAIN -> {
                if (activeFrame != null) {
                    val hm = SimpleDateFormat("HH:mm", Locale.GERMAN).format(Date(activeFrame.epochSeconds * 1000L))
                    if (snapshot.precipitationMm < 0.05) {
                        if (zoom >= 10) "Radar $hm · Trocken (Tippe Region)" else "Radar $hm · Trocken"
                    } else {
                        "Radar $hm · Niederschlag aktiv"
                    }
                } else {
                    "RainViewer wird geladen…"
                }
            }
            RadarLayer.WIND -> "Wind · ${snapshot.windSpeedKmh} km/h"
            RadarLayer.TEMP -> {
                val tVal = if (useFahrenheit) (snapshot.currentTempC * 9.0 / 5.0 + 32.0).roundToInt() else snapshot.currentTempC.roundToInt()
                "Temperatur · ${tVal}° (${radarData.geoGridPoints.size.coerceAtLeast(1)} Live-Punkte)"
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
                            text = "Wetterkarte heute · ${snapshot.location.name}",
                            style = MaterialTheme.typography.titleMedium,
                            color = FrostWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when (activeLayer) {
                                RadarLayer.RAIN -> "${stringResource(R.string.radar_subtitle_rain)} · ${String.format(Locale.US, "%.3f°N, %.3f°O", homeLat, homeLon)}"
                                RadarLayer.WIND -> "${stringResource(R.string.radar_subtitle_wind)} · ${String.format(Locale.US, "%.3f°N, %.3f°O", homeLat, homeLon)}"
                                RadarLayer.TEMP -> "${stringResource(R.string.radar_subtitle_temp)} · ${String.format(Locale.US, "%.3f°N, %.3f°O", homeLat, homeLon)}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MistSilver,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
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
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) SkyObsidian else FrostWhite,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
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

            // Interactive Razor-Sharp Street Radar Map Canvas with Drag-to-Pan
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFE5ECF2))
                    .pointerInput(zoom) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val curX = lonToTileX(viewLon, zoom) - (dragAmount.x / 256.0)
                            val curY = latToTileY(viewLat, zoom) - (dragAmount.y / 256.0)
                            val (nLat, nLon) = tileToLatLon(curX, curY, zoom)
                            viewLat = nLat
                            viewLon = nLon
                        }
                    }
            ) {
                val badgeBgPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
                val badgeBorderPaint = remember {
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 3f
                        color = android.graphics.Color.WHITE
                    }
                }
                val badgeTextPaint = remember {
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.WHITE
                        textSize = 27f
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                }
                val windSpeedPaint = remember {
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.WHITE
                        textSize = 22f
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val tilePx = 256f
                    val halfW = size.width / 2f
                    val halfH = size.height / 2f
                    val cx = floor(centerTileX).toInt()
                    val cy = floor(centerTileY).toInt()
                    val maxTile = (1 shl zoom) - 1

                    // 0. Clean cartographic fallback grid underneath so the map never looks broken if tiles are slow/offline
                    val gridStep = 64f
                    var gx = 0f
                    while (gx < size.width) {
                        drawLine(
                            color = Color(0x22334155),
                            start = Offset(gx, 0f),
                            end = Offset(gx, size.height),
                            strokeWidth = 1.5f
                        )
                        gx += gridStep
                    }
                    var gy = 0f
                    while (gy < size.height) {
                        drawLine(
                            color = Color(0x22334155),
                            start = Offset(0f, gy),
                            end = Offset(size.width, gy),
                            strokeWidth = 1.5f
                        )
                        gy += gridStep
                    }

                    // 1. Razor-Sharp Street Map Tiles (per-tile basemap.at in Austria / OSM globally)
                    for (dy in -1..1) {
                        for (dx in -1..1) {
                            val tx = ((cx + dx) % (maxTile + 1) + (maxTile + 1)) % (maxTile + 1)
                            val ty = (cy + dy).coerceIn(0, maxTile)
                            val left = (halfW + ((cx + dx) - centerTileX) * tilePx).roundToInt()
                            val top = (halfH + ((cy + dy) - centerTileY) * tilePx).roundToInt()
                            val (tileLat, tileLon) = tileToLatLon(tx + 0.5, ty + 0.5, zoom)
                            val tileInAustria = isTileInsideAustriaStrict(tileLat, tileLon)
                            val osmUrl = "https://tile.openstreetmap.org/$zoom/$tx/$ty.png"
                            val primaryUrl = if (tileInAustria) {
                                "https://mapsneu.wien.gv.at/basemap/geolandbasemap/normal/google3857/$zoom/$ty/$tx.png"
                            } else {
                                osmUrl
                            }
                            val baseBmp = loadedTiles[primaryUrl]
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
                    val pts: List<GeoGridPoint> = radarData.geoGridPoints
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
                                                alpha = 0.74f
                                            )
                                        }
                                    }
                                }
                            }
                            // Live mm/h badges for wet stations
                            drawIntoCanvas { canvas ->
                                for (pt in pts) {
                                    if (pt.precipMm <= 0.05) continue
                                    val px = (halfW + (lonToTileX(pt.lon, zoom) - centerTileX) * tilePx).toFloat()
                                    val py = (halfH + (latToTileY(pt.lat, zoom) - centerTileY) * tilePx).toFloat()
                                    if (px < 36f || px > size.width - 36f || py < 60f || py > size.height - 30f) continue
                                    val label = String.format(Locale.GERMAN, "%.1f mm", pt.precipMm)
                                    val wPill = (badgeTextPaint.measureText(label) + 28f).coerceAtLeast(80f)
                                    val rect = RectF(px - wPill / 2f, py - 24f, px + wPill / 2f, py + 24f)
                                    badgeBgPaint.color = Color(0xFF0284C7).toArgb()
                                    canvas.nativeCanvas.drawRoundRect(rect, 99f, 99f, badgeBgPaint)
                                    canvas.nativeCanvas.drawRoundRect(rect, 99f, 99f, badgeBorderPaint)
                                    canvas.nativeCanvas.drawText(label, px, py + 9f, badgeTextPaint)
                                }
                            }
                        }

                        RadarLayer.WIND -> {
                            // Subtle flowing wind ribbons (refined, never crude bars)
                            val fallbackRad = ((snapshot.windDirectionDeg + 180) % 360) * PI / 180.0
                            val baseVx = sin(fallbackRad).toFloat()
                            val baseVy = -cos(fallbackRad).toFloat()
                            val flowColor = windSpeedToColor(snapshot.windSpeedKmh.toDouble())
                            val maxAlpha = if (snapshot.windSpeedKmh < 4) 0.28f else 0.56f
                            for (i in 0 until 18) {
                                val seedX = ((i * 73 + 11) % 100) / 100f
                                val seedY = ((i * 41 + 23) % 100) / 100f
                                val t = (animPhase + i * 0.17f) % 1f
                                val startX = ((seedX * size.width + baseVx * t * 110f) % size.width + size.width) % size.width
                                val startY = ((seedY * size.height + baseVy * t * 110f) % size.height + size.height) % size.height
                                val len = (18f + snapshot.windSpeedKmh * 0.9f).coerceIn(18f, 68f)
                                val fade = sin(t * PI).toFloat().coerceIn(0.1f, 1f) * maxAlpha
                                drawLine(
                                    color = flowColor.copy(alpha = fade),
                                    start = Offset(startX, startY),
                                    end = Offset(startX + baseVx * len, startY + baseVy * len),
                                    strokeWidth = 3.5f,
                                    cap = StrokeCap.Round
                                )
                            }

                            // Crisp meteorological Wind Station Badges with directional arrow + km/h pill
                            val displayWindPts = if (pts.isNotEmpty()) pts else listOf(
                                GeoGridPoint(homeLat, homeLon, snapshot.currentTempC, snapshot.windSpeedKmh.toDouble(), snapshot.windDirectionDeg, snapshot.precipitationMm)
                            )
                            for (pt in displayWindPts) {
                                val px = (halfW + (lonToTileX(pt.lon, zoom) - centerTileX) * tilePx).toFloat()
                                val py = (halfH + (latToTileY(pt.lat, zoom) - centerTileY) * tilePx).toFloat()
                                if (px < 40f || px > size.width - 40f || py < 78f || py > size.height - 46f) continue
                                val col = windSpeedToColor(pt.windSpeedKmh)
                                drawCircle(color = Color(0xE80A1426), radius = 28f, center = Offset(px, py))
                                drawCircle(color = col, radius = 28f, center = Offset(px, py), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4.5f))

                                // Sleek directional triangle arrow pointing in true wind flow direction
                                rotate(degrees = (pt.windDirectionDeg + 180f) % 360f, pivot = Offset(px, py - 4f)) {
                                    val arrowPath = Path().apply {
                                        moveTo(px, py - 18f)
                                        lineTo(px + 9f, py + 5f)
                                        lineTo(px, py - 1f)
                                        lineTo(px - 9f, py + 5f)
                                        close()
                                    }
                                    drawPath(path = arrowPath, color = Color.White)
                                }

                                // Speed pill underneath
                                drawIntoCanvas { canvas ->
                                    val label = "${pt.windSpeedKmh.roundToInt()} km/h"
                                    val lw = windSpeedPaint.measureText(label) + 20f
                                    val rect = RectF(px - lw / 2f, py + 18f, px + lw / 2f, py + 44f)
                                    badgeBgPaint.color = col.toArgb()
                                    canvas.nativeCanvas.drawRoundRect(rect, 99f, 99f, badgeBgPaint)
                                    canvas.nativeCanvas.drawText(label, px, py + 38f, windSpeedPaint)
                                }
                            }
                        }

                        RadarLayer.TEMP -> {
                            val displayTempPts = if (pts.isNotEmpty()) pts else listOf(
                                GeoGridPoint(homeLat, homeLon, snapshot.currentTempC, snapshot.windSpeedKmh.toDouble(), snapshot.windDirectionDeg, snapshot.precipitationMm)
                            )
                            // Gentle translucent thermal glow (street names remain 100% sharp underneath!)
                            for (pt in displayTempPts) {
                                val px = (halfW + (lonToTileX(pt.lon, zoom) - centerTileX) * tilePx).toFloat()
                                val py = (halfH + (latToTileY(pt.lat, zoom) - centerTileY) * tilePx).toFloat()
                                if (px < -80f || px > size.width + 80f || py < -80f || py > size.height + 80f) continue
                                val c = tempToBadgeColor(pt.tempC)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(c.copy(alpha = 0.28f), Color.Transparent),
                                        center = Offset(px, py),
                                        radius = 120f
                                    ),
                                    radius = 120f,
                                    center = Offset(px, py)
                                )
                            }
                            // Glossy Apple-Weather-style temperature pills
                            drawIntoCanvas { canvas ->
                                for (pt in displayTempPts) {
                                    val px = (halfW + (lonToTileX(pt.lon, zoom) - centerTileX) * tilePx).toFloat()
                                    val py = (halfH + (latToTileY(pt.lat, zoom) - centerTileY) * tilePx).toFloat()
                                    if (px < 36f || px > size.width - 36f || py < 78f || py > size.height - 32f) continue
                                    val displayVal = if (useFahrenheit) {
                                        (pt.tempC * 9.0 / 5.0 + 32.0).roundToInt()
                                    } else {
                                        pt.tempC.roundToInt()
                                    }
                                    val label = "${displayVal}°"
                                    val wPill = (badgeTextPaint.measureText(label) + 32f).coerceAtLeast(66f)
                                    val rect = RectF(px - wPill / 2f, py - 24f, px + wPill / 2f, py + 24f)
                                    badgeBgPaint.color = tempToBadgeColor(pt.tempC).toArgb()
                                    canvas.nativeCanvas.drawRoundRect(rect, 99f, 99f, badgeBgPaint)
                                    canvas.nativeCanvas.drawRoundRect(rect, 99f, 99f, badgeBorderPaint)
                                    canvas.nativeCanvas.drawText(label, px, py + 10f, badgeTextPaint)
                                }
                            }
                        }
                    }

                    // 3. Exact Home GPS Pin + Active Location Name Pill (moves accurately with map pan!)
                    val homePx = (halfW + (lonToTileX(homeLon, zoom) - centerTileX) * tilePx).toFloat()
                    val homePy = (halfH + (latToTileY(homeLat, zoom) - centerTileY) * tilePx).toFloat()
                    if (homePx > -24f && homePx < size.width + 24f && homePy > -24f && homePy < size.height + 24f) {
                        val pulseRadius = 11f + pinPulse * 20f
                        drawCircle(
                            color = Color(0xFF0284C7).copy(alpha = (1f - pinPulse) * 0.5f),
                            radius = pulseRadius,
                            center = Offset(homePx, homePy)
                        )
                        drawCircle(color = Color.White, radius = 8.5f, center = Offset(homePx, homePy))
                        drawCircle(color = Color(0xFF0284C7), radius = 5.5f, center = Offset(homePx, homePy))

                        if (homePy > 92f && homePy < size.height - 28f) {
                            drawIntoCanvas { canvas ->
                                val rawName = snapshot.location.name
                                val pinLabel = if (rawName.length > 24) rawName.take(23) + "…" else rawName
                                val wPill = (windSpeedPaint.measureText(pinLabel) + 28f).coerceAtLeast(76f)
                                val pillCy = homePy - 34f
                                val rect = RectF(homePx - wPill / 2f, pillCy - 18f, homePx + wPill / 2f, pillCy + 18f)
                                badgeBgPaint.color = Color(0xE0081020).toArgb()
                                canvas.nativeCanvas.drawRoundRect(rect, 99f, 99f, badgeBgPaint)
                                canvas.nativeCanvas.drawRoundRect(rect, 99f, 99f, badgeBorderPaint)
                                canvas.nativeCanvas.drawText(pinLabel, homePx, pillCy + 8f, windSpeedPaint)
                            }
                        }
                    }
                }

                // Top-Left HUD: Live Status Pill + Region / Stadt / Straße Quick Presets
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xDF081020),
                        border = BorderStroke(1.dp, Color(0x40FFFFFF))
                    ) {
                        Text(
                            text = statusPillText,
                            style = MaterialTheme.typography.labelSmall,
                            color = FrostWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("Region" to 8, "Stadt" to 11, "Straße" to 14).forEach { (lbl, targetZ) ->
                            val isActive = (lbl == "Region" && zoom <= 9) ||
                                (lbl == "Stadt" && zoom in 10..12) ||
                                (lbl == "Straße" && zoom >= 13)
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        zoom = targetZ
                                        if (targetZ >= 14) {
                                            viewLat = homeLat
                                            viewLon = homeLon
                                        }
                                    }
                                    .testTag("radar_preset_${lbl.lowercase()}"),
                                shape = RoundedCornerShape(999.dp),
                                color = if (isActive) Color(0xEA0284C7) else Color(0xD6081020),
                                border = BorderStroke(1.dp, if (isActive) Color(0xFF7DD3FC) else Color(0x40FFFFFF))
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = FrostWhite,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Top-Right Zoom & Re-Center Controls
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xDF081020),
                        border = BorderStroke(1.dp, Color(0x44FFFFFF))
                    ) {
                        IconButton(
                            onClick = { if (zoom < 15) zoom++ },
                            modifier = Modifier
                                .size(38.dp)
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
                        color = Color(0xDF081020),
                        border = BorderStroke(1.dp, Color(0x44FFFFFF))
                    ) {
                        IconButton(
                            onClick = { if (zoom > 7) zoom-- },
                            modifier = Modifier
                                .size(38.dp)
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
                    Surface(
                        shape = CircleShape,
                        color = Color(0xDF081020),
                        border = BorderStroke(1.dp, Color(0x44FFFFFF))
                    ) {
                        IconButton(
                            onClick = {
                                viewLat = homeLat
                                viewLon = homeLon
                            },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("radar_recenter")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = stringResource(R.string.cd_use_current_location),
                                tint = Color(0xFF7DD3FC),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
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
            "Leichter Regen",
            "Stark / Hagel",
            listOf(Color(0xFF38BDF8), Color(0xFF2563EB), Color(0xFFF59E0B), Color(0xFFEF4444), Color(0xFFA855F7))
        )
        RadarLayer.WIND -> Triple(
            "Windstill",
            "Sturm (60+ km/h)",
            listOf(Color(0xFF0284C7), Color(0xFF0D9488), Color(0xFFD97706), Color(0xFFDC2626))
        )
        RadarLayer.TEMP -> Triple(
            "Frost (-5°)",
            "Hitze (+30°)",
            listOf(Color(0xFF2563EB), Color(0xFF0284C7), Color(0xFF059669), Color(0xFFD97706), Color(0xFFDC2626))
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
