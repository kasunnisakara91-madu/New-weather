# NEW WEATHER

**Tagline:** *Your Weather, Your World.*

NEW WEATHER is a native Android weather application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **DataStore**, **WorkManager**, and **Fused Location Provider**, powered by the free, keyless **Open-Meteo** APIs and **RainViewer** live radar tiles.

## Features

- **Real-Time Open-Meteo Forecasts:** Current conditions, 24-hour hourly forecast, and 7-day daily outlook (`temperature_2m`, `apparent_temperature`, `relative_humidity_2m`, `precipitation_probability`, `uv_index`, `sunrise`/`sunset`, `wind_speed_10m`, `wind_direction_10m`, and WMO `weather_code`).
- **GPS & Manual City Search:** Fused Location Provider auto-detection with reverse geocoding plus Open-Meteo Geocoding search for Sri Lankan and international cities, saved in Room.
- **Interactive Weather & Radar Map:** Live slippy map tiles (CARTO / OpenStreetMap) with RainViewer live precipitation radar timeline playback, pan/zoom controls, and saved city markers.
- **Background Notifications (WorkManager):** Configurable hourly weather summaries, rain probability alerts, thunderstorm forecast alerts, and forecast-based weather advisories with quiet hours and Android 13+ runtime permission handling.
- **Offline Support:** Automatically caches the latest Open-Meteo forecast in Room, indicates cached/offline state clearly, and refreshes when connectivity returns.
- **Bilingual Support:** Full **English** and **Sinhala (සිංහල)** UI, weather condition, notification, and error translations.
- **Adaptive & Dual Theme:** Dark Navy and Light Sky Material 3 themes with adaptive navigation rail on tablets/foldables.

## Attribution

- **Weather & Geocoding Data:** [Open-Meteo.com](https://open-meteo.com/) (CC BY 4.0) — no API key required.
- **Map Tiles:** © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors & [CARTO](https://carto.com/attributions).
- **Live Radar Layer:** [RainViewer](https://www.rainviewer.com/api.html).

## Building Locally

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```
