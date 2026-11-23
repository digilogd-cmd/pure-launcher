package com.pure.launcher.data.weather

import com.pure.launcher.data.model.AmbientLocation

/**
 * Pure refresh/cache decision logic for Ambient Info (ORDER 09C Section 24/34, ORDER 09C.1
 * Section 2/6/17).
 *
 * Documented refresh strategy: both weather and air quality refresh on the same 30-minute
 * interval. Neither changes meaningfully faster than that for a passive glance-at-CALM use
 * case, and PURE may be visible very frequently (Section 24 explicitly warns against a network
 * request on every recomposition) — refreshing "when stale" rather than "on every page swipe".
 */
object AmbientCacheLogic {

    const val REFRESH_INTERVAL_MILLIS = 30 * 60 * 1000L

    /** True when cached data is old enough (or absent) that a refresh should be attempted. */
    fun isStale(lastFetchedAtMillis: Long?, nowMillis: Long, intervalMillis: Long = REFRESH_INTERVAL_MILLIS): Boolean {
        if (lastFetchedAtMillis == null) return true
        return nowMillis - lastFetchedAtMillis >= intervalMillis
    }

    /** A cached reading is still reasonable to *show* (even if also stale-for-refresh purposes)
     * as long as it is not absurdly old — e.g. after the device was off for days. Shown data
     * older than this is treated as "no usable data" rather than confidently wrong (Section 25).
     */
    const val MAX_USABLE_AGE_MILLIS = 6 * 60 * 60 * 1000L // 6 hours

    fun isUsable(observedAtMillis: Long?, nowMillis: Long): Boolean {
        if (observedAtMillis == null) return false
        return nowMillis - observedAtMillis < MAX_USABLE_AGE_MILLIS
    }

    /** Whether a network fetch is used, or the cache is kept, when the caller wants a reading
     * for [requestedLocation] (ORDER 09C.1 Section 2 — extracted from [WeatherRepository] so the
     * decision itself is independently testable without a real DataStore/Context). */
    enum class RefreshDecision { USE_CACHE, FETCH }

    fun decideRefresh(
        cachedLocation: AmbientLocation?,
        cachedObservedAtMillis: Long?,
        requestedLocation: AmbientLocation,
        force: Boolean,
        nowMillis: Long
    ): RefreshDecision {
        val sameLocation = cachedLocation == requestedLocation
        val stale = isStale(cachedObservedAtMillis, nowMillis)
        return if (!force && sameLocation && !stale) RefreshDecision.USE_CACHE else RefreshDecision.FETCH
    }

    /** Whether a Current-location fetch attempt is worth repeating right now (ORDER 09C.1
     * Section 4/8 — ambient info must retry a previously-failed location fix instead of staying
     * silently broken forever, but must not re-attempt on every single foreground transition
     * once a reading has already been obtained; battery-conscious, Section 18). */
    fun shouldRetryCurrentLocation(
        lastAttemptFailed: Boolean,
        observedAtMillis: Long?,
        nowMillis: Long
    ): Boolean {
        return lastAttemptFailed || isStale(observedAtMillis, nowMillis)
    }
}
