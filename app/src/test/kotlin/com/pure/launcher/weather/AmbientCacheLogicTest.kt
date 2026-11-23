package com.pure.launcher.weather

import com.pure.launcher.data.model.AmbientLocation
import com.pure.launcher.data.weather.AmbientCacheLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Direct production test of AmbientCacheLogic (ORDER 09C Section 34 items N/O/P).
 */
class AmbientCacheLogicTest {

    private val now = 1_000_000_000L

    // J/O. stale cache triggers refresh decision
    @Test
    fun testStaleCacheTriggersRefresh() {
        val thirtyOneMinutesAgo = now - (31 * 60 * 1000L)
        assertTrue(AmbientCacheLogic.isStale(thirtyOneMinutesAgo, now))
    }

    // P. fresh cache avoids unnecessary refresh
    @Test
    fun testFreshCacheAvoidsRefresh() {
        val fiveMinutesAgo = now - (5 * 60 * 1000L)
        assertFalse(AmbientCacheLogic.isStale(fiveMinutesAgo, now))
    }

    @Test
    fun testNoPriorFetchIsAlwaysStale() {
        assertTrue(AmbientCacheLogic.isStale(null, now))
    }

    // N. cached valid data shown before refresh -> governed by isUsable, independent of isStale.
    @Test
    fun testRecentDataIsUsableEvenIfStaleForRefresh() {
        val fortyMinutesAgo = now - (40 * 60 * 1000L)
        assertTrue(AmbientCacheLogic.isStale(fortyMinutesAgo, now)) // due for a refresh...
        assertTrue(AmbientCacheLogic.isUsable(fortyMinutesAgo, now)) // ...but still fine to show meanwhile
    }

    @Test
    fun testVeryOldDataIsNotUsable() {
        val sevenHoursAgo = now - (7 * 60 * 60 * 1000L)
        assertFalse(AmbientCacheLogic.isUsable(sevenHoursAgo, now))
    }

    @Test
    fun testNoDataIsNotUsable() {
        assertFalse(AmbientCacheLogic.isUsable(null, now))
    }

    // ---- decideRefresh (ORDER 09C.1 Section 2/17 — "manual location triggers refresh decision") ----

    private val seoul = AmbientLocation("Seoul, South Korea", 37.566, 126.9784)
    private val busan = AmbientLocation("Busan, South Korea", 35.1796, 129.0756)

    @Test
    fun testDecideRefreshUsesCacheWhenSameLocationAndFresh() {
        val decision = AmbientCacheLogic.decideRefresh(
            cachedLocation = seoul,
            cachedObservedAtMillis = now - (5 * 60 * 1000L),
            requestedLocation = seoul,
            force = false,
            nowMillis = now
        )
        assertEquals(AmbientCacheLogic.RefreshDecision.USE_CACHE, decision)
    }

    @Test
    fun testDecideRefreshFetchesWhenLocationDiffers() {
        val decision = AmbientCacheLogic.decideRefresh(
            cachedLocation = seoul,
            cachedObservedAtMillis = now - (5 * 60 * 1000L),
            requestedLocation = busan,
            force = false,
            nowMillis = now
        )
        assertEquals(AmbientCacheLogic.RefreshDecision.FETCH, decision)
    }

    @Test
    fun testDecideRefreshFetchesWhenCacheStaleEvenIfSameLocation() {
        val decision = AmbientCacheLogic.decideRefresh(
            cachedLocation = seoul,
            cachedObservedAtMillis = now - (40 * 60 * 1000L),
            requestedLocation = seoul,
            force = false,
            nowMillis = now
        )
        assertEquals(AmbientCacheLogic.RefreshDecision.FETCH, decision)
    }

    @Test
    fun testDecideRefreshForcesFetchEvenWhenFreshAndSameLocation() {
        val decision = AmbientCacheLogic.decideRefresh(
            cachedLocation = seoul,
            cachedObservedAtMillis = now - (5 * 60 * 1000L),
            requestedLocation = seoul,
            force = true,
            nowMillis = now
        )
        assertEquals(AmbientCacheLogic.RefreshDecision.FETCH, decision)
    }

    @Test
    fun testDecideRefreshFetchesWhenNoCacheExists() {
        val decision = AmbientCacheLogic.decideRefresh(
            cachedLocation = null,
            cachedObservedAtMillis = null,
            requestedLocation = seoul,
            force = false,
            nowMillis = now
        )
        assertEquals(AmbientCacheLogic.RefreshDecision.FETCH, decision)
    }

    // ---- shouldRetryCurrentLocation (ORDER 09C.1 Section 4/8/17 — "no-location state") ----

    @Test
    fun testShouldRetryCurrentLocationWhenLastAttemptFailedEvenIfNotStale() {
        assertTrue(
            AmbientCacheLogic.shouldRetryCurrentLocation(
                lastAttemptFailed = true,
                observedAtMillis = now - (5 * 60 * 1000L),
                nowMillis = now
            )
        )
    }

    @Test
    fun testShouldRetryCurrentLocationWhenStaleEvenIfLastAttemptSucceeded() {
        assertTrue(
            AmbientCacheLogic.shouldRetryCurrentLocation(
                lastAttemptFailed = false,
                observedAtMillis = now - (40 * 60 * 1000L),
                nowMillis = now
            )
        )
    }

    @Test
    fun testShouldNotRetryCurrentLocationWhenFreshAndLastAttemptSucceeded() {
        assertFalse(
            AmbientCacheLogic.shouldRetryCurrentLocation(
                lastAttemptFailed = false,
                observedAtMillis = now - (5 * 60 * 1000L),
                nowMillis = now
            )
        )
    }

    @Test
    fun testShouldRetryCurrentLocationWhenNeverResolved() {
        assertTrue(
            AmbientCacheLogic.shouldRetryCurrentLocation(
                lastAttemptFailed = false,
                observedAtMillis = null,
                nowMillis = now
            )
        )
    }
}
