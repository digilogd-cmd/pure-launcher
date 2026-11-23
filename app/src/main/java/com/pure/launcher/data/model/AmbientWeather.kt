package com.pure.launcher.data.model

import com.pure.launcher.designsystem.AmbientSize

/**
 * CALM Ambient Info domain model (ORDER 09C Part B).
 *
 * This is the boundary between the real weather/air-quality provider and CALM's UI — the UI
 * consumes [AmbientWeather], never raw provider JSON (ORDER 09C Section 23).
 */

/** How the user chose their Ambient Info location. */
enum class AmbientLocationMode {
    CURRENT,
    MANUAL
}

/**
 * Ambient Info's persisted configuration (ORDER 09C Section 31/32). [manualLocation] can be
 * non-null even while [locationMode] is CURRENT — it is simply not the active source in that
 * case, and is kept so switching back to Manual does not lose the user's previous choice.
 */
data class AmbientSettings(
    val enabled: Boolean = false,
    val weatherEnabled: Boolean = true,
    val airQualityEnabled: Boolean = true,
    val locationMode: AmbientLocationMode = AmbientLocationMode.MANUAL,
    val manualLocation: AmbientLocation? = null,
    // ORDER 09C.2 Part A: preset Ambient Info text size, independent of clock/date Home Size.
    val size: AmbientSize = AmbientSize.DEFAULT
)

/**
 * A resolved, storable location — coordinates for the weather lookup plus a human-readable name
 * for display. Stable enough to persist and re-use across app restarts (Section 19 — "store a
 * stable location representation ... not merely a fragile display string").
 */
data class AmbientLocation(
    val displayName: String,
    val latitude: Double,
    val longitude: Double
) {
    companion object {
        /** Format: "<latitude>|<longitude>|<displayName>". Mirrors the plain pipe-delimited
         * convention already used by [SpaceWidgetPlacement]/[FavoriteApp] elsewhere in this
         * codebase, rather than introducing a JSON/serialization library for one small model. */
        fun serialize(location: AmbientLocation): String {
            val safeName = location.displayName.replace("|", " ")
            return "${location.latitude}|${location.longitude}|$safeName"
        }

        fun deserialize(raw: String?): AmbientLocation? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split("|", limit = 3)
            if (parts.size != 3) return null
            val lat = parts[0].toDoubleOrNull() ?: return null
            val lon = parts[1].toDoubleOrNull() ?: return null
            val name = parts[2].trim()
            if (name.isBlank()) return null
            return AmbientLocation(name, lat, lon)
        }
    }
}

/** Coarse weather condition bucket, mapped from the provider's own coded condition. */
enum class WeatherCondition {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    SNOW,
    THUNDERSTORM,
    UNKNOWN
}

/** Korean Ministry of Environment (AirKorea) 4-level grading — see AirQualityClassifier. */
enum class AirQualityLevel {
    GOOD,
    MODERATE,
    BAD,
    VERY_BAD
}

/**
 * A single resolved Ambient Info reading, ready for CALM to render directly.
 *
 * [pm10]/[pm25] are nullable: air quality may be unavailable for a given location/provider even
 * when weather succeeded, and the UI must degrade gracefully rather than treat this as a total
 * failure (Section 25).
 */
data class AmbientWeather(
    val location: AmbientLocation,
    val temperatureCelsius: Int,
    val condition: WeatherCondition,
    val pm10: Int?,
    val pm25: Int?,
    val observedAtMillis: Long
) {
    companion object {
        private const val NULL_TOKEN = "-"

        /** Format: "<lat>|<lon>|<displayName>|<tempC>|<condition>|<pm10|->|<pm25|->|<observedAt>" */
        fun serialize(weather: AmbientWeather): String {
            val safeName = weather.location.displayName.replace("|", " ")
            return listOf(
                weather.location.latitude.toString(),
                weather.location.longitude.toString(),
                safeName,
                weather.temperatureCelsius.toString(),
                weather.condition.name,
                weather.pm10?.toString() ?: NULL_TOKEN,
                weather.pm25?.toString() ?: NULL_TOKEN,
                weather.observedAtMillis.toString()
            ).joinToString("|")
        }

        /** Defensive against corruption: any malformed data returns null (safe "no cache"). */
        fun deserialize(raw: String?): AmbientWeather? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split("|")
            if (parts.size != 8) return null
            val lat = parts[0].toDoubleOrNull() ?: return null
            val lon = parts[1].toDoubleOrNull() ?: return null
            val name = parts[2].trim().ifBlank { return null }
            val temp = parts[3].toIntOrNull() ?: return null
            val condition = WeatherCondition.entries.find { it.name == parts[4] } ?: WeatherCondition.UNKNOWN
            val pm10 = if (parts[5] == NULL_TOKEN) null else parts[5].toIntOrNull()
            val pm25 = if (parts[6] == NULL_TOKEN) null else parts[6].toIntOrNull()
            val observedAt = parts[7].toLongOrNull() ?: return null

            return AmbientWeather(
                location = AmbientLocation(name, lat, lon),
                temperatureCelsius = temp,
                condition = condition,
                pm10 = pm10,
                pm25 = pm25,
                observedAtMillis = observedAt
            )
        }
    }
}
