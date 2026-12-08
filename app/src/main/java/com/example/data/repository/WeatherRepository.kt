package com.example.data.repository

import com.example.data.local.AlertHistoryEntity
import com.example.data.local.SavedLocationEntity
import com.example.data.local.WeatherCacheEntity
import com.example.data.local.WeatherDao
import com.example.data.remote.NetworkModule
import com.example.data.remote.OpenMeteoForecastDto
import com.example.data.remote.OpenMeteoGeocodingService
import com.example.data.remote.OpenMeteoWeatherService
import com.example.data.remote.RainViewerService
import com.example.domain.model.RadarFrame
import com.example.domain.model.RadarTimeline
import com.example.domain.model.WeatherForecast
import com.example.domain.model.WeatherLocation
import com.example.domain.model.WeatherMappers
import com.squareup.moshi.JsonDataException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

enum class WeatherErrorType {
    NO_INTERNET,
    API_UNAVAILABLE,
    INVALID_LOCATION,
    JSON_PARSING,
    UNKNOWN,
}

sealed class WeatherFetchResult {
    data class Live(val forecast: WeatherForecast) : WeatherFetchResult()
    data class CachedFallback(
        val forecast: WeatherForecast,
        val errorType: WeatherErrorType,
    ) : WeatherFetchResult()
    data class Error(val errorType: WeatherErrorType) : WeatherFetchResult()
}

sealed class CitySearchResult {
    data class Success(val cities: List<WeatherLocation>) : CitySearchResult()
    data object Empty : CitySearchResult()
    data class Error(val errorType: WeatherErrorType) : CitySearchResult()
}

