package com.pure.launcher.weather

import com.pure.launcher.data.model.WeatherCondition
import com.pure.launcher.data.weather.WeatherConditionMapper
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Direct production test of WeatherConditionMapper (ORDER 09C Section 34 item T-adjacent).
 */
class WeatherConditionMapperTest {

    @Test
    fun testKnownWmoCodesMapCorrectly() {
        assertEquals(WeatherCondition.CLEAR, WeatherConditionMapper.fromWmoCode(0))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherConditionMapper.fromWmoCode(2))
        assertEquals(WeatherCondition.CLOUDY, WeatherConditionMapper.fromWmoCode(3))
        assertEquals(WeatherCondition.FOG, WeatherConditionMapper.fromWmoCode(45))
        assertEquals(WeatherCondition.DRIZZLE, WeatherConditionMapper.fromWmoCode(51))
        assertEquals(WeatherCondition.RAIN, WeatherConditionMapper.fromWmoCode(63))
        assertEquals(WeatherCondition.RAIN, WeatherConditionMapper.fromWmoCode(80))
        assertEquals(WeatherCondition.SNOW, WeatherConditionMapper.fromWmoCode(71))
        assertEquals(WeatherCondition.THUNDERSTORM, WeatherConditionMapper.fromWmoCode(95))
    }

    // T. malformed/unrecognized provider data fails safely rather than throwing or guessing.
    @Test
    fun testUnknownCodeFallsBackSafely() {
        assertEquals(WeatherCondition.UNKNOWN, WeatherConditionMapper.fromWmoCode(-1))
        assertEquals(WeatherCondition.UNKNOWN, WeatherConditionMapper.fromWmoCode(9999))
    }
}
