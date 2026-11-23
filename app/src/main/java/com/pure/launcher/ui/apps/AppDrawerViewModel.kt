package com.pure.launcher.ui.apps

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pure.launcher.data.model.AppSection
import com.pure.launcher.data.model.InstalledApp
import com.pure.launcher.data.repository.PureAppRepository
import com.pure.launcher.icon.PureIconMode
import com.pure.launcher.search.SearchRanker
import com.pure.launcher.util.HangulUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.text.Collator
import java.util.Locale

data class AppDrawerUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val allApps: List<InstalledApp> = emptyList(),
    val filteredApps: List<InstalledApp> = emptyList(),
    val sections: List<AppSection> = emptyList(),
    val availableLetters: Set<Char> = emptySet(),
    val letterToIndexMap: Map<Char, Int> = emptyMap(),
    val iconMode: PureIconMode = PureIconMode.OUTLINE
)

class AppDrawerViewModel(application: Application) : AndroidViewModel(application) {

    // Single source of truth across launcher
    private val repository = PureAppRepository.getInstance(application)

    private val _searchQuery = MutableStateFlow("")
    private val _iconMode = MutableStateFlow(PureIconMode.OUTLINE)

    // ORDER 09C.2 Part B Section 6/14: built once and reused across combine emissions instead of
    // a fresh Collator.getInstance() on every keystroke/app-list update. Rebuilt only if the
    // device locale actually changes. Safe to share here because Flow.combine invokes this
    // ViewModel's own transform lambda sequentially, never concurrently, even after flowOn moves
    // it to Dispatchers.Default below.
    @Volatile
    private var cachedCollator: Collator? = null

    @Volatile
    private var cachedCollatorLocale: Locale? = null

    private fun collatorForCurrentLocale(): Collator {
        val locale = Locale.getDefault()
        cachedCollator?.let { if (cachedCollatorLocale == locale) return it }
        return Collator.getInstance(locale).apply { strength = Collator.PRIMARY }
            .also { cachedCollator = it; cachedCollatorLocale = locale }
    }

    val uiState: StateFlow<AppDrawerUiState> = combine(
        repository.isLoading,
        _searchQuery,
        repository.apps,
        _iconMode
    ) { loading, query, apps, mode ->
        val trimmedQuery = query.trim()
        val filtered = if (trimmedQuery.isBlank()) {
            apps
        } else {
            // ORDER 07: Share SearchRanker Intelligence v2 (bilingual aliases, typo tolerance)
            SearchRanker.rankApps(apps, trimmedQuery)
        }

        // Section classification: A-Z, Korean Choseong (ㄱ~ㅎ), or #
        val collator = collatorForCurrentLocale()

        val grouped = filtered.groupBy { app ->
            val first = app.label.firstOrNull() ?: '#'
            val upperFirst = first.uppercaseChar()

            when {
                upperFirst in 'A'..'Z' -> upperFirst
                HangulUtils.isHangulSyllable(first) || HangulUtils.isHangulChoseong(first) -> {
                    HangulUtils.getChoseong(first) ?: '#'
                }
                else -> '#'
            }
        }

        val isKoreanLocale = Locale.getDefault().language == "ko"

        val sortedLetters = grouped.keys.sortedWith { c1, c2 ->
            when {
                c1 == c2 -> 0
                c1 == '#' -> 1
                c2 == '#' -> -1
                isKoreanLocale -> {
                    val c1IsKo = HangulUtils.CHOSEONG_LIST.contains(c1)
                    val c2IsKo = HangulUtils.CHOSEONG_LIST.contains(c2)
                    when {
                        c1IsKo && !c2IsKo -> -1
                        !c1IsKo && c2IsKo -> 1
                        else -> c1.compareTo(c2)
                    }
                }
                else -> {
                    val c1IsKo = HangulUtils.CHOSEONG_LIST.contains(c1)
                    val c2IsKo = HangulUtils.CHOSEONG_LIST.contains(c2)
                    when {
                        c1IsKo && !c2IsKo -> 1
                        !c1IsKo && c2IsKo -> -1
                        else -> c1.compareTo(c2)
                    }
                }
            }
        }

        val sections = sortedLetters.map { letter ->
            val sectionApps = grouped[letter] ?: emptyList()
            AppSection(
                letter = letter,
                apps = sectionApps.sortedWith { a, b -> collator.compare(a.label, b.label) }
            )
        }

        val letters = sections.map { it.letter }.toSet()

        // Map letter to flat LazyColumn item index (accounting for 1 section header + N apps)
        val letterToIndex = mutableMapOf<Char, Int>()
        var currentIndex = 0
        sections.forEach { section ->
            letterToIndex[section.letter] = currentIndex
            currentIndex += 1 + section.apps.size
        }

        AppDrawerUiState(
            isLoading = loading,
            searchQuery = query,
            allApps = apps,
            filteredApps = filtered,
            sections = sections,
            availableLetters = letters,
            letterToIndexMap = letterToIndex,
            iconMode = mode
        )
    }
        // ORDER 09C.2 Part B Section 5/14: ranking + grouping + sorting is CPU-bound work over
        // the full app list — without this, it ran on Dispatchers.Main.immediate (viewModelScope's
        // default), blocking the main thread on every keystroke and every app-list change.
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppDrawerUiState()
        )

    fun onSearchQueryChanged(query: String) {
        _searchQuery.update { query }
    }

    fun setIconMode(mode: PureIconMode) {
        _iconMode.update { mode }
    }

    fun triggerReload() {
        repository.triggerReload()
    }
}
