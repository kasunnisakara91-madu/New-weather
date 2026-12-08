package com.example.domain.model

data class WeatherLocation(
    val id: Long = 0L,
    val locationKey: String,
    val name: String,
    val country: String,
    val admin1: String = "",
    val latitude: Double,
    val longitude: Double,
    val timezone: String = "auto",
    val isCurrentGps: Boolean = false,
    val isDefault: Boolean = false,
    val lastUpdatedMillis: Long = System.currentTimeMillis(),
)

data class WeatherForecast(
    val location: WeatherLocation,
    val timezone: String,
    val timezoneAbbreviation: String,
    val utcOffsetSeconds: Int,
    val current: CurrentWeather,
    val hourly: List<HourlyForecastPoint>,
    val daily: List<DailyForecastPoint>,
    val fetchedAtMillis: Long,
    val isFromCache: Boolean,
)

data class CurrentWeather(
    val timeIso: String,
    val temperatureC: Double,
    val apparentTemperatureC: Double,
    val humidityPercent: Int,
    val isDay: Boolean,
    val precipitationMm: Double,
    val rainMm: Double,
    val showersMm: Double,
    val weatherCode: Int,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
)

data class HourlyForecastPoint(
    val timeIso: String,
    val epochHourKey: String,
    val temperatureC: Double,
    val apparentTemperatureC: Double,
    val humidityPercent: Int,
    val precipitationProbability: Int,
    val precipitationMm: Double,
    val rainMm: Double,
    val showersMm: Double,
    val weatherCode: Int,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
    val uvIndex: Double,
    val isCurrentHour: Boolean = false,
)

data class DailyForecastPoint(
    val dateIso: String,
    val weatherCode: Int,
    val tempMaxC: Double,
    val tempMinC: Double,
    val precipitationProbabilityMax: Int,
    val precipitationSumMm: Double,
    val windSpeedMaxKmh: Double,
    val sunriseIso: String,
    val sunsetIso: String,
    val uvIndexMax: Double,
)

enum class WeatherConditionCategory {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    FREEZING_RAIN,
    SNOW,
    SHOWERS,
    THUNDERSTORM,
}

enum class AlertType {
    HOURLY,
    RAIN,
    THUNDERSTORM,
    FORECAST_WARNING,
}

enum class AlertSeverity {
    INFO,
    MODERATE,
    SEVERE,
}

data class ForecastAlert(
    val type: AlertType,
    val severity: AlertSeverity,
    val titleKey: String,
    val signature: String,
    val detailValue: String = "",
    val rainProbability: Int = 0,
    val windSpeedKmh: Double = 0.0,
    val weatherCode: Int = 0,
)

data class RadarFrame(
    val timeEpochSec: Long,
    val path: String,
    val isNowcast: Boolean,
)

data class RadarTimeline(
    val host: String,
    val frames: List<RadarFrame>,
    val generatedEpochSec: Long,
)
