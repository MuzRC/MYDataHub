package com.muzrc.mydatahub.data.weather

import com.muzrc.mydatahub.ui.components.DataFeedStatus

data class WeatherForecastDay(
    val locationId: String,
    val locationName: String,
    val date: String,
    val morningForecast: String,
    val afternoonForecast: String,
    val nightForecast: String,
    val summaryForecast: String,
    val summaryWhen: String,
    val minTemp: Int?,
    val maxTemp: Int?
)

data class WeatherWarningItem(
    val id: String,
    val issuedAt: String,
    val validFrom: String,
    val validTo: String,
    val titleBm: String,
    val titleEn: String,
    val headingBm: String,
    val headingEn: String,
    val textBm: String,
    val textEn: String,
    val instructionBm: String,
    val instructionEn: String,
    val severityLevel: WarningSeverity
)

enum class WarningSeverity {
    ADVISORY,
    MODERATE,
    SEVERE
}

data class EarthquakeItem(
    val id: String,
    val localDateTime: String,
    val utcDateTime: String,
    val location: String,
    val distanceMyDesc: String,
    val lat: Double?,
    val lon: Double?,
    val depthKm: Double?,
    val magnitude: Double,
    val magType: String,
    val distanceFromUserKm: Double?
)

data class WeatherBundle(
    val districtMatchedName: String,
    val forecasts: List<WeatherForecastDay>,
    val warnings: List<WeatherWarningItem>,
    val earthquakes: List<EarthquakeItem>,
    val status: DataFeedStatus
)
