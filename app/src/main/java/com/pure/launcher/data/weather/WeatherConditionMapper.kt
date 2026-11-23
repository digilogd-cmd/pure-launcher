package com.pure.launcher.data.weather

import com.pure.launcher.data.model.WeatherCondition

/**
 * Maps a WMO (World Meteorological Organization) weather interpretation code to PURE's coarse
 * [WeatherCondition] bucket (ORDER 09C Section 21/23). WMO codes are the documented, standard
 * coding scheme used by Open-Meteo's `weather_code` field — not an invented classification.
 */
object WeatherConditionMapper {

    fun fromWmoCode(code: Int): WeatherCondition = when (code) {
        0 -> WeatherCondition.CLEAR
        1 -> WeatherCondition.CLEAR
        2 -> WeatherCondition.PARTLY_CLOUDY
        3 -> WeatherCondition.CLOUDY
        45, 48 -> WeatherCondition.FOG
        51, 53, 55, 56, 57 -> WeatherCondition.DRIZZLE
        61, 63, 65, 66, 67, 80, 81, 82 -> WeatherCondition.RAIN
        71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW
        95, 96, 99 -> WeatherCondition.THUNDERSTORM
        else -> WeatherCondition.UNKNOWN
    }
}
