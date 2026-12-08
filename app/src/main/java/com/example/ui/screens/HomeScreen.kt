package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Umbrella
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.UserSettings
import com.example.domain.model.HourlyForecastPoint
import com.example.domain.model.WeatherForecast
import com.example.domain.model.WeatherMappers
import com.example.ui.components.DaylightArcCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.ForecastAlertsCard
import com.example.ui.components.LiveStatusChip
import com.example.ui.components.MetricTileCard
import com.example.ui.components.NewWeatherBrandBar
import com.example.ui.components.NoLocationWelcomeCard
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.WeatherAtmosphericBackground
import com.example.ui.components.WeatherConditionIcon
import com.example.ui.localization.AppStrings
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SolarGold
import com.example.ui.viewmodel.UiErrorKind
import com.example.ui.viewmodel.WeatherUiState
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: WeatherUiState,
    settings: UserSettings,
    onRefresh: () -> Unit,
    onRequestGps: () -> Unit,
    onOpenLocationSearch: () -> Unit,
    onOpenHourly: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val forecast = uiState.forecast

    WeatherAtmosphericBackground(
        weatherCode = forecast?.current?.weatherCode,
        isDay = forecast?.current?.isDay ?: true,
        modifier = modifier,
    ) {
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    NewWeatherBrandBar(
                        onSearchClick = onOpenLocationSearch,
                        onGpsClick = onRequestGps,
                        isLocatingGps = uiState.isLocatingGps,
                    )
                }

                if (forecast != null && (forecast.isFromCache || !uiState.isOnline)) {
                    item {
                        OfflineStatusBanner(fetchedAtMillis = forecast.fetchedAtMillis)
                    }
                }

                if (uiState.errorKind != UiErrorKind.NONE && (forecast == null || uiState.errorKind == UiErrorKind.GPS_DISABLED || uiState.errorKind == UiErrorKind.PERMISSION_DENIED)) {
                    item {
                        ErrorBanner(
                            errorKind = uiState.errorKind,
                            onRetry = if (uiState.errorKind == UiErrorKind.NO_INTERNET || uiState.errorKind == UiErrorKind.API_UNAVAILABLE) {
                                onRefresh
                            } else null,
                        )
                    }
                }

                if (uiState.isLoading && forecast == null) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                } else if (forecast == null) {
                    item {
                        NoLocationWelcomeCard(
                            onRequestGps = onRequestGps,
                            onSearchCity = onOpenLocationSearch,
                        )
                    }
                } else {
                    if (uiState.activeAlerts.isNotEmpty()) {
                        item {
                            ForecastAlertsCard(alerts = uiState.activeAlerts)
                        }
                    }

                    item {
                        HeroWeatherCard(
                            forecast = forecast,
                            settings = settings,
                            onCityClick = onOpenLocationSearch,
                        )
                    }

                    // 24h mini horizontal strip
                    val next24 = WeatherMappers.next24Hours(forecast)
                    if (next24.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = strings.next24Hours,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = strings.navHourly,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onOpenHourly)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .testTag("home_see_hourly_button"),
                                )
                            }
                        }

                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(next24.take(12), key = { it.timeIso }) { hour ->
                                    MiniHourlyTile(hour = hour, settings = settings)
                                }
                            }
                        }
                    }

                    // Quick metrics grid (Humidity, Wind, Rain Probability, UV Index)
                    item {
                        val currentHour = next24.firstOrNull()
                        val rainProb = currentHour?.precipitationProbability
                            ?: forecast.daily.firstOrNull()?.precipitationProbabilityMax
                            ?: 0
                        val uvNow = currentHour?.uvIndex ?: forecast.daily.firstOrNull()?.uvIndexMax ?: 0.0
                        val windDir = AppStrings.windDirectionLabel(forecast.current.windDirectionDeg, lang)
                        val windVal = WeatherMappers.formatWind(forecast.current.windSpeedKmh, settings.windSpeedUnit)

                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                MetricTileCard(
                                    icon = Icons.Outlined.WaterDrop,
                                    label = strings.humidity,
                                    value = "${forecast.current.humidityPercent}%",
                                    modifier = Modifier.weight(1f),
                                )
                                MetricTileCard(
                                    icon = Icons.Outlined.Air,
                                    label = strings.wind,
                                    value = windVal,
                                    subtitle = "$windDir (${forecast.current.windDirectionDeg}°)",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                MetricTileCard(
                                    icon = Icons.Outlined.Umbrella,
                                    label = strings.rainProbability,
                                    value = "$rainProb%",
                                    subtitle = "${String.format("%.1f", forecast.current.precipitationMm)} mm",
                                    modifier = Modifier.weight(1f),
                                )
                                MetricTileCard(
                                    icon = Icons.Outlined.WbSunny,
                                    label = strings.uvIndex,
                                    value = String.format("%.1f", uvNow),
                                    subtitle = AppStrings.uvCategoryLabel(uvNow, strings),
                                    accentColor = SolarGold,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    // Sunrise & Sunset Daylight Card
                    val today = forecast.daily.firstOrNull()
                    if (today != null && today.sunriseIso.isNotBlank() && today.sunsetIso.isNotBlank()) {
                        item {
                            val progress = computeDaylightProgress(
                                sunriseIso = today.sunriseIso,
                                sunsetIso = today.sunsetIso,
                                utcOffsetSeconds = forecast.utcOffsetSeconds,
                            )
                            DaylightArcCard(
                                sunriseIso = today.sunriseIso,
                                sunsetIso = today.sunsetIso,
                                progressFraction = progress,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroWeatherCard(
    forecast: WeatherForecast,
    settings: UserSettings,
    onCityClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val isDark = LocalIsDarkTheme.current
    val (dateStr, timeStr) = WeatherMappers.locationCurrentTimeFormatted(forecast.utcOffsetSeconds)
    val today = forecast.daily.firstOrNull()
    val hiStr = today?.let { WeatherMappers.formatTemp(it.tempMaxC, settings.temperatureUnit) } ?: "--"
    val loStr = today?.let { WeatherMappers.formatTemp(it.tempMinC, settings.temperatureUnit) } ?: "--"

    val heroGradient = if (isDark) {
        Brush.linearGradient(listOf(Color(0xFF162C5B), Color(0xFF0E1B3B)))
    } else {
        Brush.linearGradient(listOf(Color(0xFF0284C7), Color(0xFF1D4ED8)))
    }
    val heroText = Color.White
    val heroSubText = Color.White.copy(alpha = 0.82f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onCityClick)
            .testTag("hero_weather_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroGradient)
                .padding(22.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = Color(0xFF7DD3FC),
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = forecast.location.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = heroText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        val region = listOf(forecast.location.admin1, forecast.location.country)
                            .filter { it.isNotBlank() }
                            .distinct()
                            .joinToString(", ")
                        if (region.isNotBlank()) {
                            Text(
                                text = region,
                                style = MaterialTheme.typography.bodyMedium,
                                color = heroSubText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (dateStr.isNotBlank()) {
                            Text(
                                text = "$dateStr • $timeStr",
                                style = MaterialTheme.typography.labelMedium,
                                color = heroSubText,
                            )
                        }
                    }

                    LiveStatusChip(
                        isFromCache = forecast.isFromCache,
                        fetchedAtMillis = forecast.fetchedAtMillis,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = WeatherMappers.formatTemp(
                                forecast.current.temperatureC,
                                settings.temperatureUnit,
                            ),
                            style = MaterialTheme.typography.displayLarge,
                            color = heroText,
                        )
                        Text(
                            text = AppStrings.weatherCondition(forecast.current.weatherCode, lang),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color(0xFFBAE6FD),
                        )
                    }

                    WeatherConditionIcon(
                        weatherCode = forecast.current.weatherCode,
                        isDay = forecast.current.isDay,
                        modifier = Modifier.size(96.dp),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${strings.feelsLike} ${
                            WeatherMappers.formatTemp(
                                forecast.current.apparentTemperatureC,
                                settings.temperatureUnit,
                            )
                        }",
                        style = MaterialTheme.typography.labelLarge,
                        color = heroText,
                    )
                    Text(
                        text = strings.highLowFormat(hiStr, loStr),
                        style = MaterialTheme.typography.labelLarge,
                        color = heroText,
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniHourlyTile(
    hour: HourlyForecastPoint,
    settings: UserSettings,
) {
    val strings = LocalAppStrings.current
    val timeLabel = if (hour.isCurrentHour) strings.nowBadge else hour.timeIso.substringAfter('T', "").take(5)
    val isDayHour = hour.timeIso.substringAfter('T', "12").take(2).toIntOrNull()?.let { it in 6..18 } ?: true

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (hour.isCurrentHour) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
            },
        ),
        border = if (hour.isCurrentHour) {
            androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else null,
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(
            modifier = Modifier
                .width(74.dp)
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (hour.isCurrentHour) FontWeight.Bold else FontWeight.Medium,
                color = if (hour.isCurrentHour) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            WeatherConditionIcon(
                weatherCode = hour.weatherCode,
                isDay = isDayHour,
                modifier = Modifier.size(32.dp),
            )
            Text(
                text = WeatherMappers.formatTempShort(hour.temperatureC, settings.temperatureUnit),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "${hour.precipitationProbability}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

private fun computeDaylightProgress(
    sunriseIso: String,
    sunsetIso: String,
    utcOffsetSeconds: Int,
): Float {
    return try {
        val sr = LocalTime.parse(sunriseIso.substringAfter('T').take(5))
        val ss = LocalTime.parse(sunsetIso.substringAfter('T').take(5))
        val now = LocalDateTime.now(ZoneOffset.ofTotalSeconds(utcOffsetSeconds)).toLocalTime()
        val srSec = sr.toSecondOfDay().toFloat()
        val ssSec = ss.toSecondOfDay().toFloat()
        val nowSec = now.toSecondOfDay().toFloat()
        if (ssSec <= srSec) 0.5f else ((nowSec - srSec) / (ssSec - srSec)).coerceIn(0f, 1f)
    } catch (_: Exception) {
        0.5f
    }
}
