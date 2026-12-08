package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "new_weather_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val TEMP_UNIT = stringPreferencesKey("temp_unit")
        val WIND_UNIT = stringPreferencesKey("wind_unit")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUTO_GPS = booleanPreferencesKey("auto_gps")
        val ACTIVE_LOCATION_KEY = stringPreferencesKey("active_location_key")
        val HOURLY_NOTIF = booleanPreferencesKey("hourly_notif")
        val RAIN_ALERTS = booleanPreferencesKey("rain_alerts")
        val WEATHER_WARNINGS = booleanPreferencesKey("weather_warnings")
        val THUNDERSTORM_ALERTS = booleanPreferencesKey("thunderstorm_alerts")
        val RAIN_THRESHOLD = intPreferencesKey("rain_threshold")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_START_HOUR = intPreferencesKey("quiet_start_hour")
        val QUIET_END_HOUR = intPreferencesKey("quiet_end_hour")
        val NOTIF_FREQ_HOURS = intPreferencesKey("notif_freq_hours")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            language = prefs[Keys.LANGUAGE]?.let { code ->
                AppLanguage.entries.firstOrNull { it.code == code }
            } ?: AppLanguage.ENGLISH,
            temperatureUnit = prefs[Keys.TEMP_UNIT]?.let { name ->
                runCatching { TemperatureUnit.valueOf(name) }.getOrNull()
            } ?: TemperatureUnit.CELSIUS,
            windSpeedUnit = prefs[Keys.WIND_UNIT]?.let { name ->
                runCatching { WindSpeedUnit.valueOf(name) }.getOrNull()
            } ?: WindSpeedUnit.KMH,
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                runCatching { ThemeMode.valueOf(name) }.getOrNull()
            } ?: ThemeMode.SYSTEM,
            autoGpsEnabled = prefs[Keys.AUTO_GPS] ?: true,
            activeLocationKey = prefs[Keys.ACTIVE_LOCATION_KEY] ?: "",
            hourlyNotificationsEnabled = prefs[Keys.HOURLY_NOTIF] ?: false,
            rainAlertsEnabled = prefs[Keys.RAIN_ALERTS] ?: true,
            weatherWarningsEnabled = prefs[Keys.WEATHER_WARNINGS] ?: true,
            thunderstormAlertsEnabled = prefs[Keys.THUNDERSTORM_ALERTS] ?: true,
            rainThresholdPercent = prefs[Keys.RAIN_THRESHOLD] ?: 60,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: true,
            quietStartHour = prefs[Keys.QUIET_START_HOUR] ?: 22,
            quietEndHour = prefs[Keys.QUIET_END_HOUR] ?: 7,
            notificationFrequencyHours = prefs[Keys.NOTIF_FREQ_HOURS] ?: 1,
        )
    }

    suspend fun getSettingsOnce(): UserSettings = settingsFlow.first()

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setTemperatureUnit(unit: TemperatureUnit) {
        context.dataStore.edit { it[Keys.TEMP_UNIT] = unit.name }
    }

    suspend fun setWindSpeedUnit(unit: WindSpeedUnit) {
        context.dataStore.edit { it[Keys.WIND_UNIT] = unit.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAutoGpsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_GPS] = enabled }
    }

    suspend fun setActiveLocationKey(key: String) {
        context.dataStore.edit { it[Keys.ACTIVE_LOCATION_KEY] = key }
    }

    suspend fun setHourlyNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HOURLY_NOTIF] = enabled }
    }

    suspend fun setRainAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.RAIN_ALERTS] = enabled }
    }

    suspend fun setWeatherWarningsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WEATHER_WARNINGS] = enabled }
    }

    suspend fun setThunderstormAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.THUNDERSTORM_ALERTS] = enabled }
    }

    suspend fun setRainThresholdPercent(percent: Int) {
        context.dataStore.edit { it[Keys.RAIN_THRESHOLD] = percent.coerceIn(20, 95) }
    }

    suspend fun setQuietHoursEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.QUIET_HOURS_ENABLED] = enabled }
    }

    suspend fun setQuietHoursRange(startHour: Int, endHour: Int) {
        context.dataStore.edit {
            it[Keys.QUIET_START_HOUR] = startHour.coerceIn(0, 23)
            it[Keys.QUIET_END_HOUR] = endHour.coerceIn(0, 23)
        }
    }

    suspend fun setNotificationFrequencyHours(hours: Int) {
        context.dataStore.edit { it[Keys.NOTIF_FREQ_HOURS] = hours.coerceIn(1, 12) }
    }
}
