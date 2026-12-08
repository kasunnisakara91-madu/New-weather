package com.example.domain.model

import com.example.data.local.TemperatureUnit
import com.example.data.local.WindSpeedUnit
import com.example.data.remote.OpenMeteoForecastDto
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

object WeatherMappers {

    fun locationKey(lat: Double, lon: Double): String {
        val latRounded = (lat * 10000.0).roundToInt() / 10000.0
        val lonRounded = (lon * 10000.0).roundToInt() / 10000.0
        return "${latRounded}_${lonRounded}"
    }

    fun mapForecast(
        dto: OpenMeteoForecastDto,
        location: WeatherLocation,
        fetchedAtMillis: Long,
        isFromCache: Boolean,
    ): WeatherForecast {
        val currentDto = dto.current
            ?: throw IllegalStateException("Missing current weather block in Open-Meteo response")

        val current = CurrentWeather(
            timeIso = currentDto.time,
            temperatureC = currentDto.temperature2m,
            apparentTemperatureC = currentDto.apparentTemperature,
            humidityPercent = currentDto.relativeHumidity2m,
            isDay = currentDto.isDay == 1,
            precipitationMm = currentDto.precipitation,
            rainMm = currentDto.rain,
            showersMm = currentDto.showers,
            weatherCode = currentDto.weatherCode,
            windSpeedKmh = currentDto.windSpeed10m,
            windDirectionDeg = currentDto.windDirection10m,
        )

        val currentHourPrefix = currentDto.time.take(13) // YYYY-MM-DDTHH
        val hourlyDto = dto.hourly
        val hourlyList = mutableListOf<HourlyForecastPoint>()
        if (hourlyDto != null) {
            val count = hourlyDto.time.size
            for (i in 0 until count) {
                val timeStr = hourlyDto.time[i]
                hourlyList.add(
                    HourlyForecastPoint(
                        timeIso = timeStr,
                        epochHourKey = timeStr.take(13),
                        temperatureC = hourlyDto.temperature2m.getOrNull(i) ?: current.temperatureC,
                        apparentTemperatureC = hourlyDto.apparentTemperature.getOrNull(i) ?: current.apparentTemperatureC,
                        humidityPercent = hourlyDto.relativeHumidity2m.getOrNull(i) ?: current.humidityPercent,
                        precipitationProbability = hourlyDto.precipitationProbability.getOrNull(i) ?: 0,
                        precipitationMm = hourlyDto.precipitation.getOrNull(i) ?: 0.0,
                        rainMm = hourlyDto.rain.getOrNull(i) ?: 0.0,
                        showersMm = hourlyDto.showers.getOrNull(i) ?: 0.0,
                        weatherCode = hourlyDto.weatherCode.getOrNull(i) ?: current.weatherCode,
                        windSpeedKmh = hourlyDto.windSpeed10m.getOrNull(i) ?: current.windSpeedKmh,
                        windDirectionDeg = hourlyDto.windDirection10m.getOrNull(i) ?: current.windDirectionDeg,
                        uvIndex = hourlyDto.uvIndex.getOrNull(i) ?: 0.0,
                        isCurrentHour = timeStr.startsWith(currentHourPrefix),
                    )
                )
            }
        }

        val dailyDto = dto.daily
        val dailyList = mutableListOf<DailyForecastPoint>()
        if (dailyDto != null) {
            val count = dailyDto.time.size
            for (i in 0 until count) {
                dailyList.add(
                    DailyForecastPoint(
                        dateIso = dailyDto.time[i],
                        weatherCode = dailyDto.weatherCode.getOrNull(i) ?: 0,
                        tempMaxC = dailyDto.temperature2mMax.getOrNull(i) ?: current.temperatureC,
                        tempMinC = dailyDto.temperature2mMin.getOrNull(i) ?: current.temperatureC,
                        precipitationProbabilityMax = dailyDto.precipitationProbabilityMax.getOrNull(i) ?: 0,
                        precipitationSumMm = dailyDto.precipitationSum.getOrNull(i) ?: 0.0,
                        windSpeedMaxKmh = dailyDto.windSpeed10mMax.getOrNull(i) ?: 0.0,
                        sunriseIso = dailyDto.sunrise.getOrNull(i).orEmpty(),
                        sunsetIso = dailyDto.sunset.getOrNull(i).orEmpty(),
                        uvIndexMax = dailyDto.uvIndexMax.getOrNull(i) ?: 0.0,
                    )
                )
            }
        }

        return WeatherForecast(
            location = location.copy(timezone = dto.timezone),
            timezone = dto.timezone,
            timezoneAbbreviation = dto.timezoneAbbreviation,
            utcOffsetSeconds = dto.utcOffsetSeconds,
            current = current,
            hourly = hourlyList,
            daily = dailyList,
            fetchedAtMillis = fetchedAtMillis,
            isFromCache = isFromCache,
        )
    }

    fun next24Hours(forecast: WeatherForecast): List<HourlyForecastPoint> {
        val hourly = forecast.hourly
        if (hourly.isEmpty()) return emptyList()
        val currentIdx = hourly.indexOfFirst { it.isCurrentHour }.let { if (it >= 0) it else 0 }
        return hourly.drop(currentIdx).take(24)
    }

    fun classifyWmoCode(code: Int): WeatherConditionCategory = when (code) {
        0 -> WeatherConditionCategory.CLEAR
        1, 2 -> WeatherConditionCategory.PARTLY_CLOUDY
        3 -> WeatherConditionCategory.CLOUDY
        45, 48 -> WeatherConditionCategory.FOG
        51, 53, 55, 56, 57 -> WeatherConditionCategory.DRIZZLE
        61, 63, 65 -> WeatherConditionCategory.RAIN
        66, 67 -> WeatherConditionCategory.FREEZING_RAIN
        71, 73, 75, 77, 85, 86 -> WeatherConditionCategory.SNOW
        80, 81, 82 -> WeatherConditionCategory.SHOWERS
        95, 96, 99 -> WeatherConditionCategory.THUNDERSTORM
        else -> WeatherConditionCategory.CLOUDY
    }

