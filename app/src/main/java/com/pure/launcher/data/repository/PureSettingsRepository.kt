package com.pure.launcher.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pure.launcher.data.model.AmbientLocation
import com.pure.launcher.data.model.AmbientLocationMode
import com.pure.launcher.data.model.AmbientSettings
import com.pure.launcher.data.model.AmbientWeather
import com.pure.launcher.data.model.FavoriteApp
import com.pure.launcher.data.model.HomePageConfiguration
import com.pure.launcher.data.model.PersonalLineAlignment
import com.pure.launcher.data.model.PersonalLineConfig
import com.pure.launcher.data.model.PersonalLinePosition
import com.pure.launcher.data.model.SpaceWidgetPlacement
import com.pure.launcher.designsystem.AmbientSize
import com.pure.launcher.designsystem.PureHomeSize
import com.pure.launcher.designsystem.PureThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "pure_settings")

/**
 * Single source of truth for persistent PURE Launcher settings.
 * Persists:
 * - themeMode (SYSTEM, LIGHT, DARK)
 * - homeSize (SMALL, MEDIUM, LARGE)
 * - 4 Favorite slots (favorite_slot_0..3)
 * - Personal Line (text, position, alignment)
 * - Home Page configuration (ORDER 08: optional left/right SPACE ids around CALM)
 * - SPACE widget placements (ORDER 09A: one widget per SPACE page, keyed by the SPACE's own
 *   stable id, dynamically-named keys — see [widgetPlacementKeyName])
 *
 * ORDER 08 adds two new optional keys (page_left_space_id / page_right_space_id) only.
 * ORDER 09A adds dynamically-named keys prefixed [WIDGET_PLACEMENT_KEY_PREFIX], one per SPACE
 * that has a widget. Existing installs without any of these keys simply read back null/empty ->
 * HomePageConfiguration.DEFAULT / no placements, so upgrading never resets or rewrites
 * theme/homeSize/favorites/personalLine/pages.
 */
class PureSettingsRepository private constructor(context: Context) {

    private val dataStore = context.applicationContext.settingsDataStore

    companion object {
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_HOME_SIZE = stringPreferencesKey("home_size")

        private val KEY_FAVORITE_SLOT_0 = stringPreferencesKey("favorite_slot_0")
        private val KEY_FAVORITE_SLOT_1 = stringPreferencesKey("favorite_slot_1")
        private val KEY_FAVORITE_SLOT_2 = stringPreferencesKey("favorite_slot_2")
        private val KEY_FAVORITE_SLOT_3 = stringPreferencesKey("favorite_slot_3")

        private val KEY_PERSONAL_LINE_TEXT = stringPreferencesKey("personal_line_text")
        private val KEY_PERSONAL_LINE_POSITION = stringPreferencesKey("personal_line_position")
        private val KEY_PERSONAL_LINE_ALIGNMENT = stringPreferencesKey("personal_line_alignment")

        private val KEY_PAGE_LEFT_SPACE_ID = stringPreferencesKey("page_left_space_id")
        private val KEY_PAGE_RIGHT_SPACE_ID = stringPreferencesKey("page_right_space_id")

        // ORDER 09C Part B: CALM Ambient Info (weather/air quality/location).
        private val KEY_AMBIENT_ENABLED = booleanPreferencesKey("ambient_enabled")
        private val KEY_AMBIENT_WEATHER_ENABLED = booleanPreferencesKey("ambient_weather_enabled")
        private val KEY_AMBIENT_AIR_QUALITY_ENABLED = booleanPreferencesKey("ambient_air_quality_enabled")
        private val KEY_AMBIENT_LOCATION_MODE = stringPreferencesKey("ambient_location_mode")
        private val KEY_AMBIENT_MANUAL_LOCATION = stringPreferencesKey("ambient_manual_location")
        private val KEY_AMBIENT_CACHE = stringPreferencesKey("ambient_cache")
        private val KEY_AMBIENT_SIZE = stringPreferencesKey("ambient_size")

        // Legacy (pre-multi-widget) key: one entry per SPACE page, keyed by spacePageId. Kept
        // read-only for migration -- a page's widget(s) are now keyed by appWidgetId instead
        // (WIDGET_PLACEMENT_V2_KEY_PREFIX below), since a page can hold more than one.
        private const val WIDGET_PLACEMENT_KEY_PREFIX = "space_widget_"
        private fun legacyWidgetPlacementKeyName(spacePageId: String) = "$WIDGET_PLACEMENT_KEY_PREFIX$spacePageId"

        // New key: one entry per WIDGET, keyed by its own appWidgetId (globally unique, allocated
        // by AppWidgetHost) rather than by spacePageId -- a page's widget count is no longer
        // structurally capped at one. The v2 prefix is a strict superset of the legacy prefix
        // string, so legacy-key scanning must explicitly exclude v2 keys (see [widgetPlacements]).
        private const val WIDGET_PLACEMENT_V2_KEY_PREFIX = "space_widget_v2_"
        private fun widgetPlacementV2KeyName(appWidgetId: Int) = "$WIDGET_PLACEMENT_V2_KEY_PREFIX$appWidgetId"
        private fun widgetPlacementV2Key(appWidgetId: Int) = stringPreferencesKey(widgetPlacementV2KeyName(appWidgetId))

        @Volatile
        private var INSTANCE: PureSettingsRepository? = null

        fun getInstance(context: Context): PureSettingsRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: PureSettingsRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    /**
     * Observable ThemeMode stream. Defaults to SYSTEM.
     */
    val themeMode: Flow<PureThemeMode> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            PureThemeMode.fromString(preferences[KEY_THEME_MODE])
        }

