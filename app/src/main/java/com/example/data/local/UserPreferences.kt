package com.example.data.local

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    SINHALA("si", "සිංහල"),
}

enum class TemperatureUnit(val symbol: String) {
    CELSIUS("°C"),
    FAHRENHEIT("°F"),
}

enum class WindSpeedUnit(val label: String) {
    KMH("km/h"),
    MPH("mph"),
    MS("m/s"),
}

enum class ThemeMode {
    SYSTEM,
    DARK,
    LIGHT,
}

data class UserSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val windSpeedUnit: WindSpeedUnit = WindSpeedUnit.KMH,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val autoGpsEnabled: Boolean = true,
    val activeLocationKey: String = "",
    val hourlyNotificationsEnabled: Boolean = false,
    val rainAlertsEnabled: Boolean = true,
    val weatherWarningsEnabled: Boolean = true,
    val thunderstormAlertsEnabled: Boolean = true,
    val rainThresholdPercent: Int = 60,
    val quietHoursEnabled: Boolean = true,
    val quietStartHour: Int = 22,
    val quietEndHour: Int = 7,
    val notificationFrequencyHours: Int = 1,
)
