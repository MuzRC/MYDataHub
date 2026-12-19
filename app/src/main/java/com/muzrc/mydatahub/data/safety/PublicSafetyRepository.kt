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
        private const val TTL_SAFETY_MS = 7L * 24L * 60L * 60L * 1000L // 7 days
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
            ttlMs = TTL_SAFETY_MS,
            forceRefresh = forceRefresh,
            maxPerMinute = 6,
            cacheEmptyPayload = false
        )
        val summaryRows = parseCrimeRows(extractPayload(summaryRes))

        // 2. Detailed crime-type breakdown for state ("All" district) in recent years
        val detailRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=crime_district&contains=$encodedState@state&filter=All@district&sort=-date&limit=120",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "safety_crime_types_$stateSlug",
            ttlMs = TTL_SAFETY_MS,
            forceRefresh = forceRefresh,
            maxPerMinute = 6,
            cacheEmptyPayload = false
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

        val previousPoint = stateTrend.dropLast(1).lastOrNull()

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
            previousYear = previousPoint?.year.orEmpty(),
            previousYearTotalCrimes = previousPoint?.totalCrimes,
            districtRankings = districtRankings,
            activeDistrictSummary = activeDistrict,
            typeBreakdown = typeBreakdown,
            stateTrendAscending = stateTrend,
            status = status
        )
    }

    /**
     * Loads fresher public safety datasets from data.gov.my:
     * 1) AADK drug_addicts_drugtype (up to 2025)
     * 2) Jabatan Penjara Malaysia prisoners_state & prisoners_prison (up to 2024)
     */
    suspend fun loadExtendedSafetyBundle(
        state: String,
        forceRefresh: Boolean = false
    ): SafetyExtendedBundle = withContext(Dispatchers.IO) {
        val userStateKey = normalizeStateKey(state)
        val stateQuery = state.replace("W.P. ", "", ignoreCase = true).trim()
        val encodedState = URLEncoder.encode(stateQuery, "UTF-8")
        val stateSlug = stateQuery.lowercase().replace(Regex("""[^a-z0-9]+"""), "_")

        // 1. AADK (all states & years in one compact call ~300 rows)
        val aadkRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=drug_addicts_drugtype&limit=1000",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "safety_aadk_drugtype_all",
            ttlMs = TTL_SAFETY_MS,
            forceRefresh = forceRefresh,
            maxPerMinute = 8,
            cacheEmptyPayload = false
        )
        val aadkBundle = buildAadkBundle(
            rows = parseAadkRows(extractPayload(aadkRes)),
            userStateKey = userStateKey,
            status = toStatus(aadkRes)
        )

        // 2. Prisons by state (all states, both/male/female, 2017-2024 ~400 rows)
        val prisonStateRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=prisoners_state&limit=600",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "safety_prisoners_state_all",
            ttlMs = TTL_SAFETY_MS,
            forceRefresh = forceRefresh,
            maxPerMinute = 8,
            cacheEmptyPayload = false
        )
        val prisonStateRows = parsePrisonStateRows(extractPayload(prisonStateRes))

        // 3. Prisons by facility for user's active state
        val prisonFacRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=prisoners_prison&contains=$encodedState@state&filter=both@sex&limit=300",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "safety_prisoners_fac_$stateSlug",
            ttlMs = TTL_SAFETY_MS,
            forceRefresh = forceRefresh,
            maxPerMinute = 8,
            cacheEmptyPayload = false
        )
        val prisonFacRows = parsePrisonFacilityRows(extractPayload(prisonFacRes))

        val prisonBundle = buildPrisonBundle(
            stateRows = prisonStateRows,
            facilityRows = prisonFacRows,
            userStateKey = userStateKey,
            status = toStatus(prisonStateRes)
        )

        val combinedStatus = when {
            aadkBundle != null && aadkBundle.status !is DataFeedStatus.Error -> aadkBundle.status
            prisonBundle != null && prisonBundle.status !is DataFeedStatus.Error -> prisonBundle.status
            else -> toStatus(aadkRes)
        }

        SafetyExtendedBundle(
            stateName = state,
            aadk = aadkBundle,
            prison = prisonBundle,
            status = combinedStatus
        )
    }

    private data class RawAadkRow(
        val year: String,
        val stateRaw: String,
        val stateKey: String,
        val category: String,
        val count: Long
    )

    private data class RawPrisonStateRow(
        val year: String,
        val stateRaw: String,
        val stateKey: String,
        val sex: String,
        val prisoners: Long
    )

    private data class RawPrisonFacilityRow(
        val year: String,
        val stateKey: String,
        val prison: String,
        val prisoners: Long
    )

    private fun buildAadkBundle(
        rows: List<RawAadkRow>,
        userStateKey: String,
        status: DataFeedStatus
    ): AadkBundle? {
        if (rows.isEmpty()) return null
        val latestYear = rows.maxOfOrNull { it.year }.orEmpty()
        if (latestYear.isBlank()) return null

        fun totalFor(subset: List<RawAadkRow>): Long {
            val explicitTotal = subset
                .firstOrNull { isTotalCategory(it.category) }
                ?.count
            return explicitTotal ?: subset
                .filterNot { isTotalCategory(it.category) }
                .sumOf { it.count }
        }

        val latestRows = rows.filter { it.year == latestYear }
        val malaysiaTotal = totalFor(latestRows.filter { it.stateKey == "malaysia" })

        val stateRowsAllYears = rows.filter { it.stateKey == userStateKey }
        val stateTrend = stateRowsAllYears
            .groupBy { it.year }
            .map { (yr, yrRows) -> CrimeTrendPoint(year = yr, totalCrimes = totalFor(yrRows)) }
            .filter { it.year.isNotBlank() && it.totalCrimes > 0L }
            .sortedBy { it.year }

        val stateLatestRows = latestRows.filter { it.stateKey == userStateKey }
        val stateTotal = totalFor(stateLatestRows)
        val prevPoint = stateTrend.dropLast(1).lastOrNull()

        val stateBreakdown = stateLatestRows
            .filterNot { isTotalCategory(it.category) }
            .groupBy { it.category.uppercase() }
            .map { (cat, grp) -> AadkDrugCategoryStat(rawCategory = cat, count = grp.sumOf { it.count }) }
            .filter { it.count > 0L }
            .sortedByDescending { it.count }

        val stateRankings = latestRows
            .filter { it.stateKey != "malaysia" && it.stateKey.isNotBlank() }
            .groupBy { it.stateKey }
            .map { (key, grp) ->
                SafetyStateCount(
                    stateDisplay = formatMalaysiaStateDisplay(grp.first().stateRaw),
                    normalizedKey = key,
                    total = totalFor(grp)
                )
            }
            .filter { it.total > 0L }
            .sortedByDescending { it.total }

        return AadkBundle(
            latestYear = latestYear,
            malaysiaTotal = if (malaysiaTotal > 0L) malaysiaTotal else stateRankings.sumOf { it.total },
            stateTotal = stateTotal,
            previousYear = prevPoint?.year.orEmpty(),
            previousStateTotal = prevPoint?.totalCrimes,
            stateCategoryBreakdown = stateBreakdown,
            stateTrendAscending = stateTrend,
            stateRankings = stateRankings,
            status = status
        )
    }

    private fun buildPrisonBundle(
        stateRows: List<RawPrisonStateRow>,
        facilityRows: List<RawPrisonFacilityRow>,
        userStateKey: String,
        status: DataFeedStatus
    ): PrisonBundle? {
        if (stateRows.isEmpty()) return null
        val latestYear = stateRows.maxOfOrNull { it.year }.orEmpty()
        if (latestYear.isBlank()) return null

        val latestRows = stateRows.filter { it.year == latestYear }
        val malaysiaTotal = latestRows
            .firstOrNull { it.stateKey == "malaysia" && it.sex == "both" }
            ?.prisoners
            ?: latestRows
                .filter { it.stateKey != "malaysia" && it.sex == "both" }
                .sumOf { it.prisoners }

        val userLatest = latestRows.filter { it.stateKey == userStateKey }
        val stateMale = userLatest.firstOrNull { it.sex == "male" }?.prisoners ?: 0L
        val stateFemale = userLatest.firstOrNull { it.sex == "female" }?.prisoners ?: 0L
        val stateTotal = userLatest.firstOrNull { it.sex == "both" }?.prisoners
            ?: (stateMale + stateFemale)

        val stateTrend = stateRows
            .filter { it.stateKey == userStateKey && it.sex == "both" }
            .groupBy { it.year }
            .map { (yr, grp) -> CrimeTrendPoint(year = yr, totalCrimes = grp.sumOf { it.prisoners }) }
            .filter { it.year.isNotBlank() && it.totalCrimes > 0L }
            .sortedBy { it.year }

        val prevPoint = stateTrend.dropLast(1).lastOrNull()

        val stateRankings = latestRows
            .filter { it.stateKey != "malaysia" && it.sex == "both" && it.stateKey.isNotBlank() }
            .groupBy { it.stateKey }
            .map { (key, grp) ->
                SafetyStateCount(
                    stateDisplay = formatMalaysiaStateDisplay(grp.first().stateRaw),
                    normalizedKey = key,
                    total = grp.sumOf { it.prisoners }
                )
            }
            .filter { it.total > 0L }
            .sortedByDescending { it.total }

        val facMatchingState = facilityRows.filter { it.stateKey == userStateKey }
        val facLatestYear = facMatchingState.maxOfOrNull { it.year }.orEmpty()
        val stateFacilities = facMatchingState
            .filter { it.year == facLatestYear && it.prison.isNotBlank() }
            .groupBy { it.prison }
            .map { (name, grp) -> PrisonFacilityStat(prisonName = name, prisoners = grp.sumOf { it.prisoners }) }
            .sortedByDescending { it.prisoners }

        return PrisonBundle(
            latestYear = latestYear,
            malaysiaTotal = malaysiaTotal,
            stateTotal = stateTotal,
            stateMale = stateMale,
            stateFemale = stateFemale,
            previousYear = prevPoint?.year.orEmpty(),
            previousStateTotal = prevPoint?.totalCrimes,
            stateTrendAscending = stateTrend,
            stateRankings = stateRankings,
            stateFacilities = stateFacilities,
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

    private fun parseAadkRows(payload: String?): List<RawAadkRow> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val date = obj.str("tarikh").ifBlank { obj.str("date") }
            val year = date.take(4)
            val stateRaw = obj.str("negeri").ifBlank { obj.str("state") }
            val category = obj.str("kategori dadah")
                .ifBlank { obj.str("kategori_dadah") }
                .ifBlank { obj.str("drug_type") }
                .trim()
            val count = obj.longVal("bilangan") ?: obj.longVal("addicts") ?: return@mapNotNull null
            if (year.length < 4 || stateRaw.isBlank() || category.isBlank()) return@mapNotNull null
            RawAadkRow(
                year = year,
                stateRaw = stateRaw,
                stateKey = normalizeStateKey(stateRaw),
                category = category,
                count = count
            )
        }
    }

    private fun parsePrisonStateRows(payload: String?): List<RawPrisonStateRow> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val year = obj.str("date").take(4)
            val stateRaw = obj.str("state")
            val sex = obj.str("sex").lowercase()
            val prisoners = obj.longVal("prisoners") ?: return@mapNotNull null
            if (year.length < 4 || stateRaw.isBlank()) return@mapNotNull null
            RawPrisonStateRow(
                year = year,
                stateRaw = stateRaw,
                stateKey = normalizeStateKey(stateRaw),
                sex = sex,
                prisoners = prisoners
            )
        }
    }

    private fun parsePrisonFacilityRows(payload: String?): List<RawPrisonFacilityRow> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val year = obj.str("date").take(4)
            val stateRaw = obj.str("state")
            val prison = obj.str("prison")
            val prisoners = obj.longVal("prisoners") ?: return@mapNotNull null
            if (year.length < 4 || prison.isBlank()) return@mapNotNull null
            RawPrisonFacilityRow(
                year = year,
                stateKey = normalizeStateKey(stateRaw),
                prison = prison,
                prisoners = prisoners
            )
        }
    }

    private fun isTotalCategory(raw: String): Boolean {
        val u = raw.trim().uppercase()
        return u == "JUMLAH" || u == "TOTAL" || u == "ALL"
    }

    private fun normalizeStateKey(raw: String): String {
        var s = raw.trim().lowercase()
            .replace(".", " ")
            .replace(Regex("""\s+"""), " ")
        s = s.removePrefix("wilayah persekutuan ").trim()
        s = s.removePrefix("w p ").trim()
        s = s.removePrefix("wp ").trim()
        return when (s) {
            "penang" -> "pulau pinang"
            "malacca" -> "melaka"
            "kl" -> "kuala lumpur"
            else -> s
        }
    }

    private fun formatMalaysiaStateDisplay(raw: String): String {
        return when (normalizeStateKey(raw)) {
            "kuala lumpur" -> "W.P. Kuala Lumpur"
            "labuan" -> "W.P. Labuan"
            "putrajaya" -> "W.P. Putrajaya"
            "pulau pinang" -> "Pulau Pinang"
            "negeri sembilan" -> "Negeri Sembilan"
            "malaysia" -> "Malaysia"
            else -> raw.trim().lowercase().split(Regex("""\s+"""))
                .joinToString(" ") { w -> w.replaceFirstChar { it.titlecase() } }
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
