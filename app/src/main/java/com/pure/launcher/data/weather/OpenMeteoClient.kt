package com.pure.launcher.data.weather

import android.util.Log
import com.pure.launcher.BuildConfig
import com.pure.launcher.data.model.AmbientLocation
import com.pure.launcher.data.model.AmbientWeather
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private fun debugLog(tag: String, message: String) {
    if (BuildConfig.DEBUG) Log.d(tag, message)
}

/**
 * Open-Meteo HTTP client (ORDER 09C Section 21/22/23).
 *
 * Provider investigation and decision (documented per Section 21): considered OpenWeatherMap
 * and the Korean government AirKorea/data.go.kr service alongside Open-Meteo (open-meteo.com).
 * Open-Meteo was chosen because:
 * - No API key/secret is required for non-commercial personal use at PURE's expected volume —
 *   this satisfies Section 22 by avoiding the "how do we ship a secret safely" problem entirely
 *   rather than needing a backend proxy or BuildConfig-injected key.
 * - It provides current weather with global coverage (including South Korea) and a separate,
 *   free current air-quality endpoint (PM10/PM2.5) at the same coordinate.
 * - It provides a free geocoding-by-name endpoint (used for manual location search), returning
 *   localized place names without requiring a paid Places API.
 * - Response format is small, stable JSON; documented WMO weather codes (see
 *   [WeatherConditionMapper]) rather than a proprietary condition enum.
 *
 * This is a plain HttpURLConnection/org.json client (both framework-provided) rather than a new
 * Retrofit/OkHttp dependency — three simple GET endpoints do not justify a new networking
 * dependency for this app.
 */
object OpenMeteoClient {

    private const val TAG = "OpenMeteoClient"
    private const val TIMEOUT_MILLIS = 10_000

    /** Fetches current weather AND air quality for [location]. Returns null on any failure —
     * the caller (WeatherRepository) is responsible for preserving the last good cached value
     * on failure (Section 25); this client never throws to its caller. */
    suspend fun fetchWeather(location: AmbientLocation): AmbientWeather? = withContext(Dispatchers.IO) {
        try {
            val weatherJson = get(
                "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=${location.latitude}&longitude=${location.longitude}" +
                    "&current=temperature_2m,weather_code&timezone=auto"
            ) ?: return@withContext null
            val current = weatherJson.getJSONObject("current")
            val temperature = current.getDouble("temperature_2m").toInt()
            val weatherCode = current.getInt("weather_code")

            val (pm10, pm25) = fetchAirQuality(location)

            AmbientWeather(
                location = location,
                temperatureCelsius = temperature,
                condition = WeatherConditionMapper.fromWmoCode(weatherCode),
                pm10 = pm10,
                pm25 = pm25,
                observedAtMillis = System.currentTimeMillis()
            )
        } catch (e: Exception) {
            Log.w(TAG, "fetchWeather failed", e)
            null
        }
    }

    private fun fetchAirQuality(location: AmbientLocation): Pair<Int?, Int?> {
        return try {
            val json = get(
                "https://air-quality-api.open-meteo.com/v1/air-quality" +
                    "?latitude=${location.latitude}&longitude=${location.longitude}" +
                    "&current=pm10,pm2_5"
            ) ?: return null to null
            val current = json.getJSONObject("current")
            val pm10 = if (current.has("pm10") && !current.isNull("pm10")) current.getDouble("pm10").toInt() else null
            val pm25 = if (current.has("pm2_5") && !current.isNull("pm2_5")) current.getDouble("pm2_5").toInt() else null
            pm10 to pm25
        } catch (e: Exception) {
            Log.w(TAG, "fetchAirQuality failed", e)
            null to null
        }
    }

    /** Manual location search by human-readable name (Section 19) — no coordinates required
     * from the user. [languageTag] steers localized result names (e.g. "ko" for Korean). */
    suspend fun searchLocations(query: String, languageTag: String): List<AmbientLocation> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val json = get(
                "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=10&language=$languageTag&format=json"
            ) ?: return@withContext emptyList()
            val results = json.optJSONArray("results") ?: return@withContext emptyList()
            (0 until results.length()).mapNotNull { i ->
                val entry = results.getJSONObject(i)
                val name = entry.optString("name", "")
                if (name.isBlank()) return@mapNotNull null
                val admin1 = entry.optString("admin1", "")
                val country = entry.optString("country", "")
                val displayName = listOf(name, admin1, country)
                    .filter { it.isNotBlank() }
                    .distinct()
                    .joinToString(", ")
                AmbientLocation(
                    displayName = displayName.ifBlank { name },
                    latitude = entry.getDouble("latitude"),
                    longitude = entry.getDouble("longitude")
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "searchLocations failed", e)
            emptyList()
        }
    }

    private fun get(urlString: String): JSONObject? {
        // Never logs query parameters (coordinates) even in debug builds — only the host, per
        // Section 6/16's "do not leak coordinates unnecessarily" instruction.
        val host = try { URL(urlString).host } catch (e: Exception) { "?" }
        val connection = URL(urlString).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = TIMEOUT_MILLIS
            connection.readTimeout = TIMEOUT_MILLIS
            connection.requestMethod = "GET"
            debugLog(TAG, "GET $host -> HTTP ${connection.responseCode}")
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                Log.w(TAG, "HTTP ${connection.responseCode} for $host")
                return null
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }
}
