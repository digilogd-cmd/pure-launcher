package com.pure.launcher.data.weather

import com.pure.launcher.data.model.AirQualityLevel

/**
 * PM10/PM2.5 classification (ORDER 09C Section 27).
 *
 * Thresholds are the Republic of Korea Ministry of Environment (환경부) / AirKorea 24-hour
 * average grading criteria (µg/m³) — a published, documented public standard, not invented for
 * this app:
 *
 * PM10  (미세먼지):  Good 0–30 · Moderate 31–80 · Bad 81–150 · Very bad 151+
 * PM2.5 (초미세먼지): Good 0–15 · Moderate 16–35 · Bad 36–75  · Very bad 76+
 *
 * Values from providers using a different global air-quality index will not be perfectly
 * apples-to-apples with locally-measured Korean readings, but these breakpoints are also the
 * same ones most commonly cited internationally for "healthy/moderate/unhealthy" PM bands, so
 * they remain a reasonable single standard for a single-app, non-regulatory display.
 */
object AirQualityClassifier {

    fun classifyPm10(value: Int): AirQualityLevel = when {
        value <= 30 -> AirQualityLevel.GOOD
        value <= 80 -> AirQualityLevel.MODERATE
        value <= 150 -> AirQualityLevel.BAD
        else -> AirQualityLevel.VERY_BAD
    }

    fun classifyPm25(value: Int): AirQualityLevel = when {
        value <= 15 -> AirQualityLevel.GOOD
        value <= 35 -> AirQualityLevel.MODERATE
        value <= 75 -> AirQualityLevel.BAD
        else -> AirQualityLevel.VERY_BAD
    }
}
