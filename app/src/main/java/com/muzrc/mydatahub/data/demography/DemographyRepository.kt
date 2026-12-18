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
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.BufferedReader
import java.net.URLEncoder

class DemographyRepository(
    private val apiClient: DataGovApiClient
) {

    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val BUCKET_OPENDOSM = "opendosm"
        private const val BUCKET_CATALOGUE = "data-catalogue"
        private const val BUCKET_BULK_CSV = "dosm-bulk-csv"
        private const val POP_DISTRICT_CSV_URL = "https://storage.dosm.gov.my/population/population_district.csv"
        private const val TTL_POP_CSV_MS = 30L * 24L * 60L * 60L * 1000L  // 30 days (annual DOSM dataset)
        private const val TTL_DEMOGRAPHY_MS = 7L * 24L * 60L * 60L * 1000L // 7 days
        private const val TTL_BIRTHS_MS = 24L * 60L * 60L * 1000L          // 24 hours
    }

    suspend fun loadDemographyBundle(
        state: String,
        district: String,
        forceRefresh: Boolean = false
    ): DemographyBundle = withContext(Dispatchers.IO) {
        val stateQuery = normalizeStateForQuery(state)
        val encodedState = URLEncoder.encode(stateQuery, "UTF-8")
        val stateSlug = stateQuery.lowercase().replace(Regex("""[^a-z0-9]+"""), "_")

        // 1. District Population from official DOSM static CSV (streamed once, all states filtered & cached 30 days)
        var popRes = apiClient.getOrTransformStream(
            url = POP_DISTRICT_CSV_URL,
            bucket = BUCKET_BULK_CSV,
            cacheKey = "demo_pop_dist_csv_all_v2",
            ttlMs = TTL_POP_CSV_MS,
            forceRefresh = forceRefresh,
            maxPerMinute = 1,
            minRefreshCooldownMs = 30L * 60L * 1000L
        ) { reader ->
            extractAllStatesDistrictPopulationJson(reader)
        }

        val allCsvPopRows = parsePopulation(extractPayload(popRes))
        var statePopRows = allCsvPopRows.filter { matchesState(it.state, stateQuery) }

        // Fallback to OpenDOSM state-level API if CSV stream failed or state had no district breakdown
        if (statePopRows.isEmpty()) {
            val stateFallbackRes = apiClient.getJson(
                endpointPathAndQuery = "/opendosm?id=population_state&contains=$encodedState@state&sort=-date&limit=250",
                bucket = BUCKET_OPENDOSM,
                cacheKey = "demo_pop_state_fallback_${stateSlug}_v2",
                ttlMs = TTL_DEMOGRAPHY_MS,
                forceRefresh = forceRefresh,
                cacheEmptyPayload = false
            )
            val fallbackRows = parseStatePopulationFallback(extractPayload(stateFallbackRes), state)
            if (fallbackRows.isNotEmpty()) {
                statePopRows = fallbackRows
                popRes = stateFallbackRes
            }
        }

        val latestPopDate = statePopRows.maxOfOrNull { it.date }.orEmpty()
        val latestPopRows = statePopRows
            .filter { it.date == latestPopDate && it.district.isNotBlank() && !it.district.equals("overall", true) }
            .distinctBy { it.district.lowercase() }
            .sortedByDescending { it.populationThousands }

        val totalStatePop = latestPopRows.sumOf { it.populationThousands }
        val activePop = findBestDistrictMatch(latestPopRows, district) { it.district }
        val activeDistrictName = activePop?.district ?: district
        val activePopTrend = statePopRows
            .filter { it.district.equals(activeDistrictName, ignoreCase = true) }
            .distinctBy { it.date }
            .sortedBy { it.date }

        // 2. Household Income & Expenditure by District (OpenDOSM hies_district)
        val hiesRes = apiClient.getJson(
            endpointPathAndQuery = "/opendosm?id=hies_district&contains=$encodedState@state&sort=-date&limit=120",
            bucket = BUCKET_OPENDOSM,
            cacheKey = "demo_hies_dist_${stateSlug}_v2",
            ttlMs = TTL_DEMOGRAPHY_MS,
            forceRefresh = forceRefresh,
            cacheEmptyPayload = false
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
            cacheKey = "demo_births_daily_45_v2",
            ttlMs = TTL_BIRTHS_MS,
            forceRefresh = forceRefresh,
            cacheEmptyPayload = false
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

    /**
     * Streams population_district.csv line-by-line and retains ONLY overall district totals
     * (sex=both/overall, age=overall, ethnicity=overall) across all Malaysian states (~1,000 compact rows).
     */
    private fun extractAllStatesDistrictPopulationJson(reader: BufferedReader): String? {
        val headerLine = reader.readLine() ?: return null
        val headers = splitCsvLine(headerLine).map { it.trim().trim('\uFEFF').lowercase() }
        val idxState = headers.indexOf("state")
        val idxDistrict = headers.indexOf("district")
        val idxDate = headers.indexOf("date")
        val idxSex = headers.indexOf("sex")
        val idxAge = headers.indexOf("age")
        val idxEth = headers.indexOf("ethnicity")
        val idxPop = headers.indexOf("population")
        if (idxState < 0 || idxDistrict < 0 || idxDate < 0 || idxPop < 0) return null

        val maxIdx = maxOf(idxState, idxDistrict, idxDate, idxSex, idxAge, idxEth, idxPop)
        val rows = mutableListOf<DistrictPopulationItem>()

        var line = reader.readLine()
        while (line != null) {
            if (line.isNotBlank()) {
                val cols = splitCsvLine(line)
                if (cols.size > maxIdx) {
                    val sexOk = idxSex < 0 || isOverallSex(cols[idxSex])
                    val ageOk = idxAge < 0 || isOverallTag(cols[idxAge])
                    val ethOk = idxEth < 0 || isOverallTag(cols[idxEth])
                    if (sexOk && ageOk && ethOk) {
                        val st = cols[idxState].trim()
                        val dist = cols[idxDistrict].trim()
                        val dt = cols[idxDate].trim()
                        val pop = cols[idxPop].trim().toDoubleOrNull()
                        if (st.isNotBlank() && dist.isNotBlank() && dt.isNotBlank() && pop != null) {
                            rows.add(
                                DistrictPopulationItem(
                                    state = st,
                                    district = dist,
                                    date = dt,
                                    populationThousands = pop
                                )
                            )
                        }
                    }
                }
            }
            line = reader.readLine()
        }

        if (rows.isEmpty()) return null
        val jsonArr = buildJsonArray {
            for (r in rows) {
                add(
                    buildJsonObject {
                        put("state", r.state)
                        put("district", r.district)
                        put("date", r.date)
                        put("population", r.populationThousands)
                    }
                )
            }
        }
        return jsonArr.toString()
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

    private fun parseStatePopulationFallback(
        payload: String?,
        stateLabel: String
    ): List<DistrictPopulationItem> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val sex = obj.str("sex")
            val age = obj.str("age")
            val eth = obj.str("ethnicity")
            if (sex.isNotBlank() && !isOverallSex(sex)) return@mapNotNull null
            if (age.isNotBlank() && !isOverallTag(age)) return@mapNotNull null
            if (eth.isNotBlank() && !isOverallTag(eth)) return@mapNotNull null
            val date = obj.str("date")
            val pop = obj.doubleVal("population") ?: return@mapNotNull null
            if (date.isBlank()) return@mapNotNull null
            DistrictPopulationItem(
                state = obj.str("state").ifBlank { stateLabel },
                district = obj.str("state").ifBlank { stateLabel },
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

    private fun isOverallSex(raw: String): Boolean {
        val v = raw.trim().lowercase()
        return v == "both" || v == "overall" || v == "overall_sex" || v == "all"
    }

    private fun isOverallTag(raw: String): Boolean {
        val v = raw.trim().lowercase()
        return v == "overall" || v.startsWith("overall_") || v == "all"
    }

    private fun matchesState(candidate: String, stateQuery: String): Boolean {
        val c = candidate.trim().lowercase()
        val q = stateQuery.trim().lowercase()
        return c == q || c.contains(q) || q.contains(c)
    }

    private fun splitCsvLine(line: String): List<String> {
        if (!line.contains('"')) return line.split(',')
        val out = ArrayList<String>(8)
        val sb = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    out.add(sb.toString())
                    sb.setLength(0)
                }
                else -> sb.append(ch)
            }
        }
        out.add(sb.toString())
        return out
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
