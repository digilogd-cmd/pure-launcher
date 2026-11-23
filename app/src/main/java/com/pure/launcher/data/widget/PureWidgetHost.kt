package com.pure.launcher.data.widget

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.util.Log

/**
 * PURE's single AppWidgetHost owner (ORDER 09A Section 3/4).
 *
 * ONE process-wide singleton instance, ONE stable [HOST_ID] chosen once and never changed.
 * [HOST_ID] only needs to be unique WITHIN PURE's own usage — Android's AppWidgetService scopes
 * a host by the pair (calling package, hostId), so any constant integer PURE picks is safe: it
 * can never collide with another app's host, and since PURE only ever creates one
 * [AppWidgetHost] instance for this one constant id, re-creating this singleton (e.g. after
 * process death) always reconnects to the SAME previously-allocated widget ids rather than
 * losing track of them.
 *
 * Lifecycle: [startListening]/[stopListening] must be called from the launcher Activity's
 * onStart/onStop (see [com.pure.launcher.MainActivity]) — this is the standard AOSP launcher
 * pattern (matches androidx/Launcher3's own AppWidgetHost usage) and is what actually delivers
 * live widget content updates only while PURE is visible, avoiding unnecessary background work.
 * All platform calls here are wrapped in try/catch: a single misbehaving third-party widget
 * provider must never crash the launcher (ORDER 09A Section 29).
 */
class PureWidgetHost private constructor(context: Context) {

    private val appContext = context.applicationContext
    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(appContext)
    private val appWidgetHost = AppWidgetHost(appContext, HOST_ID)

    fun startListening() {
        try {
            appWidgetHost.startListening()
        } catch (e: Exception) {
            Log.w(TAG, "startListening failed", e)
        }
    }

    fun stopListening() {
        try {
            appWidgetHost.stopListening()
        } catch (e: Exception) {
            Log.w(TAG, "stopListening failed", e)
        }
    }

    fun allocateAppWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteAppWidgetId(appWidgetId: Int) {
        try {
            appWidgetHost.deleteAppWidgetId(appWidgetId)
        } catch (e: Exception) {
            Log.w(TAG, "deleteAppWidgetId($appWidgetId) failed", e)
        }
    }

    /** All widget ids currently allocated to PURE's host, per the platform's own bookkeeping. */
    fun getAllocatedIds(): Set<Int> {
        return try {
            appWidgetHost.appWidgetIds.toSet()
        } catch (e: Exception) {
            Log.w(TAG, "getAllocatedIds failed", e)
            emptySet()
        }
    }

    fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        return try {
            appWidgetManager.getAppWidgetInfo(appWidgetId)
        } catch (e: Exception) {
            Log.w(TAG, "getAppWidgetInfo($appWidgetId) failed", e)
            null
        }
    }

    /**
     * ORDER 09B Section 10/11 compatibility fix: this previously was the one unguarded platform
     * call in this class (every other method here already wraps its call). A genuinely broken
     * third-party provider (category F in the ORDER 09B compatibility audit — e.g. a RemoteViews
     * inflation failure) can throw here; the caller must treat null exactly like "no provider
     * info" and degrade to a blank SPACE rather than let the exception propagate into Compose.
     */
    fun createView(context: Context, appWidgetId: Int, info: AppWidgetProviderInfo): AppWidgetHostView? {
        return try {
            appWidgetHost.createView(context, appWidgetId, info)
        } catch (e: Exception) {
            Log.w(TAG, "createView($appWidgetId) failed", e)
            null
        }
    }

    /**
     * Installed widget providers for the CURRENT user profile only (ORDER 09B Section 9). No-arg
     * [AppWidgetManager.getInstalledProviders] already scopes to the calling process's own user,
     * but a defensive filter on [AppWidgetProviderInfo.profile] is kept here so a work-profile or
     * Secure-Folder-style entry can never slip into the picker even if some OEM build's platform
     * behavior differs — binding a provider from another profile would fail regardless, so this
     * is a real compatibility guard, not just a filter for tidiness (category D in the ORDER 09B
     * compatibility audit). Work-profile widget support itself remains out of scope (ORDER 09A).
     */
    fun getInstalledProviders(): List<AppWidgetProviderInfo> {
        return try {
            val currentUser = android.os.Process.myUserHandle()
            appWidgetManager.installedProviders.filter { it.profile == currentUser }
        } catch (e: Exception) {
            Log.w(TAG, "getInstalledProviders failed", e)
            emptyList()
        }
    }

    companion object {
        private const val TAG = "PureWidgetHost"

        // Arbitrary, stable, PURE-owned host id. See class doc for why any constant is safe.
        private const val HOST_ID = 4247

        @Volatile
        private var INSTANCE: PureWidgetHost? = null

        fun getInstance(context: Context): PureWidgetHost {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: PureWidgetHost(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
