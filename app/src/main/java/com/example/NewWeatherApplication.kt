package com.example

import android.app.Application
import com.example.data.local.AppLanguage
import com.example.data.local.NewWeatherDatabase
import com.example.data.local.SettingsRepository
import com.example.data.remote.NetworkModule
import com.example.data.repository.NetworkMonitor
import com.example.data.repository.WeatherRepository
import com.example.location.LocationTracker
import com.example.notifications.WeatherNotificationHelper

class AppContainer(application: Application) {
    val database = NewWeatherDatabase.getInstance(application)
    val settingsRepository = SettingsRepository(application)
    val networkMonitor = NetworkMonitor(application)
    val weatherRepository = WeatherRepository(
        weatherDao = database.weatherDao(),
        weatherService = NetworkModule.weatherService,
        geocodingService = NetworkModule.geocodingService,
        rainViewerService = NetworkModule.rainViewerService,
        networkMonitor = networkMonitor,
    )
    val locationTracker = LocationTracker(
        context = application,
        nominatimService = NetworkModule.nominatimService,
    )
    val notificationHelper = WeatherNotificationHelper(application)
}

class NewWeatherApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notificationHelper.ensureChannels(AppLanguage.ENGLISH)
    }
}
