package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.local.UserSettings
import com.example.data.remote.NetworkModule
import com.example.domain.model.WeatherLocation
import com.example.domain.model.WeatherMappers
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.viewmodel.WeatherUiState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan

@Composable
fun MapScreen(
    uiState: WeatherUiState,
    savedLocations: List<WeatherLocation>,
    settings: UserSettings,
    onLoadRadar: () -> Unit,
    onSelectLocation: (WeatherLocation) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val context = LocalContext.current

    val tileImageLoader = remember(context) {
        ImageLoader.Builder(context)
            .okHttpClient(NetworkModule.okHttpClient)
            .build()
    }

    LaunchedEffect(uiState.isOnline) {
        if (uiState.isOnline && uiState.radarTimeline == null) {
            onLoadRadar()
        }
    }

    val activeLoc = uiState.forecast?.location
    var centerLat by remember { mutableDoubleStateOf(activeLoc?.latitude ?: 7.8731) }
    var centerLon by remember { mutableDoubleStateOf(activeLoc?.longitude ?: 80.7718) }
    var zoom by remember { mutableIntStateOf(if (activeLoc != null) 7 else 6) }
    var showRadarLayer by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(false) }
    var frameIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(activeLoc?.locationKey) {
        if (activeLoc != null) {
            centerLat = activeLoc.latitude
            centerLon = activeLoc.longitude
        }
    }

    val frames = uiState.radarTimeline?.frames.orEmpty()
    LaunchedEffect(frames.size) {
        if (frames.isNotEmpty() && frameIndex >= frames.size) {
            frameIndex = (frames.size - 1).coerceAtLeast(0)
        }
    }

    LaunchedEffect(isPlaying, frames.size) {
        while (isPlaying && frames.isNotEmpty()) {
            delay(750)
            frameIndex = (frameIndex + 1) % frames.size
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = strings.mapTitle,
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = strings.attributionRadarMap,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilterChip(
                selected = showRadarLayer,
                onClick = { showRadarLayer = !showRadarLayer },
                label = { Text(strings.mapLayerRadar) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Layers,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                modifier = Modifier.testTag("map_radar_toggle_chip"),
            )
        }

        if (!uiState.isOnline) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp),
                        )
                        Text(
                            text = strings.mapOfflineTitle,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = strings.mapOfflineDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
                    .background(if (isDark) Color(0xFF0A1220) else Color(0xFFD8E8F8)),
            ) {
                val density = LocalDensity.current
                val widthPx = with(density) { maxWidth.toPx() }
                val heightPx = with(density) { maxHeight.toPx() }
                val tilePx = with(density) { 256.dp.toPx() }

                val worldCenterX = lonToWorldX(centerLon, zoom)
                val worldCenterY = latToWorldY(centerLat, zoom)
                val maxTileIndex = (1 shl zoom) - 1

                val tilesHalfW = (widthPx / tilePx / 2f).toInt() + 2
                val tilesHalfH = (heightPx / tilePx / 2f).toInt() + 2
                val centerTileX = floor(worldCenterX).toInt()
                val centerTileY = floor(worldCenterY).toInt()

                val activeFrame = frames.getOrNull(frameIndex)
                val radarHost = uiState.radarTimeline?.host ?: "https://tilecache.rainviewer.com"

                // Pan gesture layer
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(zoom) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val newWorldX = (lonToWorldX(centerLon, zoom) - dragAmount.x / tilePx)
                                val newWorldY = (latToWorldY(centerLat, zoom) - dragAmount.y / tilePx)
                                centerLon = worldXToLon(newWorldX, zoom)
                                centerLat = worldYToLat(newWorldY, zoom)
                            }
                        },
                ) {
                    // Render real CARTO / OSM Base Tiles + RainViewer Radar Overlay Tiles
                    for (dy in -tilesHalfH..tilesHalfH) {
                        val ty = centerTileY + dy
                        if (ty < 0 || ty > maxTileIndex) continue
                        for (dx in -tilesHalfW..tilesHalfW) {
                            val rawTx = centerTileX + dx
                            val n = 1 shl zoom
                            val tx = ((rawTx % n) + n) % n

                            val screenX = widthPx / 2f + (rawTx - worldCenterX) * tilePx
                            val screenY = heightPx / 2f + (ty - worldCenterY) * tilePx

                            val baseTileUrl = if (isDark) {
                                "https://basemaps.cartocdn.com/dark_all/$zoom/$tx/$ty.png"
                            } else {
                                "https://basemaps.cartocdn.com/rastertiles/voyager/$zoom/$tx/$ty.png"
                            }

                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(baseTileUrl)
                                    .crossfade(false)
                                    .build(),
                                imageLoader = tileImageLoader,
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier
                                    .offset { IntOffset(screenX.roundToInt(), screenY.roundToInt()) }
                                    .size(256.dp),
                            )

                            if (showRadarLayer && activeFrame != null) {
                                val radarUrl = "$radarHost${activeFrame.path}/256/$zoom/$tx/$ty/2/1_1.png"
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(radarUrl)
                                        .crossfade(false)
                                        .build(),
                                    imageLoader = tileImageLoader,
                                    contentDescription = null,
                                    alpha = 0.70f,
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier
                                        .offset { IntOffset(screenX.roundToInt(), screenY.roundToInt()) }
                                        .size(256.dp),
                                )
                            }
                        }
                    }

                    // Render Saved & Active Location Pins
                    val pins = buildList {
                        addAll(savedLocations)
                        if (activeLoc != null && savedLocations.none { it.locationKey == activeLoc.locationKey }) {
                            add(activeLoc)
                        }
                    }

                    pins.forEach { loc ->
                        val wx = lonToWorldX(loc.longitude, zoom)
                        val wy = latToWorldY(loc.latitude, zoom)
                        val px = widthPx / 2f + (wx - worldCenterX) * tilePx
                        val py = heightPx / 2f + (wy - worldCenterY) * tilePx
                        val isActive = activeLoc?.locationKey == loc.locationKey

                        if (px in -120f..(widthPx + 120f) && py in -120f..(heightPx + 120f)) {
                            Surface(
                                modifier = Modifier
                                    .offset { IntOffset((px - 44).roundToInt(), (py - 28).roundToInt()) }
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        onSelectLocation(loc)
                                        centerLat = loc.latitude
                                        centerLon = loc.longitude
                                    },
                                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                shadowElevation = 4.dp,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.5.dp,
                                    if (isActive) Color.White else MaterialTheme.colorScheme.primary,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = loc.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (isActive) {
                                        uiState.forecast?.let { currentForecast ->
                                            Text(
                                                text = WeatherMappers.formatTempShort(
                                                    currentForecast.current.temperatureC,
                                                    settings.temperatureUnit,
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Zoom + Recenter Controls
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shadowElevation = 4.dp,
                    ) {
                        Column {
                            IconButton(
                                onClick = { if (zoom < 10) zoom += 1 },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("map_zoom_in"),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Zoom In")
                            }
                            IconButton(
                                onClick = { if (zoom > 3) zoom -= 1 },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("map_zoom_out"),
                            ) {
                                Icon(Icons.Outlined.Remove, contentDescription = "Zoom Out")
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shadowElevation = 4.dp,
                    ) {
                        IconButton(
                            onClick = {
                                if (activeLoc != null) {
                                    centerLat = activeLoc.latitude
                                    centerLon = activeLoc.longitude
                                    zoom = 7
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("map_recenter"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MyLocation,
                                contentDescription = strings.mapRecenter,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                // Radar Timeline Control Overlay
                if (showRadarLayer) {
                    Card(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        ),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            if (uiState.isLoadingRadar) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text(strings.mapLayerRadar, style = MaterialTheme.typography.labelLarge)
                                }
                            } else if (uiState.radarError || frames.isEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = strings.errApiUnavailable,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedButton(onClick = onLoadRadar) {
                                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.retryButton)
                                    }
                                }
                            } else if (activeFrame != null) {
                                val timeText = SimpleDateFormat("HH:mm", Locale.getDefault())
                                    .format(Date(activeFrame.timeEpochSec * 1000L))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    IconButton(
                                        onClick = { isPlaying = !isPlaying },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                            .testTag("map_play_pause_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                            contentDescription = if (isPlaying) strings.mapPause else strings.mapPlay,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.mapRadarTimestamp(timeText, activeFrame.isNowcast),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (activeFrame.isNowcast) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                        )
                                        Slider(
                                            value = frameIndex.toFloat(),
                                            onValueChange = {
                                                isPlaying = false
                                                frameIndex = it.roundToInt().coerceIn(0, frames.lastIndex)
                                            },
                                            valueRange = 0f..frames.lastIndex.coerceAtLeast(1).toFloat(),
                                            modifier = Modifier.height(28.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun lonToWorldX(lon: Double, zoom: Int): Double {
    val n = 2.0.pow(zoom)
    return ((lon + 180.0) / 360.0) * n
}

private fun latToWorldY(lat: Double, zoom: Int): Double {
    val clamped = lat.coerceIn(-85.0511, 85.0511)
    val rad = Math.toRadians(clamped)
    val n = 2.0.pow(zoom)
    return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * n
}

private fun worldXToLon(x: Double, zoom: Int): Double {
    val n = 2.0.pow(zoom)
    val lon = (x / n) * 360.0 - 180.0
    return ((lon + 540.0) % 360.0) - 180.0
}

private fun worldYToLat(y: Double, zoom: Int): Double {
    val n = 2.0.pow(zoom)
    val clampedY = y.coerceIn(0.0, n)
    val latRad = atan(sinh(PI * (1.0 - 2.0 * clampedY / n)))
    return Math.toDegrees(latRad).coerceIn(-85.0511, 85.0511)
}
