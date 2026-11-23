package com.pure.launcher.ui.home

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.UserManager
import android.text.format.DateFormat
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pure.launcher.data.model.CalendarEvent
import com.pure.launcher.data.model.FavoriteApp
import com.pure.launcher.data.model.HomePageConfiguration
import com.pure.launcher.data.model.InstalledApp
import com.pure.launcher.data.model.PersonalLineAlignment
import com.pure.launcher.data.model.PersonalLineConfig
import com.pure.launcher.data.model.PersonalLinePosition
import com.pure.launcher.data.repository.PureSettingsRepository
import com.pure.launcher.designsystem.PureHomeSize
import com.pure.launcher.designsystem.PureThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

data class HomeUiState(
    val timeText: String = "",
    val dateText: String = "",
    val favoriteApps: List<FavoriteApp> = listOf(
        FavoriteApp.createDefault(0),
        FavoriteApp.createDefault(1),
        FavoriteApp.createDefault(2),
        FavoriteApp.createDefault(3)
    ),
    val personalLine: PersonalLineConfig = PersonalLineConfig(),
    val nextEvent: CalendarEvent? = null,
    val themeMode: PureThemeMode = PureThemeMode.SYSTEM,
    val homeSize: PureHomeSize = PureHomeSize.MEDIUM,
    val pageConfiguration: HomePageConfiguration = HomePageConfiguration.DEFAULT
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = PureSettingsRepository.getInstance(application)
    private val userManager = application.getSystemService(Context.USER_SERVICE) as? UserManager

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val timeBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            Log.d(TAG, "Time broadcast received: ${intent?.action}")
            updateTimeAndDate()
        }
    }

    init {
        updateTimeAndDate()
        registerTimeReceiver()
        observeSettings()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsRepository.themeMode.collect { mode ->
                _uiState.update { it.copy(themeMode = mode) }
            }
        }
        viewModelScope.launch {
            settingsRepository.homeSize.collect { size ->
                _uiState.update { it.copy(homeSize = size) }
            }
        }
        viewModelScope.launch {
            settingsRepository.favorites.collect { favorites ->
                _uiState.update { it.copy(favoriteApps = favorites) }
            }
        }
        viewModelScope.launch {
            settingsRepository.personalLine.collect { lineConfig ->
                _uiState.update { it.copy(personalLine = lineConfig) }
            }
        }
        viewModelScope.launch {
            settingsRepository.pageConfiguration.collect { config ->
                _uiState.update { it.copy(pageConfiguration = config) }
            }
        }
    }

    private fun registerTimeReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_LOCALE_CHANGED)
        }
        try {
            getApplication<Application>().registerReceiver(timeBroadcastReceiver, filter)
            Log.d(TAG, "Time broadcast receiver registered successfully")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to register time broadcast receiver", e)
        }
    }

    fun updateTimeAndDate() {
        try {
            val context = getApplication<Application>()
            val now = LocalDateTime.now()
            val locale = Locale.getDefault()

            // 1. 12/24 hour preference
            val is24Hour = DateFormat.is24HourFormat(context)
            val timePattern = if (is24Hour) "HH:mm" else "h:mm"
            val timeFormatter = DateTimeFormatter.ofPattern(timePattern, locale)
            val timeStr = now.format(timeFormatter)

            // 2. Locale-aware 2-line date format (DayOfWeek \n Month Day)
            val dayOfWeek = now.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
            val monthDayPattern = DateFormat.getBestDateTimePattern(locale, "MMMMd")
            val monthDayFormatter = DateTimeFormatter.ofPattern(monthDayPattern, locale)
            val monthDay = now.format(monthDayFormatter)
            val dateStr = "$dayOfWeek\n$monthDay"

            _uiState.update { current ->
                current.copy(
                    timeText = timeStr,
                    dateText = dateStr
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update time and date", e)
        }
    }

    fun replaceFavorite(slotIndex: Int, app: InstalledApp) {
        viewModelScope.launch {
            val currentList = _uiState.value.favoriteApps
            val currentSlot = currentList.getOrNull(slotIndex) ?: FavoriteApp.createDefault(slotIndex)
            val userSerial = if (app.user != null && userManager != null) {
                try {
                    userManager.getSerialNumberForUser(app.user)
                } catch (e: Exception) {
                    0L
                }
            } else {
                0L
            }

            val updated = currentSlot.copy(
                name = app.label,
                customPackageName = app.packageName,
                customActivityName = app.activityName,
                customUserSerial = userSerial
            )
            settingsRepository.setFavoriteSlot(slotIndex, updated)
        }
    }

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

    override fun onCleared() {
        super.onCleared()
        try {
            getApplication<Application>().unregisterReceiver(timeBroadcastReceiver)
        } catch (ignored: Exception) {}
    }

    companion object {
        private const val TAG = "HomeViewModel"
    }
}
