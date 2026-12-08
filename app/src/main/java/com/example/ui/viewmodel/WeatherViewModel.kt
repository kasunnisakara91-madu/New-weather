package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.NewWeatherApplication
import com.example.data.local.AppLanguage
import com.example.data.local.TemperatureUnit
import com.example.data.local.ThemeMode
import com.example.data.local.UserSettings
import com.example.data.local.WindSpeedUnit
import com.example.data.repository.CitySearchResult
import com.example.data.repository.WeatherErrorType
import com.example.data.repository.WeatherFetchResult
import com.example.domain.model.ForecastAlert
import com.example.domain.model.RadarTimeline
import com.example.domain.model.WeatherForecast
import com.example.domain.model.WeatherLocation
import com.example.domain.model.WeatherMappers
import com.example.location.GpsLocationResult
import com.example.notifications.WeatherWorkScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class UiErrorKind {
    NONE,
    NO_INTERNET,
    API_UNAVAILABLE,
    INVALID_LOCATION,
    GPS_DISABLED,
    PERMISSION_DENIED,
    JSON_PARSING,
    UNKNOWN,
}

data class WeatherUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLocatingGps: Boolean = false,
    val isOnline: Boolean = true,
    val forecast: WeatherForecast? = null,
    val activeAlerts: List<ForecastAlert> = emptyList(),
    val errorKind: UiErrorKind = UiErrorKind.NONE,
    val searchQuery: String = "",
    val isSearchingCities: Boolean = false,
    val searchResults: List<WeatherLocation> = emptyList(),
    val searchEmpty: Boolean = false,
    val searchErrorKind: UiErrorKind = UiErrorKind.NONE,
    val radarTimeline: RadarTimeline? = null,
    val isLoadingRadar: Boolean = false,
    val radarError: Boolean = false,
)

class WeatherViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as NewWeatherApplication
    private val container = app.container
    private val weatherRepo = container.weatherRepository
    private val settingsRepo = container.settingsRepository
    private val locationTracker = container.locationTracker
    private val networkMonitor = container.networkMonitor

    val settings: StateFlow<UserSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val savedLocations: StateFlow<List<WeatherLocation>> = weatherRepo.savedLocationsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnlineFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, networkMonitor.isCurrentlyOnline())

    private val _uiState = MutableStateFlow(WeatherUiState(isOnline = networkMonitor.isCurrentlyOnline()))
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private var wasOffline = !networkMonitor.isCurrentlyOnline()
    private var searchJob: Job? = null

    init {
        observeNetworkForAutoRefresh()
        observeSettingsForWorkScheduler()
        initializeStartupWeather()
    }

    private fun observeNetworkForAutoRefresh() {
        viewModelScope.launch {
            isOnline.collect { online ->
                _uiState.update { it.copy(isOnline = online) }
                if (online && wasOffline) {
                    refreshActiveWeather(isPullRefresh = false)
                }
                wasOffline = !online
            }
        }
    }

    private fun observeSettingsForWorkScheduler() {
        viewModelScope.launch {
            settings
                .combine(isOnline) { s, _ -> s }
                .distinctUntilChanged { old, new ->
                    old.hourlyNotificationsEnabled == new.hourlyNotificationsEnabled &&
                        old.rainAlertsEnabled == new.rainAlertsEnabled &&
                        old.weatherWarningsEnabled == new.weatherWarningsEnabled &&
                        old.thunderstormAlertsEnabled == new.thunderstormAlertsEnabled &&
                        old.notificationFrequencyHours == new.notificationFrequencyHours &&
                        old.language == new.language
                }
                .collect { s ->
                    container.notificationHelper.ensureChannels(s.language)
                    val anyEnabled = s.hourlyNotificationsEnabled ||
                        s.rainAlertsEnabled ||
                        s.weatherWarningsEnabled ||
                        s.thunderstormAlertsEnabled
                    WeatherWorkScheduler.syncSchedule(
                        context = app,
                        anyNotificationEnabled = anyEnabled,
                        frequencyHours = s.notificationFrequencyHours,
                    )
                }
        }
    }

    private fun initializeStartupWeather() {
        viewModelScope.launch {
            val currentSettings = settingsRepo.getSettingsOnce()
            val saved = if (currentSettings.activeLocationKey.isNotBlank()) {
                weatherRepo.getLocationByKey(currentSettings.activeLocationKey)
            } else {
                null
            } ?: weatherRepo.getDefaultOrFirstLocation()

            if (currentSettings.autoGpsEnabled && locationTracker.hasLocationPermission()) {
                // Show cached immediately if available while GPS & network update
                if (saved != null) {
                    weatherRepo.loadCachedOnly(saved)?.let { cached ->
                        _uiState.update {
                            it.copy(
                                forecast = cached,
                                activeAlerts = WeatherMappers.evaluateForecastAlerts(
                                    cached,
                                    currentSettings.rainThresholdPercent,
                                ),
                            )
                        }
                    }
                }
                detectGpsAndLoadWeather()
            } else if (saved != null) {
                loadWeatherForLocation(saved)
            } else {
                // Check if any cached weather exists from previous sessions
                weatherRepo.loadCachedOnly(null)?.let { cached ->
                    _uiState.update {
                        it.copy(
                            forecast = cached,
                            activeAlerts = WeatherMappers.evaluateForecastAlerts(
                                cached,
                                currentSettings.rainThresholdPercent,
                            ),
                        )
                    }
                }
            }
        }
    }

    fun detectGpsAndLoadWeather() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLocatingGps = true, errorKind = UiErrorKind.NONE) }
            when (val gps = locationTracker.getCurrentLocation()) {
                is GpsLocationResult.Success -> {
                    val saved = weatherRepo.saveLocation(gps.location, markGps = true)
                    settingsRepo.setActiveLocationKey(saved.locationKey)
                    _uiState.update { it.copy(isLocatingGps = false) }
                    loadWeatherForLocation(saved)
                }
                is GpsLocationResult.PermissionDenied -> {
                    _uiState.update {
                        it.copy(
                            isLocatingGps = false,
                            errorKind = UiErrorKind.PERMISSION_DENIED,
                        )
                    }
                }
                is GpsLocationResult.GpsDisabled -> {
                    _uiState.update {
                        it.copy(
                            isLocatingGps = false,
                            errorKind = UiErrorKind.GPS_DISABLED,
                        )
                    }
                }
                is GpsLocationResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLocatingGps = false,
                            errorKind = UiErrorKind.UNKNOWN,
                        )
                    }
                }
            }
        }
    }

    fun refreshActiveWeather(isPullRefresh: Boolean = true) {
        viewModelScope.launch {
            val activeLoc = _uiState.value.forecast?.location
                ?: settingsRepo.getSettingsOnce().activeLocationKey.takeIf { it.isNotBlank() }?.let {
                    weatherRepo.getLocationByKey(it)
                }
                ?: weatherRepo.getDefaultOrFirstLocation()

            if (activeLoc != null) {
                loadWeatherForLocation(activeLoc, isPullRefresh = isPullRefresh)
            } else if (settings.value.autoGpsEnabled && locationTracker.hasLocationPermission()) {
                detectGpsAndLoadWeather()
            }
        }
    }

    fun selectLocation(location: WeatherLocation) {
        viewModelScope.launch {
            val saved = weatherRepo.saveLocation(location, markGps = location.isCurrentGps)
            settingsRepo.setActiveLocationKey(saved.locationKey)
            loadWeatherForLocation(saved)
        }
    }

    fun setDefaultLocation(locationKey: String) {
        viewModelScope.launch {
            weatherRepo.setDefaultLocation(locationKey)
        }
    }

    fun removeSavedLocation(locationKey: String) {
        viewModelScope.launch {
            weatherRepo.removeLocation(locationKey)
            if (settings.value.activeLocationKey == locationKey) {
                val next = weatherRepo.getDefaultOrFirstLocation()
                if (next != null) {
                    settingsRepo.setActiveLocationKey(next.locationKey)
                    loadWeatherForLocation(next)
                } else {
                    settingsRepo.setActiveLocationKey("")
                    _uiState.update { it.copy(forecast = null, activeAlerts = emptyList()) }
                }
            }
        }
    }

    private suspend fun loadWeatherForLocation(
        location: WeatherLocation,
        isPullRefresh: Boolean = false,
    ) {
        _uiState.update {
            it.copy(
                isLoading = !isPullRefresh && it.forecast == null,
                isRefreshing = isPullRefresh || it.forecast != null,
                errorKind = UiErrorKind.NONE,
            )
        }

        val currentSettings = settingsRepo.getSettingsOnce()
        when (val result = weatherRepo.fetchWeather(location)) {
            is WeatherFetchResult.Live -> {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        forecast = result.forecast,
                        activeAlerts = WeatherMappers.evaluateForecastAlerts(
                            result.forecast,
                            currentSettings.rainThresholdPercent,
                        ),
                        errorKind = UiErrorKind.NONE,
                    )
                }
            }
            is WeatherFetchResult.CachedFallback -> {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        forecast = result.forecast,
                        activeAlerts = WeatherMappers.evaluateForecastAlerts(
                            result.forecast,
                            currentSettings.rainThresholdPercent,
                        ),
                        errorKind = result.errorType.toUiError(),
                    )
                }
            }
            is WeatherFetchResult.Error -> {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorKind = result.errorType.toUiError(),
                    )
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update {
            it.copy(
                searchQuery = query,
                searchEmpty = false,
                searchErrorKind = UiErrorKind.NONE,
            )
        }
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearchingCities = false) }
            return
        }
        searchJob = viewModelScope.launch {
            kotlinx.coroutines.delay(350)
            executeCitySearch(query)
        }
    }

    fun submitCitySearch() {
        val q = _uiState.value.searchQuery
        if (q.trim().length < 2) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch { executeCitySearch(q) }
    }

    private suspend fun executeCitySearch(query: String) {
        _uiState.update { it.copy(isSearchingCities = true, searchEmpty = false, searchErrorKind = UiErrorKind.NONE) }
        when (val res = weatherRepo.searchCities(query)) {
            is CitySearchResult.Success -> {
                _uiState.update {
                    it.copy(
                        isSearchingCities = false,
                        searchResults = res.cities,
                        searchEmpty = false,
                    )
                }
            }
            is CitySearchResult.Empty -> {
                _uiState.update {
                    it.copy(
                        isSearchingCities = false,
                        searchResults = emptyList(),
                        searchEmpty = true,
                    )
                }
            }
            is CitySearchResult.Error -> {
                _uiState.update {
                    it.copy(
                        isSearchingCities = false,
                        searchResults = emptyList(),
                        searchErrorKind = res.errorType.toUiError(),
                    )
                }
            }
        }
    }

    fun loadRadarTimeline() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRadar = true, radarError = false) }
            weatherRepo.fetchRadarTimeline()
                .onSuccess { timeline ->
                    _uiState.update {
                        it.copy(
                            isLoadingRadar = false,
                            radarTimeline = timeline,
                            radarError = false,
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(isLoadingRadar = false, radarError = true)
                    }
                }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorKind = UiErrorKind.NONE) }
    }

    // Settings updates
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { settingsRepo.setLanguage(language) }
    }

    fun setTemperatureUnit(unit: TemperatureUnit) {
        viewModelScope.launch { settingsRepo.setTemperatureUnit(unit) }
    }

    fun setWindSpeedUnit(unit: WindSpeedUnit) {
        viewModelScope.launch { settingsRepo.setWindSpeedUnit(unit) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    }

    fun setAutoGpsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setAutoGpsEnabled(enabled)
            if (enabled && locationTracker.hasLocationPermission()) {
                detectGpsAndLoadWeather()
            }
        }
    }

    fun setHourlyNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setHourlyNotificationsEnabled(enabled) }
    }

    fun setRainAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setRainAlertsEnabled(enabled) }
    }

    fun setWeatherWarningsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setWeatherWarningsEnabled(enabled) }
    }

    fun setThunderstormAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setThunderstormAlertsEnabled(enabled) }
    }

    fun setRainThresholdPercent(percent: Int) {
        viewModelScope.launch { settingsRepo.setRainThresholdPercent(percent) }
    }

    fun setQuietHoursEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setQuietHoursEnabled(enabled) }
    }

    fun setQuietHoursRange(startHour: Int, endHour: Int) {
        viewModelScope.launch { settingsRepo.setQuietHoursRange(startHour, endHour) }
    }

    fun setNotificationFrequencyHours(hours: Int) {
        viewModelScope.launch { settingsRepo.setNotificationFrequencyHours(hours) }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            val currentForecast = _uiState.value.forecast
            if (currentForecast != null) {
                container.notificationHelper.showHourlyNotification(
                    forecast = currentForecast,
                    settings = settings.value,
                )
            } else {
                WeatherWorkScheduler.triggerImmediateCheck(app, forceTestNotification = true)
            }
        }
    }

    private fun WeatherErrorType.toUiError(): UiErrorKind = when (this) {
        WeatherErrorType.NO_INTERNET -> UiErrorKind.NO_INTERNET
        WeatherErrorType.API_UNAVAILABLE -> UiErrorKind.API_UNAVAILABLE
        WeatherErrorType.INVALID_LOCATION -> UiErrorKind.INVALID_LOCATION
        WeatherErrorType.JSON_PARSING -> UiErrorKind.JSON_PARSING
        WeatherErrorType.UNKNOWN -> UiErrorKind.UNKNOWN
    }
}