    /**
     * Observable HomeSize stream. Defaults to MEDIUM (~70% visual scale).
     */
    val homeSize: Flow<PureHomeSize> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            PureHomeSize.fromString(preferences[KEY_HOME_SIZE])
        }

    /**
     * Observable 4 Favorite slots stream.
     */
    val favorites: Flow<List<FavoriteApp>> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            listOf(
                FavoriteApp.deserialize(0, preferences[KEY_FAVORITE_SLOT_0]),
                FavoriteApp.deserialize(1, preferences[KEY_FAVORITE_SLOT_1]),
                FavoriteApp.deserialize(2, preferences[KEY_FAVORITE_SLOT_2]),
                FavoriteApp.deserialize(3, preferences[KEY_FAVORITE_SLOT_3])
            )
        }

    /**
     * Observable Personal Line configuration stream. Defaults to empty/OFF.
     */
    val personalLine: Flow<PersonalLineConfig> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            PersonalLineConfig(
                text = preferences[KEY_PERSONAL_LINE_TEXT] ?: "",
                position = PersonalLinePosition.fromString(preferences[KEY_PERSONAL_LINE_POSITION]),
                alignment = PersonalLineAlignment.fromString(preferences[KEY_PERSONAL_LINE_ALIGNMENT])
            )
        }

    /**
     * Observable Home Page configuration stream. Defaults to CALM only.
     */
    val pageConfiguration: Flow<HomePageConfiguration> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            HomePageConfiguration.fromPersisted(
                rawLeft = preferences[KEY_PAGE_LEFT_SPACE_ID],
                rawRight = preferences[KEY_PAGE_RIGHT_SPACE_ID]
            )
        }

    /**
     * Observable Ambient Info configuration stream (ORDER 09C Part B). Defaults to OFF for
     * every toggle and no manual location — an existing user's CALM layout never changes on
     * upgrade without their explicit action (Section 12).
     */
    val ambientSettings: Flow<AmbientSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            AmbientSettings(
                enabled = preferences[KEY_AMBIENT_ENABLED] ?: false,
                weatherEnabled = preferences[KEY_AMBIENT_WEATHER_ENABLED] ?: true,
                airQualityEnabled = preferences[KEY_AMBIENT_AIR_QUALITY_ENABLED] ?: true,
                locationMode = if (preferences[KEY_AMBIENT_LOCATION_MODE] == AmbientLocationMode.CURRENT.name) {
                    AmbientLocationMode.CURRENT
                } else {
                    AmbientLocationMode.MANUAL
                },
                manualLocation = AmbientLocation.deserialize(preferences[KEY_AMBIENT_MANUAL_LOCATION]),
                size = AmbientSize.fromString(preferences[KEY_AMBIENT_SIZE])
            )
        }

    /** Last successfully fetched Ambient Info reading, if any (Section 25/26 — shown before/
     * instead of blocking on a fresh network fetch). */
    val ambientCache: Flow<AmbientWeather?> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences -> AmbientWeather.deserialize(preferences[KEY_AMBIENT_CACHE]) }

    suspend fun setAmbientEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[KEY_AMBIENT_ENABLED] = enabled }
    }

    suspend fun setAmbientWeatherEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[KEY_AMBIENT_WEATHER_ENABLED] = enabled }
    }

    suspend fun setAmbientAirQualityEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[KEY_AMBIENT_AIR_QUALITY_ENABLED] = enabled }
    }

    suspend fun setAmbientLocationMode(mode: AmbientLocationMode) {
        dataStore.edit { preferences -> preferences[KEY_AMBIENT_LOCATION_MODE] = mode.name }
    }

    suspend fun setAmbientManualLocation(location: AmbientLocation) {
        dataStore.edit { preferences ->
            preferences[KEY_AMBIENT_MANUAL_LOCATION] = AmbientLocation.serialize(location)
            preferences[KEY_AMBIENT_LOCATION_MODE] = AmbientLocationMode.MANUAL.name
        }
    }

    suspend fun setAmbientCache(weather: AmbientWeather) {
        dataStore.edit { preferences -> preferences[KEY_AMBIENT_CACHE] = AmbientWeather.serialize(weather) }
    }

    suspend fun setAmbientSize(size: AmbientSize) {
        dataStore.edit { preferences -> preferences[KEY_AMBIENT_SIZE] = size.name }
    }

    /**
     * All current SPACE widget placements, grouped by spacePageId (a page may hold several).
     * Reads the full [Preferences] map and filters by key-name prefix, since DataStore
     * Preferences has no native "query by prefix" — this is the standard, documented way to
     * enumerate a dynamically-keyed family of entries without introducing a database.
     *
     * Merges two generations of keys: new v2 entries (one per widget, keyed by appWidgetId) plus
     * any not-yet-migrated legacy entries (one per page, keyed by spacePageId, pre-multi-widget).
     * A legacy entry is skipped if a v2 entry for the same widget id already exists, so a widget
     * that has been touched since (moved/resized) is never read twice. Legacy keys are never
     * deleted here — the next write for that widget (e.g. a drag) naturally supersedes it by
     * writing the same appWidgetId under the v2 prefix.
     */
    val widgetPlacements: Flow<Map<String, List<SpaceWidgetPlacement>>> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val v2 = preferences.asMap().entries.mapNotNull { (key, value) ->
                val name = key.name
                if (!name.startsWith(WIDGET_PLACEMENT_V2_KEY_PREFIX)) return@mapNotNull null
                val appWidgetId = name.removePrefix(WIDGET_PLACEMENT_V2_KEY_PREFIX).toIntOrNull() ?: return@mapNotNull null
                val raw = value as? String ?: return@mapNotNull null
                // The v2 payload doesn't repeat the spacePageId in the key, but it's the first
                // thing deserialize() needs to stamp onto the result -- extract it from the
                // legacy-compatible deserializer by passing a placeholder and trusting the raw
                // value's own embedded fields is not possible (spacePageId isn't in the string),
                // so v2 entries store spacePageId as an extra leading segment instead.
                SpaceWidgetPlacement.deserializeV2(raw)?.takeIf { it.appWidgetId == appWidgetId }
            }
            val v2Ids = v2.map { it.appWidgetId }.toSet()

            val legacy = preferences.asMap().entries.mapNotNull { (key, value) ->
                val name = key.name
                if (!name.startsWith(WIDGET_PLACEMENT_KEY_PREFIX) || name.startsWith(WIDGET_PLACEMENT_V2_KEY_PREFIX)) {
                    return@mapNotNull null
                }
                val spacePageId = name.removePrefix(WIDGET_PLACEMENT_KEY_PREFIX)
                val raw = value as? String ?: return@mapNotNull null
                SpaceWidgetPlacement.deserialize(spacePageId, raw)
            }.filterNot { it.appWidgetId in v2Ids }

            (v2 + legacy).groupBy { it.spacePageId }
        }

    suspend fun setWidgetPlacement(placement: SpaceWidgetPlacement) {
        dataStore.edit { preferences ->
            preferences[widgetPlacementV2Key(placement.appWidgetId)] = SpaceWidgetPlacement.serializeV2(placement)
        }
    }

    suspend fun removeWidgetPlacement(appWidgetId: Int) {
        dataStore.edit { preferences ->
            preferences.remove(widgetPlacementV2Key(appWidgetId))
        }
    }

    suspend fun setThemeMode(mode: PureThemeMode) {
        dataStore.edit { preferences ->
            preferences[KEY_THEME_MODE] = mode.name
        }
    }

    suspend fun setHomeSize(size: PureHomeSize) {
        dataStore.edit { preferences ->
            preferences[KEY_HOME_SIZE] = size.name
        }
    }

    suspend fun setFavoriteSlot(slotIndex: Int, app: FavoriteApp) {
        dataStore.edit { preferences ->
            val key = when (slotIndex) {
                0 -> KEY_FAVORITE_SLOT_0
                1 -> KEY_FAVORITE_SLOT_1
                2 -> KEY_FAVORITE_SLOT_2
                3 -> KEY_FAVORITE_SLOT_3
                else -> return@edit
            }
            preferences[key] = FavoriteApp.serialize(app)
        }
    }

    suspend fun setPersonalLineText(rawText: String) {
        val sanitized = if (rawText.length > PersonalLineConfig.MAX_LENGTH) {
            rawText.substring(0, PersonalLineConfig.MAX_LENGTH)
        } else {
            rawText
        }
        dataStore.edit { preferences ->
            preferences[KEY_PERSONAL_LINE_TEXT] = sanitized
        }
    }

    suspend fun setPersonalLinePosition(position: PersonalLinePosition) {
        dataStore.edit { preferences ->
            preferences[KEY_PERSONAL_LINE_POSITION] = position.name
        }
    }

    suspend fun setPersonalLineAlignment(alignment: PersonalLineAlignment) {
        dataStore.edit { preferences ->
            preferences[KEY_PERSONAL_LINE_ALIGNMENT] = alignment.name
        }
    }

    /**
     * Adds a new SPACE page (right slot first, then left). Read-modify-write happens inside a
     * single [DataStore.edit] transaction to avoid a race with a concurrent call. Returns the
     * resulting configuration, or null if the maximum page count was already reached.
     */
    suspend fun addSpacePage(): HomePageConfiguration? {
        var result: HomePageConfiguration? = null
        dataStore.edit { preferences ->
            val current = HomePageConfiguration.fromPersisted(
                rawLeft = preferences[KEY_PAGE_LEFT_SPACE_ID],
                rawRight = preferences[KEY_PAGE_RIGHT_SPACE_ID]
            )
            if (!current.canAddPage()) {
                result = null
                return@edit
            }
            val updated = current.addSpace(HomePageConfiguration.newSpaceId())
            writePageConfiguration(preferences, updated)
            result = updated
        }
        return result
    }

    /**
     * Removes a SPACE page by its stable id. CALM cannot be removed through this path
     * (see [HomePageConfiguration.removePage]).
     */
    suspend fun removeSpacePage(id: String) {
        dataStore.edit { preferences ->
            val current = HomePageConfiguration.fromPersisted(
                rawLeft = preferences[KEY_PAGE_LEFT_SPACE_ID],
                rawRight = preferences[KEY_PAGE_RIGHT_SPACE_ID]
            )
            writePageConfiguration(preferences, current.removeSpace(id))
        }
    }

    private fun writePageConfiguration(
        preferences: androidx.datastore.preferences.core.MutablePreferences,
        config: HomePageConfiguration
    ) {
        if (config.leftSpaceId != null) {
            preferences[KEY_PAGE_LEFT_SPACE_ID] = config.leftSpaceId
        } else {
            preferences.remove(KEY_PAGE_LEFT_SPACE_ID)
        }
        if (config.rightSpaceId != null) {
            preferences[KEY_PAGE_RIGHT_SPACE_ID] = config.rightSpaceId
        } else {
            preferences.remove(KEY_PAGE_RIGHT_SPACE_ID)
        }
    }
}
