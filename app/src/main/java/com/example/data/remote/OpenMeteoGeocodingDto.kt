package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class OpenMeteoGeocodingResponseDto(
    @Json(name = "results") val results: List<GeocodingResultDto>? = null,
)

@JsonClass(generateAdapter = true)
data class GeocodingResultDto(
    @Json(name = "id") val id: Long,
    @Json(name = "name") val name: String,
    @Json(name = "latitude") val latitude: Double,
    @Json(name = "longitude") val longitude: Double,
    @Json(name = "country") val country: String? = null,
    @Json(name = "country_code") val countryCode: String? = null,
    @Json(name = "admin1") val admin1: String? = null,
    @Json(name = "timezone") val timezone: String? = null,
)

@JsonClass(generateAdapter = true)
data class NominatimReverseDto(
    @Json(name = "address") val address: NominatimAddressDto? = null,
    @Json(name = "display_name") val displayName: String? = null,
)

@JsonClass(generateAdapter = true)
data class NominatimAddressDto(
    @Json(name = "city") val city: String? = null,
    @Json(name = "town") val town: String? = null,
    @Json(name = "village") val village: String? = null,
    @Json(name = "suburb") val suburb: String? = null,
    @Json(name = "state") val state: String? = null,
    @Json(name = "country") val country: String? = null,
)

@JsonClass(generateAdapter = true)
data class RainViewerResponseDto(
    @Json(name = "version") val version: String = "",
    @Json(name = "generated") val generated: Long = 0L,
    @Json(name = "host") val host: String = "https://tilecache.rainviewer.com",
    @Json(name = "radar") val radar: RainViewerRadarDto? = null,
)

@JsonClass(generateAdapter = true)
data class RainViewerRadarDto(
    @Json(name = "past") val past: List<RainViewerFrameDto> = emptyList(),
    @Json(name = "nowcast") val nowcast: List<RainViewerFrameDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class RainViewerFrameDto(
    @Json(name = "time") val time: Long,
    @Json(name = "path") val path: String,
)
