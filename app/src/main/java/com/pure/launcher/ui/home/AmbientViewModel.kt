package com.pure.launcher.ui.home

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pure.launcher.BuildConfig
import com.pure.launcher.data.location.PureLocationProvider
import com.pure.launcher.data.model.AmbientLocation
import com.pure.launcher.data.model.AmbientLocationMode
import com.pure.launcher.data.model.AmbientSettings
import com.pure.launcher.data.model.AmbientWeather
import com.pure.launcher.data.repository.PureSettingsRepository
import com.pure.launcher.data.repository.WeatherRepository
import com.pure.launcher.data.weather.AmbientCacheLogic
import com.pure.launcher.designsystem.AmbientSize
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

private const val TAG = "AmbientViewModel"

/** ORDER 09C.1 Section 16 — pipeline tracing gated to debug builds only; never compiled into a
 * release build's log output, never includes coordinates. */
private fun debugLog(message: String) {
    if (BuildConfig.DEBUG) Log.d(TAG, message)
}

data class AmbientUiState(
    val settings: AmbientSettings = AmbientSettings(),
    val weather: AmbientWeather? = null,
    val isResolvingCurrentLocation: Boolean = false,
    // ORDER 09C.1 Section 4/8 fix: distinguishes "Current location mode is selected" from "a
    // coordinate was actually obtained". Settings must not claim success it never achieved.
    val currentLocationUnavailable: Boolean = false
)

/**
 * CALM Ambient Info orchestration (ORDER 09C Part B).
 *
 * Owns Ambient's configuration + cached reading (both persisted via [PureSettingsRepository]
 * through [WeatherRepository]) and the "Current location" permission round trip. Mirrors
 * [com.pure.launcher.ui.home.space.SpaceWidgetViewModel]'s established split: [MainActivity]
 * owns the actual permission `ActivityResultLauncher` (only an Activity can register one) and
 * forwards its result into [onLocationPermissionResult]; this ViewModel owns the decision of
 * what to do with that result.
 *
 * Section 33 — Ambient retrieval is never a startup dependency: [init] only starts an
 * asynchronous, best-effort refresh. CALM itself renders immediately regardless of network,
 * location, or provider state.
 */
class AmbientViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = PureSettingsRepository.getInstance(application)
    private val weatherRepository = WeatherRepository.getInstance(application)

    private val _weather = MutableStateFlow<AmbientWeather?>(null)
    private val _isResolvingCurrentLocation = MutableStateFlow(false)
    private val _currentLocationUnavailable = MutableStateFlow(false)

    private val _requestLocationPermission = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val requestLocationPermission: SharedFlow<Unit> = _requestLocationPermission

    // Section 20/29: "Change location" in Settings opens a small search overlay.
    private val _locationSearchOpen = MutableStateFlow(false)
    val locationSearchOpen: StateFlow<Boolean> = _locationSearchOpen.asStateFlow()

    fun openLocationSearch() {
        _locationSearchOpen.value = true
    }

    fun dismissLocationSearch() {
        _locationSearchOpen.value = false
    }

    val uiState: StateFlow<AmbientUiState> = combine(
        settingsRepository.ambientSettings,
        _weather,
        _isResolvingCurrentLocation,
        _currentLocationUnavailable
    ) { settings, weather, resolving, currentLocationUnavailable ->
        AmbientUiState(
            settings = settings,
            weather = weather,
            isResolvingCurrentLocation = resolving,
            currentLocationUnavailable = currentLocationUnavailable
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AmbientUiState()
    )

    init {
        // Show whatever was cached immediately (Section 26); then, only if Ambient is actually
        // enabled, attempt one best-effort background refresh. Never blocks CALM's own render.
        viewModelScope.launch {
            _weather.value = settingsRepository.ambientCache.first()
            debugLog("init: cache loaded, present=${_weather.value != null}")
        }
        refreshIfStale()
    }

    /** Refreshes Ambient Info in the background if enabled and the cache is stale for the
     * currently-configured location. Safe to call repeatedly (e.g. whenever CALM becomes
     * visible, or PURE returns to the foreground — see [MainActivity.onResume]) —
     * [WeatherRepository] itself decides whether a network call is actually needed. */
    fun refreshIfStale() {
        viewModelScope.launch {
            val settings = settingsRepository.ambientSettings.first()
            debugLog("refreshIfStale: enabled=${settings.enabled} mode=${settings.locationMode}")
            if (!settings.enabled) return@launch

            when (settings.locationMode) {
                AmbientLocationMode.MANUAL -> {
                    val location = settings.manualLocation
                    if (location == null) {
                        debugLog("refreshIfStale: MANUAL mode but no location saved yet")
                        return@launch
                    }
                    val result = weatherRepository.refreshIfNeeded(location)
                    debugLog("refreshIfStale: manual fetch result present=${result != null}")
                    if (result != null) _weather.value = result
                }
                AmbientLocationMode.CURRENT -> {
                    // Battery-conscious gate (ORDER 09C.1 Section 4/8): refreshIfStale() runs on
                    // every app resume (see MainActivity.onResume), not just cold start. A
                    // location fetch is only worth repeating when the last attempt is known to
                    // have failed, or the cached reading is genuinely stale/absent — never on
                    // every single foreground transition once things are already working.
                    val shouldRetry = AmbientCacheLogic.shouldRetryCurrentLocation(
                        lastAttemptFailed = _currentLocationUnavailable.value,
                        observedAtMillis = _weather.value?.observedAtMillis,
                        nowMillis = System.currentTimeMillis()
                    )
                    if (shouldRetry) {
                        refreshForCurrentLocation()
                    } else {
                        debugLog("refreshIfStale: CURRENT mode already has a fresh reading, skipping")
                    }
                }
            }
        }
    }

    private suspend fun refreshForCurrentLocation() {
        val context = getApplication<Application>()
        if (!PureLocationProvider.hasPermission(context)) {
            debugLog("refreshForCurrentLocation: no ACCESS_COARSE_LOCATION permission")
            _currentLocationUnavailable.value = true
            return
        }
        if (!PureLocationProvider.isLocationServicesEnabled(context)) {
            debugLog("refreshForCurrentLocation: device Location setting is off")
            _currentLocationUnavailable.value = true
            return
        }
        _isResolvingCurrentLocation.value = true
        try {
            val fix = PureLocationProvider.getCurrentLocation(context)
            if (fix == null) {
                debugLog("refreshForCurrentLocation: no fix obtained (timed out / no provider result)")
                _currentLocationUnavailable.value = true
                return
            }
            val displayName = PureLocationProvider.displayNameFor(context, fix)
            val location = AmbientLocation(displayName, fix.latitude, fix.longitude)
            val result = weatherRepository.refreshIfNeeded(location)
            debugLog("refreshForCurrentLocation: fix obtained, weather fetch result present=${result != null}")
            if (result != null) {
                _weather.value = result
                _currentLocationUnavailable.value = false
            } else {
                // A fix was obtained but the weather/network fetch itself failed — Section 25
                // says never erase a previously-good reading, so `_weather` is left untouched.
                // That previous reading is not "this location's weather" though, so Settings
                // must still say the current-location attempt did not resolve cleanly.
                _currentLocationUnavailable.value = true
            }
        } finally {
            _isResolvingCurrentLocation.value = false
        }
    }

    fun setAmbientEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAmbientEnabled(enabled)
            if (enabled) refreshIfStale()
        }
    }

    fun setWeatherEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAmbientWeatherEnabled(enabled) }
    }

    fun setAirQualityEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAmbientAirQualityEnabled(enabled) }
    }

    /** ORDER 09C.2 Part A — preset Ambient text size (Small/Medium/Large), independent of the
     * clock/date Home Size setting. */
    fun setAmbientSize(size: AmbientSize) {
        viewModelScope.launch { settingsRepository.setAmbientSize(size) }
    }

    /** Section 19 — manual location, no coordinates typed by the user, chosen from search results. */
    fun selectManualLocation(location: AmbientLocation) {
        viewModelScope.launch {
            settingsRepository.setAmbientManualLocation(location)
            // Switching to Manual retires any pending/failed Current-location attempt state.
            _currentLocationUnavailable.value = false
            val result = weatherRepository.refreshIfNeeded(location, force = true)
            debugLog("selectManualLocation: fetch result present=${result != null}")
            if (result != null) _weather.value = result
        }
    }

    /** Section 18 — permission is requested ONLY here, in direct response to the user's own
     * choice, never at launcher startup. */
    fun selectCurrentLocationMode() {
        val context = getApplication<Application>()
        if (PureLocationProvider.hasPermission(context)) {
            viewModelScope.launch {
                settingsRepository.setAmbientLocationMode(AmbientLocationMode.CURRENT)
                refreshForCurrentLocation()
            }
        } else {
            _requestLocationPermission.tryEmit(Unit)
        }
    }

    /** Called by MainActivity's permission ActivityResultLauncher callback. */
    fun onLocationPermissionResult(granted: Boolean) {
        if (!granted) {
            // Section 18 — do not nag; Manual location remains the usable path. Location mode
            // is deliberately left as-is (not forced to CURRENT) since we have no fix to show.
            return
        }
        viewModelScope.launch {
            settingsRepository.setAmbientLocationMode(AmbientLocationMode.CURRENT)
            refreshForCurrentLocation()
        }
    }

    suspend fun searchLocations(query: String): List<AmbientLocation> {
        return weatherRepository.searchLocations(query, Locale.getDefault().language)
    }
}
