package com.muzrc.mydatahub.data.weather

import com.muzrc.mydatahub.core.location.MalaysiaLocations
import com.muzrc.mydatahub.core.nativebridge.RustCore
import com.muzrc.mydatahub.core.network.ApiFetchResult
import com.muzrc.mydatahub.core.network.DataGovApiClient
import com.muzrc.mydatahub.ui.components.DataFeedStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import java.net.URLEncoder

class WeatherRepository(
    private val apiClient: DataGovApiClient
) {

    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val BUCKET_WEATHER = "weather"
        private const val TTL_FORECAST_MS = 60L * 60L * 1000L   // 1 hour
        private const val TTL_WARNING_MS = 15L * 60L * 1000L    // 15 minutes
        private const val TTL_EARTHQUAKE_MS = 15L * 60L * 1000L // 15 minutes
    }

    suspend fun loadWeatherBundle(
        state: String,
        district: String,
        forceRefresh: Boolean = false
    ): WeatherBundle = withContext(Dispatchers.IO) {
        val userLoc = MalaysiaLocations.find(state, district)

        // 1. Forecast for user's selected district (fallback to state if district yields no rows)
        val encodedDistrict = URLEncoder.encode(district, "UTF-8")
        val forecastRes = apiClient.getJson(
            endpointPathAndQuery = "/weather/forecast?contains=$encodedDistrict@location__location_name&limit=28",
            bucket = BUCKET_WEATHER,
            cacheKey = "weather_forecast_${district.lowercase()}",
            ttlMs = TTL_FORECAST_MS,
            forceRefresh = forceRefresh
        )

        var forecasts = parseForecasts(extractPayload(forecastRes), preferredName = district)
        var effectiveStatus = toStatus(forecastRes)

        if (forecasts.isEmpty() && forecastRes !is ApiFetchResult.Error) {
            val encodedState = URLEncoder.encode(state.replace("W.P. ", ""), "UTF-8")
            val fallbackRes = apiClient.getJson(
                endpointPathAndQuery = "/weather/forecast?contains=$encodedState@location__location_name&limit=28",
                bucket = BUCKET_WEATHER,
                cacheKey = "weather_forecast_state_${state.lowercase()}",
                ttlMs = TTL_FORECAST_MS,
                forceRefresh = forceRefresh
            )
            forecasts = parseForecasts(extractPayload(fallbackRes), preferredName = state)
            effectiveStatus = toStatus(fallbackRes)
        }

        // 2. Active Weather Warnings
        val warningRes = apiClient.getJson(
            endpointPathAndQuery = "/weather/warning?limit=25",
            bucket = BUCKET_WEATHER,
            cacheKey = "weather_warnings_all",
            ttlMs = TTL_WARNING_MS,
            forceRefresh = forceRefresh
        )
        val warnings = parseWarnings(extractPayload(warningRes))

        // 3. Recent Earthquakes + Rust JNI Haversine distance from selected district
        val quakeRes = apiClient.getJson(
            endpointPathAndQuery = "/weather/warning/earthquake?limit=30",
            bucket = BUCKET_WEATHER,
            cacheKey = "weather_earthquakes_all",
            ttlMs = TTL_EARTHQUAKE_MS,
            forceRefresh = forceRefresh
        )
        val earthquakes = parseEarthquakes(
            payload = extractPayload(quakeRes),
            userLat = userLoc.lat,
            userLon = userLoc.lon
        )

        // If forecast failed due to rate-limit but warnings or quakes succeeded, keep best informative status
        if (effectiveStatus is DataFeedStatus.Error && (warnings.isNotEmpty() || earthquakes.isNotEmpty())) {
            effectiveStatus = toStatus(quakeRes)
        }

        val matchedName = forecasts.firstOrNull()?.locationName?.ifBlank { district } ?: district

        WeatherBundle(
            districtMatchedName = matchedName,
            forecasts = forecasts,
            warnings = warnings,
            earthquakes = earthquakes,
            status = effectiveStatus
        )
    }

    /**
     * Quick forecast-only search used when user types another town/district in the Weather screen.
     */
    suspend fun searchForecastByLocationName(
        locationQuery: String,
        forceRefresh: Boolean = false
    ): Pair<List<WeatherForecastDay>, DataFeedStatus> = withContext(Dispatchers.IO) {
        val clean = locationQuery.trim()
        if (clean.isBlank()) return@withContext emptyList<WeatherForecastDay>() to DataFeedStatus.Error("")
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val res = apiClient.getJson(
            endpointPathAndQuery = "/weather/forecast?contains=$encoded@location__location_name&limit=28",
            bucket = BUCKET_WEATHER,
            cacheKey = "weather_forecast_${clean.lowercase()}",
            ttlMs = TTL_FORECAST_MS,
            forceRefresh = forceRefresh
        )
        val items = parseForecasts(extractPayload(res), preferredName = clean)
        items to toStatus(res)
    }

    private fun extractPayload(res: ApiFetchResult): String? = when (res) {
        is ApiFetchResult.Fresh -> res.payload
        is ApiFetchResult.FromCache -> res.payload
        is ApiFetchResult.Error -> null
    }

    private fun toStatus(res: ApiFetchResult): DataFeedStatus = when (res) {
        is ApiFetchResult.Fresh -> DataFeedStatus.Fresh(
            DataGovApiClient.formatTimestamp(res.fetchedAtEpochMs)
        )
        is ApiFetchResult.FromCache -> DataFeedStatus.Cached(
            updatedLabel = DataGovApiClient.formatTimestamp(res.savedAtEpochMs),
            rateLimited = res.rateLimited
        )
        is ApiFetchResult.Error -> DataFeedStatus.Error(res.message)
    }

    private fun parseForecasts(payload: String?, preferredName: String): List<WeatherForecastDay> {
        if (payload.isNullOrBlank()) return emptyList()
        val array = parseJsonArray(payload) ?: return emptyList()

        val all = array.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val locObj = obj["location"] as? JsonObject
            val locId = locObj?.str("location_id") ?: obj.str("location_id")
            val locName = locObj?.str("location_name")
                ?: obj.str("location_name")
                ?: preferredName
            val date = obj.str("date")
            if (date.isBlank()) return@mapNotNull null

            WeatherForecastDay(
                locationId = locId,
                locationName = locName,
                date = date,
                morningForecast = obj.str("morning_forecast").ifBlank { "-" },
                afternoonForecast = obj.str("afternoon_forecast").ifBlank { "-" },
                nightForecast = obj.str("night_forecast").ifBlank { "-" },
                summaryForecast = obj.str("summary_forecast").ifBlank { "-" },
                summaryWhen = obj.str("summary_when"),
                minTemp = obj.intVal("min_temp"),
                maxTemp = obj.intVal("max_temp")
            )
        }

        if (all.isEmpty()) return emptyList()

        // Group by locationId/locationName and pick the best matching location (prefer District Ds* over State St*)
        val grouped = all.groupBy { it.locationId.ifBlank { it.locationName } }
        val chosen = grouped.values
            .sortedWith(
                compareByDescending<List<WeatherForecastDay>> { list ->
                    list.firstOrNull()?.locationName.equals(preferredName, ignoreCase = true)
                }.thenByDescending { list ->
                    list.firstOrNull()?.locationId?.startsWith("Ds", ignoreCase = true) == true ||
                        list.firstOrNull()?.locationId?.startsWith("Tn", ignoreCase = true) == true
                }.thenByDescending { it.size }
            )
            .firstOrNull()
            .orEmpty()

        return chosen
            .distinctBy { it.date }
            .sortedBy { it.date }
    }

    private fun parseWarnings(payload: String?): List<WeatherWarningItem> {
        if (payload.isNullOrBlank()) return emptyList()
        val array = parseJsonArray(payload) ?: return emptyList()

        return array.mapIndexedNotNull { index, el ->
            val obj = el as? JsonObject ?: return@mapIndexedNotNull null
            val issueObj = obj["warning_issue"] as? JsonObject

            val titleBm = issueObj?.str("title_bm")?.ifBlank { null }
                ?: obj.str("heading_bm").ifBlank { "Amaran Cuaca" }
            val titleEn = issueObj?.str("title_en")?.ifBlank { null }
                ?: obj.str("heading_en").ifBlank { "Weather Warning" }
            val headingBm = obj.str("heading_bm").ifBlank { titleBm }
            val headingEn = obj.str("heading_en").ifBlank { titleEn }
            val textBm = obj.str("text_bm")
            val textEn = obj.str("text_en")

            if (textBm.isBlank() && textEn.isBlank() && headingBm.isBlank()) return@mapIndexedNotNull null

            val combined = "$titleBm $titleEn $headingBm $headingEn".lowercase()
            val severity = when {
                combined.contains("bahaya") || combined.contains("danger") ||
                    combined.contains("merah") || combined.contains("red") ||
                    combined.contains("buruk") || combined.contains("severe") -> WarningSeverity.SEVERE
                combined.contains("ribut") || combined.contains("thunderstorm") ||
                    combined.contains("angin kencang") || combined.contains("strong wind") ||
                    combined.contains("hujan berterusan") -> WarningSeverity.MODERATE
                else -> WarningSeverity.ADVISORY
            }

            WeatherWarningItem(
                id = "${issueObj?.str("issued").orEmpty()}_$index",
                issuedAt = issueObj?.str("issued").orEmpty().ifBlank { obj.str("valid_from") },
                validFrom = obj.str("valid_from"),
                validTo = obj.str("valid_to"),
                titleBm = titleBm,
                titleEn = titleEn,
                headingBm = headingBm,
                headingEn = headingEn,
                textBm = textBm.ifBlank { textEn },
                textEn = textEn.ifBlank { textBm },
                instructionBm = obj.str("instruction_bm"),
                instructionEn = obj.str("instruction_en"),
                severityLevel = severity
            )
        }
    }

    private fun parseEarthquakes(
        payload: String?,
        userLat: Double,
        userLon: Double
    ): List<EarthquakeItem> {
        if (payload.isNullOrBlank()) return emptyList()
        val array = parseJsonArray(payload) ?: return emptyList()

        return array.mapIndexedNotNull { index, el ->
            val obj = el as? JsonObject ?: return@mapIndexedNotNull null
            val mag = obj.doubleVal("magdefault") ?: obj.doubleVal("magnitude") ?: return@mapIndexedNotNull null
            val lat = obj.doubleVal("lat") ?: obj.doubleVal("latitude")
            val lon = obj.doubleVal("lon") ?: obj.doubleVal("longitude")
            val depth = obj.doubleVal("depth")

            val distKm = if (lat != null && lon != null) {
                RustCore.haversineKm(userLat, userLon, lat, lon)
            } else {
                null
            }

            val localTime = obj.str("localdatetime")
            val utcTime = obj.str("utcdatetime")
            val location = obj.str("location").ifBlank { obj.str("location_original") }

            EarthquakeItem(
                id = "${utcTime.ifBlank { localTime }}_$index",
                localDateTime = localTime.ifBlank { utcTime },
                utcDateTime = utcTime,
                location = location.ifBlank { "Unknown Region" },
                distanceMyDesc = obj.str("n_distancemy").ifBlank { obj.str("n_distancerest") },
                lat = lat,
                lon = lon,
                depthKm = depth,
                magnitude = mag,
                magType = obj.str("magtypedefault").ifBlank { "M" },
                distanceFromUserKm = distKm
            )
        }.sortedByDescending { it.localDateTime }
    }

    private fun parseJsonArray(payload: String): JsonArray? = runCatching {
        val elem: JsonElement = json.parseToJsonElement(payload)
        when (elem) {
            is JsonArray -> elem
            is JsonObject -> elem["data"] as? JsonArray ?: elem["results"] as? JsonArray
            else -> null
        }
    }.getOrNull()

    private fun JsonObject.str(key: String): String =
        (this[key] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()

    private fun JsonObject.intVal(key: String): Int? =
        (this[key] as? JsonPrimitive)?.let { it.intOrNull ?: it.doubleOrNull?.toInt() }

    private fun JsonObject.doubleVal(key: String): Double? =
        (this[key] as? JsonPrimitive)?.doubleOrNull
}
