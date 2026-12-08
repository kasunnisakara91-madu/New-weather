package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppLanguage
import com.example.data.local.UserSettings
import com.example.domain.model.AlertType
import com.example.domain.model.ForecastAlert
import com.example.domain.model.WeatherForecast
import com.example.domain.model.WeatherMappers
import com.example.ui.localization.AppStrings

class WeatherNotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_HOURLY = "weather_hourly"
        const val CHANNEL_RAIN = "weather_rain"
        const val CHANNEL_WARNINGS = "weather_warnings"

        private const val NOTIF_ID_HOURLY = 1001
        private const val NOTIF_ID_RAIN = 1002
        private const val NOTIF_ID_THUNDER = 1003
        private const val NOTIF_ID_WARNING = 1004
    }

    fun ensureChannels(language: AppLanguage) {
        val strings = AppStrings.forLanguage(language)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val hourly = NotificationChannel(
            CHANNEL_HOURLY,
            strings.notifChannelHourly,
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        val rain = NotificationChannel(
            CHANNEL_RAIN,
            strings.notifChannelRain,
            NotificationManager.IMPORTANCE_HIGH,
        )
        val warning = NotificationChannel(
            CHANNEL_WARNINGS,
            strings.notifChannelWarning,
            NotificationManager.IMPORTANCE_HIGH,
        )
        manager.createNotificationChannels(listOf(hourly, rain, warning))
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isInQuietHours(settings: UserSettings, currentHour24: Int): Boolean {
        if (!settings.quietHoursEnabled) return false
        val start = settings.quietStartHour
        val end = settings.quietEndHour
        return if (start == end) {
            false
        } else if (start < end) {
            currentHour24 in start until end
        } else {
            currentHour24 >= start || currentHour24 < end
        }
    }

    fun showHourlyNotification(forecast: WeatherForecast, settings: UserSettings) {
        if (!hasNotificationPermission()) return
        ensureChannels(settings.language)
        val strings = AppStrings.forLanguage(settings.language)

        val tempStr = WeatherMappers.formatTemp(forecast.current.temperatureC, settings.temperatureUnit)
        val condStr = AppStrings.weatherCondition(forecast.current.weatherCode, settings.language)
        val nextHourRainProb = WeatherMappers.next24Hours(forecast).firstOrNull()?.precipitationProbability ?: 0
        val windStr = WeatherMappers.formatWind(forecast.current.windSpeedKmh, settings.windSpeedUnit)
        val emoji = weatherEmoji(forecast.current.weatherCode, forecast.current.isDay)

        val title = "${strings.appName} $emoji • ${forecast.location.name}"
        val body = buildString {
            append("${strings.notifLocationPrefix}: ${forecast.location.name}\n")
            append("${strings.notifTempPrefix}: $tempStr\n")
            append("${strings.notifConditionPrefix}: $condStr\n")
            append("${strings.notifRainProbPrefix}: $nextHourRainProb%\n")
            append("${strings.notifWindPrefix}: $windStr")
        }

        postNotification(
            id = NOTIF_ID_HOURLY,
            channelId = CHANNEL_HOURLY,
            title = title,
            body = body,
            priority = NotificationCompat.PRIORITY_DEFAULT,
        )
    }

    fun showForecastAlert(
        alert: ForecastAlert,
        cityName: String,
        settings: UserSettings,
    ) {
        if (!hasNotificationPermission()) return
        ensureChannels(settings.language)
        val strings = AppStrings.forLanguage(settings.language)

        when (alert.type) {
            AlertType.RAIN -> {
                postNotification(
                    id = NOTIF_ID_RAIN,
                    channelId = CHANNEL_RAIN,
                    title = strings.notifRainAlertTitle(cityName),
                    body = strings.notifRainAlertBody(alert.rainProbability, alert.detailValue),
                    priority = NotificationCompat.PRIORITY_HIGH,
                )
            }
            AlertType.THUNDERSTORM -> {
                postNotification(
                    id = NOTIF_ID_THUNDER,
                    channelId = CHANNEL_WARNINGS,
                    title = strings.notifThunderTitle(cityName),
                    body = strings.notifThunderBody,
                    priority = NotificationCompat.PRIORITY_HIGH,
                )
            }
            AlertType.FORECAST_WARNING -> {
                val cond = AppStrings.weatherCondition(alert.weatherCode, settings.language)
                val wind = WeatherMappers.formatWind(alert.windSpeedKmh, settings.windSpeedUnit)
                val summary = "$cond • ${strings.wind}: $wind"
                postNotification(
                    id = NOTIF_ID_WARNING,
                    channelId = CHANNEL_WARNINGS,
                    title = strings.notifWarningTitle(cityName),
                    body = strings.notifWarningBody(summary),
                    priority = NotificationCompat.PRIORITY_HIGH,
                )
            }
            AlertType.HOURLY -> Unit
        }
    }

    private fun postNotification(
        id: Int,
        channelId: String,
        title: String,
        body: String,
        priority: Int,
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body.lines().firstOrNull().orEmpty())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(priority)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        }
    }

    private fun weatherEmoji(code: Int, isDay: Boolean): String = when (code) {
        0 -> if (isDay) "☀️" else "🌙"
        1, 2 -> if (isDay) "⛅" else "☁️"
        3 -> "☁️"
        45, 48 -> "🌫️"
        51, 53, 55, 56, 57, 80, 81 -> "🌦️"
        61, 63, 65, 66, 67, 82 -> "🌧️"
        71, 73, 75, 77, 85, 86 -> "❄️"
        95, 96, 99 -> "⛈️"
        else -> "🌤️"
    }
}