class WeatherRepository(
    private val weatherDao: WeatherDao,
    private val weatherService: OpenMeteoWeatherService,
    private val geocodingService: OpenMeteoGeocodingService,
    private val rainViewerService: RainViewerService,
    private val networkMonitor: NetworkMonitor,
) {
    private val forecastAdapter = NetworkModule.moshi.adapter(OpenMeteoForecastDto::class.java)

    val savedLocationsFlow: Flow<List<WeatherLocation>> =
        weatherDao.observeSavedLocations().map { list ->
            list.map { it.toDomain() }
        }

    suspend fun getSavedLocationsOnce(): List<WeatherLocation> =
        weatherDao.getSavedLocationsOnce().map { it.toDomain() }

    suspend fun getLocationByKey(key: String): WeatherLocation? =
        weatherDao.getLocationByKey(key)?.toDomain()

    suspend fun getDefaultOrFirstLocation(): WeatherLocation? {
        return weatherDao.getDefaultLocationOnce()?.toDomain()
            ?: weatherDao.getGpsLocationOnce()?.toDomain()
            ?: weatherDao.getSavedLocationsOnce().firstOrNull()?.toDomain()
    }

    suspend fun saveLocation(location: WeatherLocation, markGps: Boolean = false): WeatherLocation {
        if (markGps) {
            weatherDao.clearGpsLocations()
        }
        val existing = weatherDao.getLocationByKey(location.locationKey)
        val entity = SavedLocationEntity(
            id = existing?.id ?: 0L,
            locationKey = location.locationKey,
            name = location.name,
            country = location.country,
            admin1 = location.admin1,
            latitude = location.latitude,
            longitude = location.longitude,
            timezone = location.timezone,
            isCurrentGps = markGps || (existing?.isCurrentGps == true),
            isDefault = existing?.isDefault ?: location.isDefault,
            lastUpdatedMillis = System.currentTimeMillis(),
        )
        val insertedId = weatherDao.upsertLocation(entity)
        return entity.copy(id = if (entity.id == 0L) insertedId else entity.id).toDomain()
    }

    suspend fun setDefaultLocation(locationKey: String) {
        weatherDao.clearDefaultFlags()
        weatherDao.markAsDefault(locationKey)
    }

    suspend fun removeLocation(locationKey: String) {
        weatherDao.deleteLocationByKey(locationKey)
    }

    suspend fun fetchWeather(location: WeatherLocation): WeatherFetchResult = withContext(Dispatchers.IO) {
        if (location.latitude !in -90.0..90.0 || location.longitude !in -180.0..180.0) {
            return@withContext WeatherFetchResult.Error(WeatherErrorType.INVALID_LOCATION)
        }

        if (!networkMonitor.isCurrentlyOnline()) {
            return@withContext loadCachedOrError(location, WeatherErrorType.NO_INTERNET)
        }

        return@withContext try {
            val dto = weatherService.getForecast(
                latitude = location.latitude,
                longitude = location.longitude,
            )
            val now = System.currentTimeMillis()
            val forecast = WeatherMappers.mapForecast(
                dto = dto,
                location = location,
                fetchedAtMillis = now,
                isFromCache = false,
            )
            val json = forecastAdapter.toJson(dto)
            weatherDao.upsertWeatherCache(
                WeatherCacheEntity(
                    locationKey = location.locationKey,
                    locationName = location.name,
                    country = location.country,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    rawForecastJson = json,
                    fetchedAtMillis = now,
                )
            )
            WeatherFetchResult.Live(forecast)
        } catch (e: JsonDataException) {
            loadCachedOrError(location, WeatherErrorType.JSON_PARSING)
        } catch (e: HttpException) {
            loadCachedOrError(location, WeatherErrorType.API_UNAVAILABLE)
        } catch (e: IOException) {
            loadCachedOrError(location, WeatherErrorType.NO_INTERNET)
        } catch (e: Exception) {
            loadCachedOrError(location, WeatherErrorType.UNKNOWN)
        }
    }

    suspend fun loadCachedOnly(location: WeatherLocation?): WeatherForecast? = withContext(Dispatchers.IO) {
        val cache = if (location != null) {
            weatherDao.getWeatherCacheOnce(location.locationKey)
        } else {
            weatherDao.getMostRecentCacheOnce()
        } ?: return@withContext null

        val dto = runCatching { forecastAdapter.fromJson(cache.rawForecastJson) }.getOrNull()
            ?: return@withContext null

        val loc = location ?: WeatherLocation(
            locationKey = cache.locationKey,
            name = cache.locationName,
            country = cache.country,
            latitude = cache.latitude,
            longitude = cache.longitude,
        )
        runCatching {
            WeatherMappers.mapForecast(
                dto = dto,
                location = loc,
                fetchedAtMillis = cache.fetchedAtMillis,
                isFromCache = true,
            )
        }.getOrNull()
    }

    private suspend fun loadCachedOrError(
        location: WeatherLocation,
        errorType: WeatherErrorType,
    ): WeatherFetchResult {
        val cached = loadCachedOnly(location)
        return if (cached != null) {
            WeatherFetchResult.CachedFallback(cached, errorType)
        } else {
            WeatherFetchResult.Error(errorType)
        }
    }

    suspend fun searchCities(query: String): CitySearchResult = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext CitySearchResult.Empty
        if (!networkMonitor.isCurrentlyOnline()) {
            return@withContext CitySearchResult.Error(WeatherErrorType.NO_INTERNET)
        }
        return@withContext try {
            val response = geocodingService.searchCities(name = trimmed)
            val list = response.results.orEmpty().map { dto ->
                WeatherLocation(
                    locationKey = WeatherMappers.locationKey(dto.latitude, dto.longitude),
                    name = dto.name,
                    country = dto.country.orEmpty(),
                    admin1 = dto.admin1.orEmpty(),
                    latitude = dto.latitude,
                    longitude = dto.longitude,
                    timezone = dto.timezone ?: "auto",
                )
            }
            if (list.isEmpty()) CitySearchResult.Empty else CitySearchResult.Success(list)
        } catch (e: JsonDataException) {
            CitySearchResult.Error(WeatherErrorType.JSON_PARSING)
        } catch (e: HttpException) {
            CitySearchResult.Error(WeatherErrorType.API_UNAVAILABLE)
        } catch (e: IOException) {
            CitySearchResult.Error(WeatherErrorType.NO_INTERNET)
        } catch (e: Exception) {
            CitySearchResult.Error(WeatherErrorType.UNKNOWN)
        }
    }

    suspend fun fetchRadarTimeline(): Result<RadarTimeline> = withContext(Dispatchers.IO) {
        if (!networkMonitor.isCurrentlyOnline()) {
            return@withContext Result.failure(IOException("Offline"))
        }
        return@withContext runCatching {
            val dto = rainViewerService.getWeatherMaps()
            val past = dto.radar?.past.orEmpty().map {
                RadarFrame(timeEpochSec = it.time, path = it.path, isNowcast = false)
            }
            val nowcast = dto.radar?.nowcast.orEmpty().map {
                RadarFrame(timeEpochSec = it.time, path = it.path, isNowcast = true)
            }
            RadarTimeline(
                host = dto.host.ifBlank { "https://tilecache.rainviewer.com" },
                frames = past + nowcast,
                generatedEpochSec = dto.generated,
            )
        }
    }

    suspend fun wasAlertRecentlySent(signature: String, cooldownMillis: Long = 6 * 3600_000L): Boolean {
        val existing = weatherDao.getAlertHistory(signature) ?: return false
        return (System.currentTimeMillis() - existing.sentAtMillis) < cooldownMillis
    }

    suspend fun recordAlertSent(signature: String, alertType: String, locationKey: String) {
        weatherDao.insertAlertHistory(
            AlertHistoryEntity(
                signature = signature,
                alertType = alertType,
                locationKey = locationKey,
                sentAtMillis = System.currentTimeMillis(),
            )
        )
        // Prune entries older than 7 days
        weatherDao.pruneOldAlertHistory(System.currentTimeMillis() - 7L * 24 * 3600_000L)
    }

    private fun SavedLocationEntity.toDomain() = WeatherLocation(
        id = id,
        locationKey = locationKey,
        name = name,
        country = country,
        admin1 = admin1,
        latitude = latitude,
        longitude = longitude,
        timezone = timezone,
        isCurrentGps = isCurrentGps,
        isDefault = isDefault,
        lastUpdatedMillis = lastUpdatedMillis,
    )
}
