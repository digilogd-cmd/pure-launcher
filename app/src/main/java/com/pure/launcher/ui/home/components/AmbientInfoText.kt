package com.pure.launcher.ui.home.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.pure.launcher.data.model.AirQualityLevel
import com.pure.launcher.data.model.AmbientWeather
import com.pure.launcher.data.model.WeatherCondition
import com.pure.launcher.data.weather.AirQualityClassifier
import com.pure.launcher.designsystem.AmbientSize
import com.pure.launcher.designsystem.PureAmbientSizes
import com.pure.launcher.designsystem.PureTheme

/**
 * CALM Ambient Info presentation (ORDER 09C Section 13/14/16).
 *
 * Deliberately typography-only: no cards, no colored backgrounds, no weather icons, no AQI
 * color badges (Section 13/16/27 — "text label is required", color is never the sole meaning
 * carrier, since PURE has no icon set for this and adding provider-branded or colorful icons
 * would break PURE's monochrome visual language). Uses PURE's existing type scale one step
 * quieter than the clock so it can never visually compete with it (Section 15) — [PureTypography.body]
 * for the primary line ([PureTypography.title] is reserved for the clock), [PureTypography.caption]
 * for the secondary air-quality line, and [PureTypography.micro] for the smallest, quietest
 * location line.
 */
@Composable
fun AmbientInfoText(
    weather: AmbientWeather,
    weatherEnabled: Boolean,
    airQualityEnabled: Boolean,
    size: AmbientSize = AmbientSize.DEFAULT,
    modifier: Modifier = Modifier
) {
    if (!weatherEnabled && !airQualityEnabled) return

    val airQualityLine = if (airQualityEnabled) airQualityLine(weather) else null
    if (!weatherEnabled && airQualityLine == null) return

    // ORDER 09C.2 Part A: preset typography scale + vertical density, never raw bitmap/transform
    // scaling. Section 3's "always subordinate to clock/date" rule is enforced by the token
    // values themselves (see PureAmbientSizes) rather than by convention here.
    val tokens = PureAmbientSizes.tokensFor(size)

    Column(modifier = modifier) {
        Text(
            text = weather.location.displayName,
            style = PureTheme.typography.micro.copy(
                fontSize = tokens.locationFontSize,
                lineHeight = tokens.locationLineHeight
            ),
            color = PureTheme.colors.textTertiary
        )

        if (weatherEnabled) {
            Spacer(modifier = Modifier.height(tokens.lineSpacing))
            Text(
                text = "${weather.temperatureCelsius}°  ${weather.condition.label()}",
                style = PureTheme.typography.body.copy(
                    fontSize = tokens.weatherFontSize,
                    lineHeight = tokens.weatherLineHeight
                ),
                color = PureTheme.colors.textSecondary
            )
        }

        if (airQualityLine != null) {
            Spacer(modifier = Modifier.height(tokens.lineSpacing))
            Text(
                text = airQualityLine,
                style = PureTheme.typography.caption.copy(
                    fontSize = tokens.airQualityFontSize,
                    lineHeight = tokens.airQualityLineHeight
                ),
                color = PureTheme.colors.textTertiary
            )
        }
    }
}

private fun airQualityLine(weather: AmbientWeather): String? {
    val parts = buildList {
        weather.pm10?.let { add("Fine dust ${AirQualityClassifier.classifyPm10(it).label()}") }
        weather.pm25?.let { add("PM2.5 ${AirQualityClassifier.classifyPm25(it).label()}") }
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

private fun WeatherCondition.label(): String = when (this) {
    WeatherCondition.CLEAR -> "Clear"
    WeatherCondition.PARTLY_CLOUDY -> "Partly cloudy"
    WeatherCondition.CLOUDY -> "Cloudy"
    WeatherCondition.FOG -> "Fog"
    WeatherCondition.DRIZZLE -> "Drizzle"
    WeatherCondition.RAIN -> "Rain"
    WeatherCondition.SNOW -> "Snow"
    WeatherCondition.THUNDERSTORM -> "Thunderstorm"
    WeatherCondition.UNKNOWN -> "—"
}

private fun AirQualityLevel.label(): String = when (this) {
    AirQualityLevel.GOOD -> "Good"
    AirQualityLevel.MODERATE -> "Moderate"
    AirQualityLevel.BAD -> "Bad"
    AirQualityLevel.VERY_BAD -> "Very bad"
}
