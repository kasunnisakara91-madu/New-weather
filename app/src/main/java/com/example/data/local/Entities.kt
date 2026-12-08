package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_locations")
data class SavedLocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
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

@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val locationKey: String,
    val locationName: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val rawForecastJson: String,
    val fetchedAtMillis: Long,
)

@Entity(tableName = "alert_history")
data class AlertHistoryEntity(
    @PrimaryKey val signature: String,
    val alertType: String,
    val locationKey: String,
    val sentAtMillis: Long,
)
