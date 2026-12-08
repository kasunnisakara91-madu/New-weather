package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherDao {

    @Query("SELECT * FROM saved_locations ORDER BY isCurrentGps DESC, isDefault DESC, lastUpdatedMillis DESC")
    fun observeSavedLocations(): Flow<List<SavedLocationEntity>>

    @Query("SELECT * FROM saved_locations ORDER BY isCurrentGps DESC, isDefault DESC, lastUpdatedMillis DESC")
    suspend fun getSavedLocationsOnce(): List<SavedLocationEntity>

    @Query("SELECT * FROM saved_locations WHERE locationKey = :key LIMIT 1")
    suspend fun getLocationByKey(key: String): SavedLocationEntity?

    @Query("SELECT * FROM saved_locations WHERE isCurrentGps = 1 LIMIT 1")
    suspend fun getGpsLocationOnce(): SavedLocationEntity?

    @Query("SELECT * FROM saved_locations WHERE isDefault = 1 LIMIT 1")
    suspend fun getDefaultLocationOnce(): SavedLocationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocation(location: SavedLocationEntity): Long

    @Query("DELETE FROM saved_locations WHERE isCurrentGps = 1")
    suspend fun clearGpsLocations()

    @Query("UPDATE saved_locations SET isDefault = 0")
    suspend fun clearDefaultFlags()

    @Query("UPDATE saved_locations SET isDefault = 1 WHERE locationKey = :locationKey")
    suspend fun markAsDefault(locationKey: String)

    @Query("DELETE FROM saved_locations WHERE locationKey = :locationKey")
    suspend fun deleteLocationByKey(locationKey: String)

    @Query("SELECT * FROM weather_cache WHERE locationKey = :locationKey LIMIT 1")
    fun observeWeatherCache(locationKey: String): Flow<WeatherCacheEntity?>

    @Query("SELECT * FROM weather_cache WHERE locationKey = :locationKey LIMIT 1")
    suspend fun getWeatherCacheOnce(locationKey: String): WeatherCacheEntity?

    @Query("SELECT * FROM weather_cache ORDER BY fetchedAtMillis DESC LIMIT 1")
    suspend fun getMostRecentCacheOnce(): WeatherCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeatherCache(cache: WeatherCacheEntity)

    @Query("SELECT * FROM alert_history WHERE signature = :signature LIMIT 1")
    suspend fun getAlertHistory(signature: String): AlertHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlertHistory(alert: AlertHistoryEntity)

    @Query("DELETE FROM alert_history WHERE sentAtMillis < :cutoffMillis")
    suspend fun pruneOldAlertHistory(cutoffMillis: Long)
}
