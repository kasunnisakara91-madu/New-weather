package com.example.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.NewWeatherApplication
import com.example.data.repository.WeatherFetchResult
import com.example.domain.model.AlertType
import com.example.domain.model.WeatherMappers
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class WeatherSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as NewWeatherApplication
        val container = app.container
        val settings = container.settingsRepository.getSettingsOnce()
        val forceImmediateTest = inputData.getBoolean(KEY_FORCE_TEST, false)

        if (!forceImmediateTest &&
            !settings.hourlyNotificationsEnabled &&
            !settings.rainAlertsEnabled &&
            !settings.weatherWarningsEnabled &&
            !settings.thunderstormAlertsEnabled
        ) {
            return Result.success()
        }

        val targetLocation = if (settings.activeLocationKey.isNotBlank()) {
            container.weatherRepository.getLocationByKey(settings.activeLocationKey)
        } else {
            null
        } ?: container.weatherRepository.getDefaultOrFirstLocation()
            ?: return Result.success()

        val result = container.weatherRepository.fetchWeather(targetLocation)
        val forecast = when (result) {
            is WeatherFetchResult.Live -> result.forecast
            is WeatherFetchResult.CachedFallback -> result.forecast
            is WeatherFetchResult.Error -> return Result.retry()
        }

        val notifHelper = container.notificationHelper
        val currentHour = LocalTime.now().hour
        if (!forceImmediateTest && notifHelper.isInQuietHours(settings, currentHour)) {
            return Result.success()
        }

        if (forceImmediateTest || settings.hourlyNotificationsEnabled) {
            notifHelper.showHourlyNotification(forecast, settings)
        }

        if (!forceImmediateTest) {
            val alerts = WeatherMappers.evaluateForecastAlerts(forecast, settings.rainThresholdPercent)
            for (alert in alerts) {
                val enabled = when (alert.type) {
                    AlertType.RAIN -> settings.rainAlertsEnabled
                    AlertType.THUNDERSTORM -> settings.thunderstormAlertsEnabled
                    AlertType.FORECAST_WARNING -> settings.weatherWarningsEnabled
                    AlertType.HOURLY -> false
                }
                if (!enabled) continue
                val alreadySent = container.weatherRepository.wasAlertRecentlySent(alert.signature)
                if (!alreadySent) {
                    notifHelper.showForecastAlert(alert, forecast.location.name, settings)
                    container.weatherRepository.recordAlertSent(
                        signature = alert.signature,
                        alertType = alert.type.name,
                        locationKey = forecast.location.locationKey,
                    )
                }
            }
        }

        return Result.success()
    }

    companion object {
        const val KEY_FORCE_TEST = "force_test"
    }
}

object WeatherWorkScheduler {
    private const val PERIODIC_WORK_NAME = "new_weather_periodic_sync"
    private const val TEST_WORK_NAME = "new_weather_immediate_check"

    fun syncSchedule(
        context: Context,
        anyNotificationEnabled: Boolean,
        frequencyHours: Int,
    ) {
        val workManager = WorkManager.getInstance(context)
        if (!anyNotificationEnabled) {
            workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
            return
        }

        val intervalHours = frequencyHours.coerceIn(1, 12).toLong()
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<WeatherSyncWorker>(
            intervalHours,
            TimeUnit.HOURS,
        )
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun triggerImmediateCheck(context: Context, forceTestNotification: Boolean) {
        val request = OneTimeWorkRequestBuilder<WeatherSyncWorker>()
            .setInputData(workDataOf(WeatherSyncWorker.KEY_FORCE_TEST to forceTestNotification))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            TEST_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }
}
