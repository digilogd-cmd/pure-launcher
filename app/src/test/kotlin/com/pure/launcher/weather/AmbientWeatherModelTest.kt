package com.pure.launcher.weather

import com.pure.launcher.data.model.AmbientLocation
import com.pure.launcher.data.model.AmbientWeather
import com.pure.launcher.data.model.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Direct production test of AmbientLocation/AmbientWeather serialization (ORDER 09C Section 34
 * items L/T).
 */
class AmbientWeatherModelTest {

    // L. manual location persists
    @Test
    fun testAmbientLocationRoundTrip() {
        val location = AmbientLocation("Hannam-dong, Seoul", 37.5326, 127.0004)
        val serialized = AmbientLocation.serialize(location)
        assertEquals(location, AmbientLocation.deserialize(serialized))
    }

    @Test
    fun testAmbientLocationDeserializeHandlesMalformedDataSafely() {
        assertNull(AmbientLocation.deserialize(null))
        assertNull(AmbientLocation.deserialize(""))
        assertNull(AmbientLocation.deserialize("not-enough-parts"))
        assertNull(AmbientLocation.deserialize("abc|127.0|Seoul")) // non-numeric lat
        assertNull(AmbientLocation.deserialize("37.5|abc|Seoul")) // non-numeric lon
        assertNull(AmbientLocation.deserialize("37.5|127.0|")) // blank name
    }

    @Test
    fun testAmbientWeatherRoundTripWithAirQuality() {
        val weather = AmbientWeather(
            location = AmbientLocation("Seoul", 37.5, 127.0),
            temperatureCelsius = 18,
            condition = WeatherCondition.CLEAR,
            pm10 = 25,
            pm25 = 12,
            observedAtMillis = 1_700_000_000_000L
        )
        val serialized = AmbientWeather.serialize(weather)
        assertEquals(weather, AmbientWeather.deserialize(serialized))
    }

    // U/V: weather present but air quality fields absent (either or both off/unavailable).
    @Test
    fun testAmbientWeatherRoundTripWithoutAirQuality() {
        val weather = AmbientWeather(
            location = AmbientLocation("Busan", 35.1, 129.0),
            temperatureCelsius = 22,
            condition = WeatherCondition.RAIN,
            pm10 = null,
            pm25 = null,
            observedAtMillis = 1_700_000_000_000L
        )
        val serialized = AmbientWeather.serialize(weather)
        val restored = AmbientWeather.deserialize(serialized)
        assertEquals(weather, restored)
        assertNull(restored?.pm10)
        assertNull(restored?.pm25)
    }

    // T. malformed provider/cache data fails safely
    @Test
    fun testAmbientWeatherDeserializeHandlesMalformedDataSafely() {
        assertNull(AmbientWeather.deserialize(null))
        assertNull(AmbientWeather.deserialize(""))
        assertNull(AmbientWeather.deserialize("not|enough|parts"))
        assertNull(AmbientWeather.deserialize("abc|127.0|Seoul|18|CLEAR|-|-|1700000000000")) // non-numeric lat
        assertNull(AmbientWeather.deserialize("37.5|127.0|Seoul|abc|CLEAR|-|-|1700000000000")) // non-numeric temp
        assertNull(AmbientWeather.deserialize("37.5|127.0||18|CLEAR|-|-|1700000000000")) // blank name
    }

    @Test
    fun testAmbientWeatherUnknownConditionFallsBackSafely() {
        val restored = AmbientWeather.deserialize("37.5|127.0|Seoul|18|NOT_A_REAL_CONDITION|-|-|1700000000000")
        assertEquals(WeatherCondition.UNKNOWN, restored?.condition)
    }
}
