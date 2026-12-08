package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.Umbrella
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.UserSettings
import com.example.domain.model.HourlyForecastPoint
import com.example.domain.model.WeatherMappers
import com.example.ui.components.HourlyTemperatureChartCard
import com.example.ui.components.MetricTileCard
import com.example.ui.components.NoLocationWelcomeCard
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.RainProbabilityChartCard
import com.example.ui.components.WeatherAtmosphericBackground
import com.example.ui.components.WeatherConditionIcon
import com.example.ui.localization.AppStrings
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.SolarGold
import com.example.ui.viewmodel.WeatherUiState

@Composable
fun HourlyScreen(
    uiState: WeatherUiState,
    settings: UserSettings,
    onRequestGps: () -> Unit,
    onOpenLocationSearch: () -> Unit,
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
        if (forecast == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 32.dp),
            ) {
                NoLocationWelcomeCard(
                    onRequestGps = onRequestGps,
                    onSearchCity = onOpenLocationSearch,
                )
            }
        } else {
            val next24 = WeatherMappers.next24Hours(forecast)
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text(
                            text = strings.hourlyForecast,
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            text = "${forecast.location.name} • ${strings.next24Hours}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (forecast.isFromCache || !uiState.isOnline) {
                    item {
                        OfflineStatusBanner(fetchedAtMillis = forecast.fetchedAtMillis)
                    }
                }

                // Horizontal 24-hour scrolling forecast cards
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(next24, key = { it.timeIso }) { hour ->
                            DetailedHourlyCard(hour = hour, settings = settings)
                        }
                    }
                }

                // Temperature Graph
                item {
                    HourlyTemperatureChartCard(
                        hours = next24,
                        tempUnit = settings.temperatureUnit,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }

                // Rain Probability Graph
                item {
                    RainProbabilityChartCard(
                        hours = next24,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }

                // Atmospheric Detail Summary Cards
                item {
                    val avgHumidity = if (next24.isNotEmpty()) next24.map { it.humidityPercent }.average().toInt() else forecast.current.humidityPercent
                    val maxWind = next24.maxOfOrNull { it.windSpeedKmh } ?: forecast.current.windSpeedKmh
                    val maxUv = next24.maxOfOrNull { it.uvIndex } ?: 0.0
                    val totalRain = next24.sumOf { it.precipitationMm }

                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = strings.weatherDetails,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MetricTileCard(
                                icon = Icons.Outlined.WaterDrop,
                                label = strings.humidity,
                                value = "$avgHumidity%",
                                subtitle = "24h avg",
                                modifier = Modifier.weight(1f),
                            )
                            MetricTileCard(
                                icon = Icons.Outlined.Air,
                                label = strings.wind,
                                value = WeatherMappers.formatWind(maxWind, settings.windSpeedUnit),
                                subtitle = AppStrings.windDirectionLabel(forecast.current.windDirectionDeg, lang),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MetricTileCard(
                                icon = Icons.Outlined.Umbrella,
                                label = strings.precipitation,
                                value = "${String.format("%.1f", totalRain)} mm",
                                subtitle = strings.next24Hours,
                                modifier = Modifier.weight(1f),
                            )
                            MetricTileCard(
                                icon = Icons.Outlined.WbSunny,
                                label = strings.uvIndex,
                                value = String.format("%.1f", maxUv),
                                subtitle = AppStrings.uvCategoryLabel(maxUv, strings),
                                accentColor = SolarGold,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailedHourlyCard(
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
                MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
            },
        ),
        border = if (hour.isCurrentHour) {
            androidx.compose.foundation.BorderStroke(1.8.dp, MaterialTheme.colorScheme.primary)
        } else null,
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(
            modifier = Modifier
                .width(108.dp)
                .padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (hour.isCurrentHour) FontWeight.Bold else FontWeight.SemiBold,
                color = if (hour.isCurrentHour) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            WeatherConditionIcon(
                weatherCode = hour.weatherCode,
                isDay = isDayHour,
                modifier = Modifier.size(42.dp),
            )
            Text(
                text = WeatherMappers.formatTemp(hour.temperatureC, settings.temperatureUnit),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Umbrella,
                    contentDescription = strings.rainProbability,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "${hour.precipitationProbability}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Air,
                    contentDescription = strings.wind,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = WeatherMappers.formatWind(hour.windSpeedKmh, settings.windSpeedUnit),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
