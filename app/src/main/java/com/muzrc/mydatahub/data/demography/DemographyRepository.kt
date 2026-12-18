package com.muzrc.mydatahub.data.demography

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

class DemographyRepository(
    private val apiClient: DataGovApiClient
) {

    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val BUCKET_OPENDOSM = "opendosm"
        private const val BUCKET_CATALOGUE = "data-catalogue"
        private const val TTL_DEMOGRAPHY_MS = 7L * 24L * 60L * 60L * 1000L // 7 days
        private const val TTL_BIRTHS_MS = 24L * 60L * 60L * 1000L         // 24 hours
    }

    suspend fun loadDemographyBundle(
        state: String,
        district: String,
        forceRefresh: Boolean = false
    ): DemographyBundle = withContext(Dispatchers.IO) {
        val stateQuery = normalizeStateForQuery(state)
        val encodedState = URLEncoder.encode(stateQuery, "UTF-8")
        val stateSlug = stateQuery.lowercase().replace(Regex("""[^a-z0-9]+"""), "_")

        // 1. District Population (OpenDOSM — overall totals by district in user's state)
        val popRes = apiClient.getJson(
            endpointPathAndQuery = "/opendosm?id=population_district&contains=$encodedState@state&filter=both@sex,overall@age,overall@ethnicity&sort=-date&limit=250",
            bucket = BUCKET_OPENDOSM,
            cacheKey = "demo_pop_dist_$stateSlug",
            ttlMs = TTL_DEMOGRAPHY_MS,
            forceRefresh = forceRefresh
        )
        val allPopRows = parsePopulation(extractPayload(popRes))

        val latestPopDate = allPopRows.maxOfOrNull { it.date }.orEmpty()
        val latestPopRows = allPopRows
            .filter { it.date == latestPopDate && it.district.isNotBlank() && !it.district.equals("overall", true) }
            .distinctBy { it.district.lowercase() }
            .sortedByDescending { it.populationThousands }

        val totalStatePop = latestPopRows.sumOf { it.populationThousands }
        val activePop = findBestDistrictMatch(latestPopRows, district) { it.district }
        val activeDistrictName = activePop?.district ?: district
        val activePopTrend = allPopRows
            .filter { it.district.equals(activeDistrictName, ignoreCase = true) }
            .distinctBy { it.date }
            .sortedBy { it.date }

        // 2. Household Income & Expenditure by District (OpenDOSM hies_district)
        val hiesRes = apiClient.getJson(
            endpointPathAndQuery = "/opendosm?id=hies_district&contains=$encodedState@state&sort=-date&limit=120",
            bucket = BUCKET_OPENDOSM,
            cacheKey = "demo_hies_dist_$stateSlug",
            ttlMs = TTL_DEMOGRAPHY_MS,
            forceRefresh = forceRefresh
        )
        val allHiesRows = parseHies(extractPayload(hiesRes))
        val latestHiesDate = allHiesRows.maxOfOrNull { it.date }.orEmpty()
        val latestHiesRows = allHiesRows
            .filter { it.date == latestHiesDate && it.district.isNotBlank() }
            .distinctBy { it.district.lowercase() }
            .sortedByDescending { it.incomeMedianRm ?: it.incomeMeanRm ?: 0.0 }

        val activeHies = findBestDistrictMatch(latestHiesRows, district) { it.district }

        // 3. National Daily Live Births (data-catalogue?id=births)
        val birthsRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=births&sort=-date&limit=45",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "demo_births_daily_45",
            ttlMs = TTL_BIRTHS_MS,
            forceRefresh = forceRefresh
        )
        val birthsAsc = parseBirths(extractPayload(birthsRes))

        var status = toStatus(popRes)
        if (status is DataFeedStatus.Error && (latestHiesRows.isNotEmpty() || birthsAsc.isNotEmpty())) {
            status = if (latestHiesRows.isNotEmpty()) toStatus(hiesRes) else toStatus(birthsRes)
        }

        DemographyBundle(
            stateName = state,
            latestPopYear = latestPopDate.take(4),
            totalStatePopThousands = totalStatePop,
            activeDistrictPop = activePop,
            activeDistrictPopTrend = activePopTrend,
            districtPopRanking = latestPopRows,
            activeDistrictHousehold = activeHies,
            districtHouseholds = latestHiesRows,
            recentBirthsAscending = birthsAsc,
            status = status
        )
    }

    private fun parsePopulation(payload: String?): List<DistrictPopulationItem> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val dist = obj.str("district")
            val date = obj.str("date")
            val pop = obj.doubleVal("population") ?: return@mapNotNull null
            if (dist.isBlank() || date.isBlank()) return@mapNotNull null
            DistrictPopulationItem(
                state = obj.str("state"),
                district = dist,
                date = date,
                populationThousands = pop
            )
        }
    }

    private fun parseHies(payload: String?): List<DistrictHouseholdItem> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val dist = obj.str("district")
            val date = obj.str("date")
            if (dist.isBlank() || date.isBlank()) return@mapNotNull null
            DistrictHouseholdItem(
                state = obj.str("state"),
                district = dist,
                date = date,
                incomeMeanRm = obj.doubleVal("income_mean"),
                incomeMedianRm = obj.doubleVal("income_median"),
                expenditureMeanRm = obj.doubleVal("expenditure_mean"),
                gini = obj.doubleVal("gini"),
                povertyRate = obj.doubleVal("poverty")
            )
        }
    }

    private fun parseBirths(payload: String?): List<DailyBirthPoint> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val date = obj.str("date")
            val count = obj.longVal("births") ?: return@mapNotNull null
            if (date.isBlank()) return@mapNotNull null
            DailyBirthPoint(date = date, births = count)
        }.distinctBy { it.date }.sortedBy { it.date }
    }

    private fun <T> findBestDistrictMatch(list: List<T>, district: String, selector: (T) -> String): T? {
        if (list.isEmpty()) return null
        val target = district.trim().lowercase()
        return list.firstOrNull { selector(it).equals(target, ignoreCase = true) }
            ?: list.firstOrNull {
                val cand = selector(it).lowercase()
                cand.contains(target) || target.contains(cand)
            }
            ?: list.firstOrNull()
    }

    private fun normalizeStateForQuery(state: String): String {
        return state.replace("W.P. ", "", ignoreCase = true).trim()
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

    private fun JsonObject.doubleVal(key: String): Double? =
        (this[key] as? JsonPrimitive)?.doubleOrNull

    private fun JsonObject.longVal(key: String): Long? =
        (this[key] as? JsonPrimitive)?.let { it.longOrNull ?: it.doubleOrNull?.toLong() }
}
