package com.pure.launcher.data.repository

import android.content.Context
import android.util.Log
import com.pure.launcher.BuildConfig
import com.pure.launcher.data.model.AmbientLocation
import com.pure.launcher.data.model.AmbientWeather
import com.pure.launcher.data.weather.AmbientCacheLogic
import com.pure.launcher.data.weather.OpenMeteoClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

private const val TAG = "WeatherRepository"

private fun debugLog(message: String) {
    if (BuildConfig.DEBUG) Log.d(TAG, message)
}

/**
 * Domain boundary between CALM's UI and the real weather/air-quality provider (ORDER 09C
 * Section 23). The UI (via [com.pure.launcher.ui.home.AmbientViewModel]) only ever sees
 * [AmbientWeather] and [AmbientLocation] — never raw provider JSON, and never
 * [OpenMeteoClient] directly.
 */
class WeatherRepository private constructor(context: Context) {

    private val settingsRepository = PureSettingsRepository.getInstance(context)

    /** Last known-good reading, persisted across restarts (Section 26 — shown immediately on
     * startup rather than blocking on a network fetch). */
    val cachedWeather: Flow<AmbientWeather?> = settingsRepository.ambientCache

    /**
     * Refreshes if [AmbientCacheLogic] considers the cache stale for [location] (or [force]d),
     * persists a successful result, and returns the value CALM should display right now — the
     * fresh result if the fetch succeeded, or whatever was already cached otherwise (Section 25:
     * a failed refresh must never erase the last good reading).
     */
    suspend fun refreshIfNeeded(location: AmbientLocation, force: Boolean = false): AmbientWeather? {
        val cached = settingsRepository.ambientCache.firstOrNull()

        val decision = AmbientCacheLogic.decideRefresh(
            cachedLocation = cached?.location,
            cachedObservedAtMillis = cached?.observedAtMillis,
            requestedLocation = location,
            force = force,
            nowMillis = System.currentTimeMillis()
        )
        debugLog("refreshIfNeeded: force=$force decision=$decision cachedPresent=${cached != null}")
        if (decision == AmbientCacheLogic.RefreshDecision.USE_CACHE) {
            debugLog("refreshIfNeeded: cache fresh enough, skipping network fetch")
            return cached
        }

        val fresh = OpenMeteoClient.fetchWeather(location)
        debugLog("refreshIfNeeded: network fetch result present=${fresh != null}")
        if (fresh != null) {
            settingsRepository.setAmbientCache(fresh)
            return fresh
        }
        // Fetch failed: preserve whatever was already cached rather than showing nothing/erroring.
        return cached
    }

    suspend fun searchLocations(query: String, languageTag: String): List<AmbientLocation> {
        return OpenMeteoClient.searchLocations(query, languageTag)
    }

    companion object {
        @Volatile
        private var INSTANCE: WeatherRepository? = null

        fun getInstance(context: Context): WeatherRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: WeatherRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
