package com.pure.launcher.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pure.launcher.data.model.FavoriteApp
import com.pure.launcher.data.model.HomePageConfiguration
import com.pure.launcher.data.model.PersonalLineAlignment
import com.pure.launcher.data.model.PersonalLineConfig
import com.pure.launcher.data.model.PersonalLinePosition
import com.pure.launcher.data.repository.PureSettingsRepository
import com.pure.launcher.designsystem.PureHomeSize
import com.pure.launcher.designsystem.PureThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val themeMode: PureThemeMode = PureThemeMode.SYSTEM,
    val homeSize: PureHomeSize = PureHomeSize.MEDIUM,
    val personalLine: PersonalLineConfig = PersonalLineConfig(),
    val favorites: List<FavoriteApp> = emptyList(),
    val pageConfiguration: HomePageConfiguration = HomePageConfiguration.DEFAULT
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = PureSettingsRepository.getInstance(application)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.themeMode,
        settingsRepository.homeSize,
        settingsRepository.personalLine,
        settingsRepository.favorites,
        settingsRepository.pageConfiguration
    ) { theme, size, line, favs, pages ->
        SettingsUiState(
            themeMode = theme,
            homeSize = size,
            personalLine = line,
            favorites = favs,
            pageConfiguration = pages
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState()
    )

    fun setThemeMode(mode: PureThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    fun setHomeSize(size: PureHomeSize) {
        viewModelScope.launch {
            settingsRepository.setHomeSize(size)
        }
    }

    fun setPersonalLineText(text: String) {
        viewModelScope.launch {
            settingsRepository.setPersonalLineText(text)
        }
    }

    fun setPersonalLinePosition(position: PersonalLinePosition) {
        viewModelScope.launch {
            settingsRepository.setPersonalLinePosition(position)
        }
    }

    fun setPersonalLineAlignment(alignment: PersonalLineAlignment) {
        viewModelScope.launch {
            settingsRepository.setPersonalLineAlignment(alignment)
        }
    }

    fun addSpacePage() {
        viewModelScope.launch {
            settingsRepository.addSpacePage()
        }
    }

    fun removeSpacePage(id: String) {
        viewModelScope.launch {
            settingsRepository.removeSpacePage(id)
        }
    }
}
