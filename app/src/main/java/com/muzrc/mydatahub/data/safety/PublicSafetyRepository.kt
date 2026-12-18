package com.muzrc.mydatahub.data.safety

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
import kotlinx.serialization.json.longOrNull
import java.net.URLEncoder

class PublicSafetyRepository(
    private val apiClient: DataGovApiClient
) {

    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val BUCKET_CATALOGUE = "data-catalogue"
        private const val TTL_CRIME_MS = 7L * 24L * 60L * 60L * 1000L // 7 days
    }

    suspend fun loadSafetyBundle(
        state: String,
        district: String,
        forceRefresh: Boolean = false
    ): PublicSafetyBundle = withContext(Dispatchers.IO) {
        val stateQuery = state.replace("W.P. ", "", ignoreCase = true).trim()
        val encodedState = URLEncoder.encode(stateQuery, "UTF-8")
        val stateSlug = stateQuery.lowercase().replace(Regex("""[^a-z0-9]+"""), "_")

        // 1. All-types summary across districts & years for user's active state
        val summaryRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=crime_district&contains=$encodedState@state&filter=all@type&sort=-date&limit=250",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "safety_crime_sum_$stateSlug",
            ttlMs = TTL_CRIME_MS,
            forceRefresh = forceRefresh
        )
        val summaryRows = parseCrimeRows(extractPayload(summaryRes))

        // 2. Detailed crime-type breakdown for state ("All" district) in recent years
        val detailRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=crime_district&contains=$encodedState@state&filter=All@district&sort=-date&limit=120",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "safety_crime_types_$stateSlug",
            ttlMs = TTL_CRIME_MS,
            forceRefresh = forceRefresh
        )
        val detailRows = parseCrimeRows(extractPayload(detailRes))

        val latestDate = (summaryRows + detailRows).maxOfOrNull { it.date }.orEmpty()
        val latestYear = latestDate.take(4)

        // State-level totals for latest year
        val stateLatestAll = summaryRows.filter {
            it.date == latestDate && it.district.equals("All", ignoreCase = true)
        }
        val stateAssault = stateLatestAll
            .filter { it.category.equals("assault", ignoreCase = true) }
            .sumOf { it.crimes }
        val stateProperty = stateLatestAll
            .filter { it.category.equals("property", ignoreCase = true) }
            .sumOf { it.crimes }

        // Per-district rankings for latest year
        val districtRowsLatest = summaryRows.filter {
            it.date == latestDate && !it.district.equals("All", ignoreCase = true) && it.district.isNotBlank()
        }
        val districtRankings = districtRowsLatest
            .groupBy { it.district }
            .map { (distName, rows) ->
                val assault = rows.filter { it.category.equals("assault", true) }.sumOf { it.crimes }
                val prop = rows.filter { it.category.equals("property", true) }.sumOf { it.crimes }
                DistrictCrimeSummary(
                    district = distName,
                    totalCrimes = assault + prop,
                    assaultCrimes = assault,
                    propertyCrimes = prop
                )
            }
            .sortedByDescending { it.totalCrimes }

        val computedTotal = if (stateAssault + stateProperty > 0L) {
            stateAssault + stateProperty
        } else {
            districtRankings.sumOf { it.totalCrimes }
        }
        val computedAssault = if (stateAssault > 0L) stateAssault else districtRankings.sumOf { it.assaultCrimes }
        val computedProperty = if (stateProperty > 0L) stateProperty else districtRankings.sumOf { it.propertyCrimes }

        val targetDist = district.trim().lowercase()
        val activeDistrict = districtRankings.firstOrNull { it.district.equals(targetDist, true) }
            ?: districtRankings.firstOrNull {
                val d = it.district.lowercase()
                d.contains(targetDist) || targetDist.contains(d)
            }

        // State-level yearly trend (sum assault + property where district == "All" & type == "all")
        val stateTrend = summaryRows
            .filter { it.district.equals("All", ignoreCase = true) }
            .groupBy { it.date.take(4) }
            .map { (yr, rows) ->
                CrimeTrendPoint(year = yr, totalCrimes = rows.sumOf { it.crimes })
            }
            .filter { it.year.isNotBlank() && it.totalCrimes > 0L }
            .sortedBy { it.year }

        // Crime type breakdown for latest year (excluding "all")
        val typeBreakdown = detailRows
            .filter { it.date == latestDate && !it.type.equals("all", ignoreCase = true) && it.crimes > 0L }
            .groupBy { it.type to it.category }
            .map { (key, rows) ->
                val (t, cat) = key
                CrimeTypeBreakdown(
                    rawType = t,
                    category = cat,
                    crimes = rows.sumOf { it.crimes }
                )
            }
            .sortedByDescending { it.crimes }

        var status = toStatus(summaryRes)
        if (status is DataFeedStatus.Error && detailRows.isNotEmpty()) {
            status = toStatus(detailRes)
        }

        PublicSafetyBundle(
            stateName = state,
            latestYear = latestYear,
            stateTotalCrimes = computedTotal,
            stateAssaultCrimes = computedAssault,
            statePropertyCrimes = computedProperty,
            districtRankings = districtRankings,
            activeDistrictSummary = activeDistrict,
            typeBreakdown = typeBreakdown,
            stateTrendAscending = stateTrend,
            status = status
        )
    }

    private fun parseCrimeRows(payload: String?): List<CrimeRecord> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val date = obj.str("date")
            val crimes = obj.longVal("crimes") ?: return@mapNotNull null
            if (date.isBlank()) return@mapNotNull null
            CrimeRecord(
                state = obj.str("state"),
                district = obj.str("district"),
                category = obj.str("category"),
                type = obj.str("type"),
                date = date,
                crimes = crimes
            )
        }
    }

    private fun extractPayload(res: ApiFetchResult): String? = when (res) {
        is ApiFetchResult.Fresh -> res.payload
        is ApiFetchResult.FromCache -> res.payload
        is ApiFetchResult.Error -> null
    }

    private fun toStatus(res: ApiFetchResult): DataFeedStatus = when (res) {
        is ApiFetchResult.Fresh -> DataFeedStatus.Fresh(DataGovApiClient.formatTimestamp(res.fetchedAtEpochMs))
        is ApiFetchResult.FromCache -> DataFeedStatus.Cached(
            updatedLabel = DataGovApiClient.formatTimestamp(res.savedAtEpochMs),
            rateLimited = res.rateLimited
        )
        is ApiFetchResult.Error -> DataFeedStatus.Error(res.message)
    }

    private fun parseJsonArray(payload: String): JsonArray? = runCatching {
        val el: JsonElement = json.parseToJsonElement(payload)
        when (el) {
            is JsonArray -> el
            is JsonObject -> el["data"] as? JsonArray ?: el["results"] as? JsonArray
            else -> null
        }
    }.getOrNull()

    private fun JsonObject.str(key: String): String =
        (this[key] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()

    private fun JsonObject.longVal(key: String): Long? =
        (this[key] as? JsonPrimitive)?.let { it.longOrNull ?: it.doubleOrNull?.toLong() }
}