    fun convertTemp(celsius: Double, unit: TemperatureUnit): Double = when (unit) {
        TemperatureUnit.CELSIUS -> celsius
        TemperatureUnit.FAHRENHEIT -> (celsius * 9.0 / 5.0) + 32.0
    }

    fun formatTemp(celsius: Double, unit: TemperatureUnit): String {
        val value = convertTemp(celsius, unit).roundToInt()
        val symbol = if (unit == TemperatureUnit.CELSIUS) "°C" else "°F"
        return "$value$symbol"
    }

    fun formatTempShort(celsius: Double, unit: TemperatureUnit): String {
        val value = convertTemp(celsius, unit).roundToInt()
        return "$value°"
    }

    fun convertWind(kmh: Double, unit: WindSpeedUnit): Double = when (unit) {
        WindSpeedUnit.KMH -> kmh
        WindSpeedUnit.MPH -> kmh * 0.621371
        WindSpeedUnit.MS -> kmh / 3.6
    }

    fun formatWind(kmh: Double, unit: WindSpeedUnit): String {
        val value = convertWind(kmh, unit)
        val unitLabel = when (unit) {
            WindSpeedUnit.KMH -> "km/h"
            WindSpeedUnit.MPH -> "mph"
            WindSpeedUnit.MS -> "m/s"
        }
        return if (unit == WindSpeedUnit.MS) {
            String.format("%.1f %s", value, unitLabel)
        } else {
            "${value.roundToInt()} $unitLabel"
        }
    }

    fun evaluateForecastAlerts(
        forecast: WeatherForecast,
        rainThresholdPercent: Int,
    ): List<ForecastAlert> {
        val alerts = mutableListOf<ForecastAlert>()
        val next12 = next24Hours(forecast).take(12)
        val next6 = next12.take(6)

        // 1. Thunderstorm detection (WMO 95, 96, 99)
        val currentThunder = forecast.current.weatherCode in setOf(95, 96, 99)
        val upcomingThunder = next12.firstOrNull { it.weatherCode in setOf(95, 96, 99) }
        if (currentThunder || upcomingThunder != null) {
            val code = if (currentThunder) forecast.current.weatherCode else upcomingThunder!!.weatherCode
            val timeTag = if (currentThunder) forecast.current.timeIso.take(13) else upcomingThunder!!.epochHourKey
            alerts.add(
                ForecastAlert(
                    type = AlertType.THUNDERSTORM,
                    severity = AlertSeverity.SEVERE,
                    titleKey = "thunderstorm",
                    signature = "THUNDER_${forecast.location.locationKey}_$timeTag",
                    detailValue = timeTag.substringAfter('T', ""),
                    weatherCode = code,
                )
            )
        }

        // 2. Rain alert (high rain probability in upcoming hours)
        val highRainHour = next6.firstOrNull {
            it.precipitationProbability >= rainThresholdPercent || it.precipitationMm >= 1.5
        }
        if (highRainHour != null) {
            alerts.add(
                ForecastAlert(
                    type = AlertType.RAIN,
                    severity = if (highRainHour.precipitationProbability >= 80) AlertSeverity.MODERATE else AlertSeverity.INFO,
                    titleKey = "rain",
                    signature = "RAIN_${forecast.location.locationKey}_${highRainHour.epochHourKey}",
                    detailValue = highRainHour.timeIso.substringAfter('T', ""),
                    rainProbability = highRainHour.precipitationProbability,
                    weatherCode = highRainHour.weatherCode,
                )
            )
        }

        // 3. Forecast-based severe weather warning (heavy rain/wind/extreme UV/sudden shift)
        val severeCode = next12.firstOrNull { it.weatherCode in setOf(65, 67, 75, 82, 86, 95, 96, 99) }
        val maxWind = next12.maxOfOrNull { it.windSpeedKmh } ?: forecast.current.windSpeedKmh
        val maxUv = next12.maxOfOrNull { it.uvIndex } ?: 0.0
        val tempSwing = if (next12.isNotEmpty()) {
            (next12.maxOf { it.temperatureC } - next12.minOf { it.temperatureC })
        } else 0.0

        if (severeCode != null || maxWind >= 45.0 || maxUv >= 9.0 || tempSwing >= 10.0) {
            val reasonCode = severeCode?.weatherCode ?: forecast.current.weatherCode
            alerts.add(
                ForecastAlert(
                    type = AlertType.FORECAST_WARNING,
                    severity = if (severeCode != null || maxWind >= 60.0) AlertSeverity.SEVERE else AlertSeverity.MODERATE,
                    titleKey = "warning",
                    signature = "WARN_${forecast.location.locationKey}_${forecast.current.timeIso.take(10)}",
                    windSpeedKmh = maxWind,
                    weatherCode = reasonCode,
                )
            )
        }

        return alerts
    }

    fun locationCurrentTimeFormatted(utcOffsetSeconds: Int): Pair<String, String> {
        return try {
            val offset = ZoneOffset.ofTotalSeconds(utcOffsetSeconds)
            val now = LocalDateTime.now(offset)
            val dateStr = now.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))
            val timeStr = now.format(DateTimeFormatter.ofPattern("HH:mm"))
            dateStr to timeStr
        } catch (_: Exception) {
            "" to ""
        }
    }
}
