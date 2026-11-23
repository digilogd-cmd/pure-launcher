package com.pure.launcher.data.repository

import android.content.Context
import android.content.SharedPreferences

/**
 * Lightweight, privacy-first local storage for recently launched apps from search.
 * Maximum 5 items. Stores stable launcher app identifiers (id or packageName).
 * No accounts, no cloud, no analytics.
 */
class RecentSearchRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("pure_search_recents", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_RECENTS = "recent_app_ids"
        private const val MAX_RECENTS = 5
    }

    fun getRecentAppIds(): List<String> {
        val raw = prefs.getString(KEY_RECENTS, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(",").filter { it.isNotBlank() }
    }

    fun addRecentApp(appId: String) {
        if (appId.isBlank()) return
        val current = getRecentAppIds().toMutableList()
        current.remove(appId)
        current.add(0, appId)
        val trimmed = current.take(MAX_RECENTS)
        prefs.edit().putString(KEY_RECENTS, trimmed.joinToString(",")).apply()
    }

    fun clearRecents() {
        prefs.edit().remove(KEY_RECENTS).apply()
    }
}
