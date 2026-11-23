package com.pure.launcher.data.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.coroutines.resume

/**
 * Battery-conscious, single-shot location lookup for Ambient Info's "Current location" mode
 * (ORDER 09C Section 17/18/28).
 *
 * Deliberately uses the framework's own [LocationManager] rather than adding a Play Services
 * location dependency for one occasional lookup. Requests exactly ONE fix (never continuous
 * updates/tracking) from the network provider where available, falling back to GPS only if
 * network location is unavailable on the device — weather does not need navigation-grade
 * accuracy, so [Manifest.permission.ACCESS_COARSE_LOCATION] is the only permission ever
 * requested (never ACCESS_FINE_LOCATION, never background location).
 */
object PureLocationProvider {

    private const val TAG = "PureLocationProvider"
    private const val TIMEOUT_MILLIS = 15_000L

    fun hasPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
    }

    /** True if the device's system-wide Location toggle has at least one usable provider on.
     * Distinct from app permission — a user can grant PURE the permission while the device's
     * Location setting itself is off, in which case no provider will ever produce a fix and
     * PURE should say so rather than waiting silently (ORDER 09C.1 Section 4/8). */
    fun isLocationServicesEnabled(context: Context): Boolean {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ||
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
    }

    /** Returns null if permission is missing, no provider is available, or lookup times out —
     * never throws. The caller falls back to Manual location on null (Section 18).
     *
     * ORDER 09C.1 fix: tries the system's already-cached last-known location FIRST. A fresh
     * fix (especially from cold GPS, indoors, or a real device's stricter provider throttling)
     * can take longer than [TIMEOUT_MILLIS] or never arrive at all, while most real devices keep
     * a recent last-known fix warm from other apps/system services. Weather does not need
     * navigation-grade freshness, so any last-known fix is an acceptable, much more reliable
     * answer — this is the concrete fix for real-Galaxy "Current location" never resolving. */
    suspend fun getCurrentLocation(context: Context): Location? {
        if (!hasPermission(context)) return null
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

        bestLastKnownLocation(locationManager)?.let { return it }

        val provider = when {
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> return null
        }

        return try {
            withTimeoutOrNull(TIMEOUT_MILLIS) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    getCurrentLocationApi30(locationManager, provider)
                } else {
                    getCurrentLocationLegacy(locationManager, provider)
                }
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Location permission revoked mid-flight", e)
            null
        } catch (e: Exception) {
            Log.w(TAG, "getCurrentLocation failed", e)
            null
        }
    }

    /** The freshest last-known fix across NETWORK/GPS/"fused" providers, or null if none has one
     * yet (e.g. a genuinely fresh device/emulator that has never resolved a location before).
     *
     * Includes the literal "fused" provider name (Google Play Services' own registered
     * provider on most real Android devices — separate from the platform's [LocationManager]
     * NETWORK/GPS providers, and where most apps' actual last fix ends up cached in practice).
     * Referenced by name rather than [LocationManager.FUSED_PROVIDER] (API 31+ only, and a
     * different concept) so this keeps working down to PURE's real minSdk. */
    private fun bestLastKnownLocation(locationManager: LocationManager): Location? {
        val candidates = listOfNotNull(
            safeLastKnown(locationManager, LocationManager.NETWORK_PROVIDER),
            safeLastKnown(locationManager, LocationManager.GPS_PROVIDER),
            safeLastKnown(locationManager, "fused")
        )
        return candidates.maxByOrNull { it.time }
    }

    private fun safeLastKnown(locationManager: LocationManager, provider: String): Location? {
        return try {
            locationManager.getLastKnownLocation(provider)
        } catch (e: SecurityException) {
            null
        } catch (e: IllegalArgumentException) {
            // Provider not present on this device at all.
            null
        }
    }

    // ORDER 10 release hardening: @RequiresApi/@RequiresPermission make explicit, for lint's
    // static analysis, the two guarantees the caller (getCurrentLocation, above) already
    // enforces at runtime — the Build.VERSION.SDK_INT >= R branch and the hasPermission(context)
    // check. Lint cannot trace either guarantee across a private-function call boundary on its
    // own; these annotations (plus the explicit SecurityException catch below, which lint's
    // MissingPermission check specifically looks for) resolve real `lintRelease` failures without
    // changing runtime behavior — this function was never reachable without both already holding.
    @RequiresApi(Build.VERSION_CODES.R)
    @RequiresPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
    private suspend fun getCurrentLocationApi30(
        locationManager: LocationManager,
        provider: String
    ): Location? = suspendCancellableCoroutine { continuation ->
        val cancellationSignal = CancellationSignal()
        val executor = Executors.newSingleThreadExecutor()
        continuation.invokeOnCancellation { cancellationSignal.cancel() }
        try {
            locationManager.getCurrentLocation(provider, cancellationSignal, executor) { location ->
                if (continuation.isActive) continuation.resume(location)
            }
        } catch (e: SecurityException) {
            if (continuation.isActive) continuation.resume(null)
        } catch (e: Exception) {
            if (continuation.isActive) continuation.resume(null)
        }
    }

    @RequiresPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
    private suspend fun getCurrentLocationLegacy(
        locationManager: LocationManager,
        provider: String
    ): Location? = suspendCancellableCoroutine { continuation ->
        val listener = object : android.location.LocationListener {
            override fun onLocationChanged(location: Location) {
                if (continuation.isActive) continuation.resume(location)
                locationManager.removeUpdates(this)
            }

            @Deprecated("Deprecated in Java, part of the LocationListener interface contract")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {
                if (continuation.isActive) continuation.resume(null)
                locationManager.removeUpdates(this)
            }
        }
        continuation.invokeOnCancellation { locationManager.removeUpdates(listener) }
        try {
            @Suppress("DEPRECATION")
            locationManager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
        } catch (e: SecurityException) {
            if (continuation.isActive) continuation.resume(null)
        } catch (e: Exception) {
            if (continuation.isActive) continuation.resume(null)
        }
    }

    /** Best-effort reverse geocoding to a short human-readable display name. Never throws —
     * falls back to a generic label if the platform Geocoder is unavailable or fails. */
    fun displayNameFor(context: Context, location: Location): String {
        return try {
            @Suppress("DEPRECATION")
            val geocoder = Geocoder(context, Locale.getDefault())
            @Suppress("DEPRECATION")
            val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
            val address = addresses?.firstOrNull()
            address?.subLocality ?: address?.locality ?: address?.adminArea ?: "Current location"
        } catch (e: Exception) {
            Log.w(TAG, "Reverse geocoding failed", e)
            "Current location"
        }
    }
}
