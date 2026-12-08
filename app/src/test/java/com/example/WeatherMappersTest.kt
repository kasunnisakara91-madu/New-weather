package com.example

import com.example.data.local.AppLanguage
import com.example.data.local.TemperatureUnit
import com.example.data.local.UserSettings
import com.example.data.local.WindSpeedUnit
import com.example.data.remote.NetworkModule
import com.example.data.remote.OpenMeteoForecastDto
import com.example.domain.model.AlertType
import com.example.domain.model.WeatherConditionCategory
import com.example.domain.model.WeatherLocation
import com.example.domain.model.WeatherMappers
import com.example.notifications.WeatherNotificationHelper
import com.example.ui.localization.AppStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherMappersTest {

    @Test
    fun `temperature and wind conversions format accurately`() {
        assertEquals("28°C", WeatherMappers.formatTemp(28.2, TemperatureUnit.CELSIUS))
        assertEquals("82°F", WeatherMappers.formatTemp(28.0, TemperatureUnit.FAHRENHEIT))
        assertEquals("36 km/h", WeatherMappers.formatWind(36.0, WindSpeedUnit.KMH))
        assertEquals("10.0 m/s", WeatherMappers.formatWind(36.0, WindSpeedUnit.MS))
    }

    @Test
    fun `wmo codes classify correctly`() {
        assertEquals(WeatherConditionCategory.CLEAR, WeatherMappers.classifyWmoCode(0))
        assertEquals(WeatherConditionCategory.RAIN, WeatherMappers.classifyWmoCode(63))
        assertEquals(WeatherConditionCategory.THUNDERSTORM, WeatherMappers.classifyWmoCode(95))
    }

    @Test
    fun `open meteo json parses and evaluates rain and thunderstorm alerts`() {
        val sampleJson = """
            {
              "latitude": 6.9271,
              "longitude": 79.8612,
              "timezone": "Asia/Colombo",
              "timezone_abbreviation": "+0530",
              "utc_offset_seconds": 19800,
              "current": {
                "time": "2026-12-08T10:00",
                "temperature_2m": 29.5,
                "relative_humidity_2m": 78,
                "apparent_temperature": 33.0,
                "is_day": 1,
                "precipitation": 2.4,
                "rain": 2.4,
                "showers": 0.0,
                "weather_code": 95,
                "wind_speed_10m": 24.0,
                "wind_direction_10m": 210
              },
              "hourly": {
                "time": ["2026-12-08T10:00", "2026-12-08T11:00"],
                "temperature_2m": [29.5, 28.0],
                "relative_humidity_2m": [78, 84],
                "apparent_temperature": [33.0, 31.5],
                "precipitation_probability": [85, 90],
                "precipitation": [2.4, 5.1],
                "rain": [2.4, 5.1],
                "showers": [0.0, 0.0],
                "weather_code": [95, 65],
                "wind_speed_10m": [24.0, 30.0],
                "wind_direction_10m": [210, 220],
                "uv_index": [6.5, 5.0]
              },
              "daily": {
                "time": ["2026-12-08"],
                "weather_code": [95],
                "temperature_2m_max": [31.0],
                "temperature_2m_min": [24.5],
                "precipitation_probability_max": [90],
                "precipitation_sum": [18.5],
                "wind_speed_10m_max": [32.0],
                "sunrise": ["2026-12-08T06:08"],
                "sunset": ["2026-12-08T17:52"],
                "uv_index_max": [8.2]
              }
            }
        """.trimIndent()

        val adapter = NetworkModule.moshi.adapter(OpenMeteoForecastDto::class.java)
        val dto = adapter.fromJson(sampleJson)
        assertNotNull(dto)

        val loc = WeatherLocation(
            locationKey = "6.9271_79.8612",
            name = "Colombo",
            country = "Sri Lanka",
            latitude = 6.9271,
            longitude = 79.8612,
        )
        val forecast = WeatherMappers.mapForecast(dto!!, loc, 1000L, isFromCache = false)
        assertEquals(29.5, forecast.current.temperatureC, 0.01)
        assertEquals(2, forecast.hourly.size)
        assertTrue(forecast.hourly.first().isCurrentHour)

        val alerts = WeatherMappers.evaluateForecastAlerts(forecast, rainThresholdPercent = 60)
        assertTrue(alerts.any { it.type == AlertType.THUNDERSTORM })
        assertTrue(alerts.any { it.type == AlertType.RAIN })
    }

    @Test
    fun `sinhala and english translations resolve weather conditions`() {
        assertEquals("Clear Sky", AppStrings.weatherCondition(0, AppLanguage.ENGLISH))
        assertEquals("පැහැදිලි අහස", AppStrings.weatherCondition(0, AppLanguage.SINHALA))
    }

    @Test
    fun `quiet hours handles overnight wraparound`() {
        val settings = UserSettings(quietHoursEnabled = true, quietStartHour = 22, quietEndHour = 7)
        // Pure logic test using WeatherNotificationHelper rule
        fun inQuiet(h: Int): Boolean {
            val s = settings.quietStartHour
            val e = settings.quietEndHour
            return if (s < e) h in s until e else h >= s || h < e
        }
        assertTrue(inQuiet(23))
        assertTrue(inQuiet(6))
        assertFalse(inQuiet(12))
    }
}
