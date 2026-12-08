package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Umbrella
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.data.local.UserSettings
import com.example.domain.model.DailyForecastPoint
import com.example.domain.model.WeatherMappers
import com.example.ui.components.NoLocationWelcomeCard
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.WeatherAtmosphericBackground
import com.example.ui.components.WeatherConditionIcon
import com.example.ui.localization.AppStrings
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SolarGold
import com.example.ui.viewmodel.WeatherUiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun WeeklyScreen(
    uiState: WeatherUiState,
    settings: UserSettings,
    onRequestGps: () -> Unit,
    onOpenLocationSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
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
            val daily = forecast.daily
            val weekMin = daily.minOfOrNull { it.tempMinC } ?: 0.0
            val weekMax = daily.maxOfOrNull { it.tempMaxC } ?: 30.0
            var expandedIdx by remember { mutableIntStateOf(0) }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column {
                        Text(
                            text = strings.weeklyForecast,
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            text = "${forecast.location.name} • ${strings.sevenDayForecast}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (forecast.isFromCache || !uiState.isOnline) {
                    item {
                        OfflineStatusBanner(
                            fetchedAtMillis = forecast.fetchedAtMillis,
                            modifier = Modifier.padding(horizontal = 0.dp),
                        )
                    }
                }

                itemsIndexed(daily, key = { _, d -> d.dateIso }) { index, day ->
                    WeeklyDayCard(
                        day = day,
                        isExpanded = expandedIdx == index,
                        weekMinC = weekMin,
                        weekMaxC = weekMax,
                        settings = settings,
                        onToggle = {
                            expandedIdx = if (expandedIdx == index) -1 else index
                        },
                        modifier = Modifier.testTag("weekly_day_card_$index"),
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyDayCard(
    day: DailyForecastPoint,
    isExpanded: Boolean,
    weekMinC: Double,
    weekMaxC: Double,
    settings: UserSettings,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val (dayLabel, dateLabel) = formatDayAndDate(day.dateIso, lang)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onToggle),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        ),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.width(98.dp)) {
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    WeatherConditionIcon(
                        weatherCode = day.weatherCode,
                        isDay = true,
                        modifier = Modifier.size(36.dp),
                    )
                    Column {
                        Text(
                            text = AppStrings.weatherCondition(day.weatherCode, lang),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Umbrella,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "${day.precipitationProbabilityMax}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                // Min / Max + Range Bar
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = WeatherMappers.formatTempShort(day.tempMinC, settings.temperatureUnit),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = WeatherMappers.formatTempShort(day.tempMaxC, settings.temperatureUnit),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    TemperatureRangeBar(
                        minC = day.tempMinC,
                        maxC = day.tempMaxC,
                        weekMinC = weekMinC,
                        weekMaxC = weekMaxC,
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        DayExtraStat(
                            label = strings.sunrise,
                            value = day.sunriseIso.substringAfter('T', "--:--").take(5),
                        )
                        DayExtraStat(
                            label = strings.sunset,
                            value = day.sunsetIso.substringAfter('T', "--:--").take(5),
                        )
                        DayExtraStat(
                            label = strings.wind,
                            value = WeatherMappers.formatWind(day.windSpeedMaxKmh, settings.windSpeedUnit),
                        )
                        DayExtraStat(
                            label = strings.uvIndex,
                            value = String.format("%.1f", day.uvIndexMax),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayExtraStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun TemperatureRangeBar(
    minC: Double,
    maxC: Double,
    weekMinC: Double,
    weekMaxC: Double,
) {
    val span = (weekMaxC - weekMinC).coerceAtLeast(1.0)
    val startFrac = ((minC - weekMinC) / span).toFloat().coerceIn(0f, 0.9f)
    val endFrac = ((maxC - weekMinC) / span).toFloat().coerceIn(startFrac + 0.1f, 1f)

    Box(
        modifier = Modifier
            .width(74.dp)
            .height(6.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            if (startFrac > 0f) {
                Spacer(modifier = Modifier.weight(startFrac))
            }
            Box(
                modifier = Modifier
                    .weight((endFrac - startFrac).coerceAtLeast(0.1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(SkyCyan, SolarGold))),
            )
            if (endFrac < 1f) {
                Spacer(modifier = Modifier.weight(1f - endFrac))
            }
        }
    }
}

private fun formatDayAndDate(dateIso: String, language: AppLanguage): Pair<String, String> {
    return try {
        val date = LocalDate.parse(dateIso)
        val locale = if (language == AppLanguage.SINHALA) Locale.forLanguageTag("si-LK") else Locale.ENGLISH
        val dayName = date.format(DateTimeFormatter.ofPattern("EEEE", locale))
        val shortDate = date.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))
        dayName to shortDate
    } catch (_: Exception) {
        dateIso to ""
    }
}
