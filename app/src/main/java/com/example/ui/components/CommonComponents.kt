package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppLanguage
import com.example.domain.model.AlertSeverity
import com.example.domain.model.AlertType
import com.example.domain.model.ForecastAlert
import com.example.ui.localization.AppStrings
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.SolarGold
import com.example.ui.viewmodel.UiErrorKind
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NewWeatherBrandBar(
    onSearchClick: () -> Unit,
    onGpsClick: () -> Unit,
    isLocatingGps: Boolean,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.new_weather_icon_fg_1796727960698),
                contentDescription = strings.appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                    ),
            )
            Column {
                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = strings.tagline,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(
                onClick = onGpsClick,
                enabled = !isLocatingGps,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("gps_refresh_button"),
            ) {
                Icon(
                    imageVector = if (isLocatingGps) Icons.Outlined.GpsFixed else Icons.Outlined.MyLocation,
                    contentDescription = strings.refreshLocation,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(
                onClick = onSearchClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("search_city_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = strings.searchCity,
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
    }
}

@Composable
fun OfflineStatusBanner(
    fetchedAtMillis: Long,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val timeText = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(fetchedAtMillis))
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        color = AmberWarn.copy(alpha = 0.16f),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, AmberWarn.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudOff,
                contentDescription = strings.offlineBannerTitle,
                tint = AmberWarn,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.offlineBannerTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = AmberWarn,
                )
                Text(
                    text = strings.offlineBannerSubtitle(timeText),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
    }
}

@Composable
fun ErrorBanner(
    errorKind: UiErrorKind,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    if (errorKind == UiErrorKind.NONE) return
    val strings = LocalAppStrings.current
    val msg = when (errorKind) {
        UiErrorKind.NO_INTERNET -> strings.errNoInternet
        UiErrorKind.API_UNAVAILABLE -> strings.errApiUnavailable
        UiErrorKind.INVALID_LOCATION -> strings.errInvalidLocation
        UiErrorKind.GPS_DISABLED -> strings.errGpsDisabled
        UiErrorKind.PERMISSION_DENIED -> strings.errPermissionDenied
        UiErrorKind.JSON_PARSING -> strings.errJsonParsing
        UiErrorKind.UNKNOWN -> strings.errApiUnavailable
        UiErrorKind.NONE -> ""
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        color = CoralAlert.copy(alpha = 0.15f),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, CoralAlert.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = CoralAlert,
            )
            Text(
                text = msg,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            if (onRetry != null) {
                OutlinedButton(
                    onClick = onRetry,
                    modifier = Modifier.testTag("error_retry_button"),
                ) {
                    Text(strings.retryButton)
                }
            }
        }
    }
}

@Composable
fun ForecastAlertsCard(
    alerts: List<ForecastAlert>,
    modifier: Modifier = Modifier,
) {
    if (alerts.isEmpty()) return
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val topAlert = alerts.first()
    val accent = when (topAlert.severity) {
        AlertSeverity.SEVERE -> CoralAlert
        AlertSeverity.MODERATE -> AmberWarn
        AlertSeverity.INFO -> MaterialTheme.colorScheme.primary
    }

    val headline = when (topAlert.type) {
        AlertType.THUNDERSTORM -> "${strings.forecastAlertPrefix}: ${AppStrings.weatherCondition(topAlert.weatherCode, lang)}"
        AlertType.RAIN -> "${strings.forecastAlertPrefix}: ${topAlert.rainProbability}% ${strings.rainProbability} (${topAlert.detailValue})"
        AlertType.FORECAST_WARNING -> "${strings.forecastAlertPrefix}: ${AppStrings.weatherCondition(topAlert.weatherCode, lang)}"
        AlertType.HOURLY -> strings.forecastAlertPrefix
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.14f)),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = strings.forecastAlertPrefix,
                tint = accent,
                modifier = Modifier.padding(top = 2.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                )
                Text(
                    text = strings.forecastAlertDisclaimer,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun LiveStatusChip(
    isFromCache: Boolean,
    fetchedAtMillis: Long,
) {
    val strings = LocalAppStrings.current
    val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(fetchedAtMillis))
    val dotColor = if (isFromCache) AmberWarn else EmeraldLive
    val label = if (isFromCache) strings.cachedBadge else strings.liveBadge

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = "$label • ${strings.lastUpdatedLabel(timeText)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun MetricTileCard(
    icon: ImageVector,
    label: String,
    value: String,
    subtitle: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
        ),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun DaylightArcCard(
    sunriseIso: String,
    sunsetIso: String,
    progressFraction: Float,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val sunriseTime = sunriseIso.substringAfter('T', "--:--").take(5)
    val sunsetTime = sunsetIso.substringAfter('T', "--:--").take(5)
    val outlineColor = MaterialTheme.colorScheme.outline

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
        ),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = strings.daylightProgress,
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp),
            ) {
                val padX = 28f
                val arcWidth = size.width - padX * 2f
                val arcHeight = size.height * 1.4f
                val topLeft = Offset(padX, 14f)

                drawArc(
                    color = outlineColor.copy(alpha = 0.45f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = Size(arcWidth, arcHeight),
                    style = Stroke(width = 5f, cap = StrokeCap.Round),
                )

                val clamped = progressFraction.coerceIn(0f, 1f)
                drawArc(
                    color = SolarGold,
                    startAngle = 180f,
                    sweepAngle = 180f * clamped,
                    useCenter = false,
                    topLeft = topLeft,
                    size = Size(arcWidth, arcHeight),
                    style = Stroke(width = 6f, cap = StrokeCap.Round),
                )

                // Sun dot on arc
                val angleRad = Math.toRadians((180.0 + 180.0 * clamped))
                val cx = padX + arcWidth / 2f + (arcWidth / 2f) * kotlin.math.cos(angleRad).toFloat()
                val cy = 14f + arcHeight / 2f + (arcHeight / 2f) * kotlin.math.sin(angleRad).toFloat()
                drawCircle(color = SolarGold.copy(alpha = 0.35f), radius = 16f, center = Offset(cx, cy))
                drawCircle(color = SolarGold, radius = 9f, center = Offset(cx, cy))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = strings.sunrise,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = sunriseTime,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = strings.sunset,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = sunsetTime,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
fun NoLocationWelcomeCard(
    onRequestGps: () -> Unit,
    onSearchCity: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        ),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.new_weather_icon_fg_1796727960698),
                contentDescription = strings.appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(24.dp)),
            )
            Text(
                text = strings.noLocationTitle,
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = strings.noLocationSubtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onRequestGps,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("onboarding_gps_button"),
            ) {
                Icon(Icons.Outlined.MyLocation, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.allowLocationButton)
            }
            OutlinedButton(
                onClick = onSearchCity,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("onboarding_search_button"),
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.chooseCityButton)
            }
        }
    }
}
