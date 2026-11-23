package com.pure.launcher.ui.search

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pure.launcher.data.model.InstalledApp
import com.pure.launcher.data.model.SearchResult
import com.pure.launcher.data.model.SearchResultType
import com.pure.launcher.data.repository.PureAppRepository
import com.pure.launcher.data.repository.RecentSearchRepository
import com.pure.launcher.util.HangulUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class SearchUiState(
    val query: String = "",
    val appResults: List<SearchResult> = emptyList(),
    val webResult: SearchResult? = null,
    val recentApps: List<InstalledApp> = emptyList(),
    val isLoading: Boolean = true
)

class SearchViewModel(application: Application) : AndroidViewModel(application) {

    // Single source of truth across launcher
    private val appRepository = PureAppRepository.getInstance(application)
    private val recentRepository = RecentSearchRepository(application)

    private val _query = MutableStateFlow("")
    private val _recentRefreshTrigger = MutableStateFlow(0)

    val uiState: StateFlow<SearchUiState> = combine(
        _query,
        appRepository.apps,
        appRepository.isLoading,
        _recentRefreshTrigger
    ) { query, allApps, loading, _ ->
        val trimmed = query.trim()

        if (trimmed.isEmpty()) {
            val recentIds = recentRepository.getRecentAppIds()
            val idMap = allApps.associateBy { it.id }
            val pkgMap = allApps.associateBy { it.packageName }
            val recents = recentIds.mapNotNull { id ->
                idMap[id] ?: pkgMap[id]
            }

            SearchUiState(
                query = query,
                appResults = emptyList(),
                webResult = null,
                recentApps = recents,
                isLoading = loading
            )
        } else {
            // Rank app results with 4-tier ranking + Korean Choseong support
            val matched = rankApps(allApps, trimmed).mapIndexed { index, app ->
                SearchResult(
                    id = "app_${app.id}_$index",
                    type = SearchResultType.APP,
                    primaryText = app.label,
                    secondaryText = null,
                    app = app
                )
            }

            // Always provide WEB fallback (Zero Dead-End)
            val web = SearchResult(
                id = "web_fallback",
                type = SearchResultType.WEB,
                primaryText = "Search web for \"$trimmed\"",
                query = trimmed
            )

            SearchUiState(
                query = query,
                appResults = matched,
                webResult = web,
                recentApps = emptyList(),
                isLoading = loading
            )
        }
    }
        // ORDER 09C.2 Part B Section 5/14: SearchRanker.rankApps over the full app list is
        // CPU-bound and previously ran on Dispatchers.Main.immediate on every keystroke.
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SearchUiState()
        )

    fun onQueryChanged(newQuery: String) {
        _query.value = newQuery
    }

    fun clearQuery() {
        _query.value = ""
    }

    fun onAppLaunched(app: InstalledApp) {
        recentRepository.addRecentApp(app.id)
        _recentRefreshTrigger.update { it + 1 }
    }

    /**
     * PURE Search Ranking with Korean Choseong Foundation:
     * 1. Exact match (100)
     * 2. Exact prefix (75)
     * 3. Word prefix (50)
     * 4. Korean Choseong prefix / match (40)
     * 5. Substring (25)
     */
    fun rankApps(apps: List<InstalledApp>, query: String): List<InstalledApp> {
        return com.pure.launcher.search.SearchRanker.rankApps(apps, query)
    }
}
