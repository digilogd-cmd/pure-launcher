package com.pure.launcher.weather

import com.pure.launcher.data.model.AirQualityLevel
import com.pure.launcher.data.weather.AirQualityClassifier
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Direct production test of AirQualityClassifier (ORDER 09C Section 34 items R/S).
 */
class AirQualityClassifierTest {

    // R. PM10 classification mapping
    @Test
    fun testPm10Classification() {
        assertEquals(AirQualityLevel.GOOD, AirQualityClassifier.classifyPm10(0))
        assertEquals(AirQualityLevel.GOOD, AirQualityClassifier.classifyPm10(30))
        assertEquals(AirQualityLevel.MODERATE, AirQualityClassifier.classifyPm10(31))
        assertEquals(AirQualityLevel.MODERATE, AirQualityClassifier.classifyPm10(80))
        assertEquals(AirQualityLevel.BAD, AirQualityClassifier.classifyPm10(81))
        assertEquals(AirQualityLevel.BAD, AirQualityClassifier.classifyPm10(150))
        assertEquals(AirQualityLevel.VERY_BAD, AirQualityClassifier.classifyPm10(151))
        assertEquals(AirQualityLevel.VERY_BAD, AirQualityClassifier.classifyPm10(500))
    }

    // S. PM2.5 classification mapping
    @Test
    fun testPm25Classification() {
        assertEquals(AirQualityLevel.GOOD, AirQualityClassifier.classifyPm25(0))
        assertEquals(AirQualityLevel.GOOD, AirQualityClassifier.classifyPm25(15))
        assertEquals(AirQualityLevel.MODERATE, AirQualityClassifier.classifyPm25(16))
        assertEquals(AirQualityLevel.MODERATE, AirQualityClassifier.classifyPm25(35))
        assertEquals(AirQualityLevel.BAD, AirQualityClassifier.classifyPm25(36))
        assertEquals(AirQualityLevel.BAD, AirQualityClassifier.classifyPm25(75))
        assertEquals(AirQualityLevel.VERY_BAD, AirQualityClassifier.classifyPm25(76))
    }
}
