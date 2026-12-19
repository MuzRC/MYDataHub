package com.muzrc.mydatahub.data.environment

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

class EnvironmentRepository(
    private val apiClient: DataGovApiClient
) {

    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val BUCKET_CATALOGUE = "data-catalogue"
        private const val TTL_ENV_MS = 7L * 24L * 60L * 60L * 1000L // 7 days
    }

    private data class WaterRawRow(
        val state: String,
        val date: String,
        val sector: String,
        val value: Double
    )

    suspend fun loadWaterBundle(
        state: String,
        forceRefresh: Boolean = false
    ): WaterBundle = withContext(Dispatchers.IO) {
        // 1. Water Consumption across Malaysian states (data-catalogue?id=water_consumption)
        val consRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=water_consumption&sort=-date&limit=400",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "env_water_consumption_v2",
            ttlMs = TTL_ENV_MS,
            forceRefresh = forceRefresh,
            maxPerMinute = 6,
            cacheEmptyPayload = false
        )
        val consRows = parseWaterRows(extractPayload(consRes))

        // 2. Water Production across Malaysian states (data-catalogue?id=water_production)
        val prodRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=water_production&sort=-date&limit=250",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "env_water_production_v2",
            ttlMs = TTL_ENV_MS,
            forceRefresh = forceRefresh,
            maxPerMinute = 6,
            cacheEmptyPayload = false
        )
        val prodRows = parseWaterRows(extractPayload(prodRes))

        val latestDate = consRows.maxOfOrNull { it.date }.orEmpty()
            .ifBlank { prodRows.maxOfOrNull { it.date }.orEmpty() }
        val latestYear = latestDate.take(4)

        val latestProdByState = prodRows
            .filter { it.date.take(4) == latestYear && !isAggregateState(it.state) }
            .groupBy { normalizeStateKey(it.state) }
            .mapValues { (_, rows) -> computeWaterTotalNoDoubleCount(rows) }

        val latestConsRows = consRows.filter { it.date == latestDate && !isAggregateState(it.state) }
        val rankings = latestConsRows
            .groupBy { it.state }
            .map { (stName, rows) ->
                val domestic = rows
                    .filter { it.sector.equals("domestic", ignoreCase = true) }
                    .sumOf { it.value }
                val nonDom = rows
                    .filter {
                        it.sector.contains("non", ignoreCase = true) ||
                            it.sector.contains("commercial", ignoreCase = true)
                    }
                    .sumOf { it.value }
                val total = if (domestic + nonDom > 0.0) {
                    domestic + nonDom
                } else {
                    computeWaterTotalNoDoubleCount(rows)
                }
                val prodVal = latestProdByState[normalizeStateKey(stName)]
                StateWaterStat(
                    state = stName,
                    year = latestYear,
                    domesticMld = domestic,
                    nonDomesticMld = nonDom,
                    totalConsumptionMld = total,
                    productionMld = prodVal
                )
            }
            .sortedByDescending { it.totalConsumptionMld }

        val userKey = normalizeStateKey(state)
        val activeStat = rankings.firstOrNull { normalizeStateKey(it.state) == userKey }
            ?: rankings.firstOrNull {
                val k = normalizeStateKey(it.state)
                k.contains(userKey) || userKey.contains(k)
            }
            ?: if (userKey == "kualalumpur" || userKey == "putrajaya") {
                rankings.firstOrNull { normalizeStateKey(it.state) == "selangor" }
            } else {
                null
            }
            ?: rankings.firstOrNull()

        val activeStateKey = activeStat?.let { normalizeStateKey(it.state) } ?: userKey
        val trendAsc = consRows
            .filter { normalizeStateKey(it.state) == activeStateKey }
            .groupBy { it.date.take(4) }
            .map { (yr, rows) ->
                YearlyMetricPoint(year = yr, value = computeWaterTotalNoDoubleCount(rows))
            }
            .filter { it.year.isNotBlank() && it.value > 0.0 }
            .sortedBy { it.year }

        val prevPoint = trendAsc.dropLast(1).lastOrNull()

        var status = toStatus(consRes)
        if (status is DataFeedStatus.Error && prodRows.isNotEmpty()) {
            status = toStatus(prodRes)
        }

        WaterBundle(
            stateName = state,
            latestYear = latestYear,
            activeStateStat = activeStat,
            stateTrendAscending = trendAsc,
            stateRankings = rankings,
            status = status,
            previousYear = prevPoint?.year.orEmpty(),
            previousConsumptionMld = prevPoint?.value
        )
    }

    suspend fun loadEnergyEnvBundle(
        forceRefresh: Boolean = false
    ): EnergyEnvBundle = withContext(Dispatchers.IO) {
        // 1. Electricity Consumption by sector (data-catalogue?id=electricity_consumption)
        val elecRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=electricity_consumption&sort=-date&limit=240",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "env_electricity_consumption_v2",
            ttlMs = TTL_ENV_MS,
            forceRefresh = forceRefresh,
            maxPerMinute = 6,
            cacheEmptyPayload = false
        )
        val elecParsed = parseElectricity(extractPayload(elecRes))

        // 2. Air Pollution concentration (data-catalogue?id=air_pollution)
        val airRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=air_pollution&sort=-date&limit=150",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "env_air_pollution_v2",
            ttlMs = TTL_ENV_MS,
            forceRefresh = forceRefresh,
            maxPerMinute = 6,
            cacheEmptyPayload = false
        )
        val (airYear, pollutants) = parseAirPollution(extractPayload(airRes))

        var status = toStatus(elecRes)
        if (status is DataFeedStatus.Error && pollutants.isNotEmpty()) {
            status = toStatus(airRes)
        }

        val prevPoint = elecParsed.trendAscending.dropLast(1).lastOrNull()

        EnergyEnvBundle(
            latestEnergyDate = elecParsed.latestDate,
            totalEnergyValue = elecParsed.latestTotal,
            energyUnit = elecParsed.unit,
            energyTrendAscending = elecParsed.trendAscending,
            sectorBreakdown = elecParsed.sectors,
            latestAirYear = airYear,
            pollutants = pollutants,
            status = status,
            previousEnergyDate = prevPoint?.year.orEmpty(),
            previousEnergyValue = prevPoint?.value
        )
    }

    private data class ParsedElec(
        val latestDate: String,
        val latestTotal: Double,
        val unit: String,
        val trendAscending: List<YearlyMetricPoint>,
        val sectors: List<SectorEnergyStat>
    )

    private fun computeWaterTotalNoDoubleCount(rows: List<WaterRawRow>): Double {
        if (rows.isEmpty()) return 0.0
        val nonAgg = rows.filterNot { isAggregateSector(it.sector) }
        if (nonAgg.isNotEmpty()) {
            return nonAgg.sumOf { it.value }
        }
        val agg = rows.filter { isAggregateSector(it.sector) }
        return agg.maxOfOrNull { it.value } ?: rows.sumOf { it.value }
    }

    private fun parseWaterRows(payload: String?): List<WaterRawRow> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        val out = mutableListOf<WaterRawRow>()
        for (el in arr) {
            val obj = el as? JsonObject ?: continue
            val st = obj.str("state")
            val dt = obj.str("date")
            val v = obj.doubleVal("value")
                ?: obj.doubleVal("consumption")
                ?: obj.doubleVal("production")
                ?: continue
            if (st.isBlank() || dt.isBlank()) continue
            out.add(
                WaterRawRow(
                    state = st,
                    date = dt,
                    sector = obj.str("sector"),
                    value = v
                )
            )
        }
        return out
    }

    private fun parseElectricity(payload: String?): ParsedElec {
        if (payload.isNullOrBlank()) {
            return ParsedElec("", 0.0, "GWh", emptyList(), emptyList())
        }
        val arr = parseJsonArray(payload)
            ?: return ParsedElec("", 0.0, "GWh", emptyList(), emptyList())

        val rawRows = mutableListOf<Triple<String, String, Double>>()
        for (el in arr) {
            val obj = el as? JsonObject ?: continue
            val dt = obj.str("date")
            val sec = obj.str("sector").ifBlank { "overall" }
            val v = obj.doubleVal("consumption")
                ?: obj.doubleVal("value")
                ?: obj.doubleVal("generation")
                ?: continue
            if (dt.isBlank() || v <= 0.0) continue
            rawRows.add(Triple(dt, sec, v))
        }
        if (rawRows.isEmpty()) {
            return ParsedElec("", 0.0, "GWh", emptyList(), emptyList())
        }

        val latestDate = rawRows.maxOfOrNull { it.first }.orEmpty()
        val latestRows = rawRows.filter { it.first == latestDate }
        val nonOverall = latestRows.filterNot { isAggregateSector(it.second) }
        val sectors = (if (nonOverall.isNotEmpty()) nonOverall else latestRows)
            .groupBy { it.second }
            .map { (sec, list) ->
                SectorEnergyStat(sectorKey = sec, value = list.sumOf { it.third }, unit = "GWh")
            }
            .sortedByDescending { it.value }

        val latestTotal = sectors.sumOf { it.value }

        val trendSource = rawRows.filterNot { isAggregateSector(it.second) }.ifEmpty { rawRows }
        val trend = trendSource
            .groupBy { it.first.take(7) }
            .map { (ym, list) -> YearlyMetricPoint(year = ym, value = list.sumOf { it.third }) }
            .sortedBy { it.year }
            .takeLast(24)

        return ParsedElec(
            latestDate = latestDate,
            latestTotal = latestTotal,
            unit = "GWh",
            trendAscending = trend,
            sectors = sectors
        )
    }

    private fun parseAirPollution(payload: String?): Pair<String, List<PollutantStat>> {
        if (payload.isNullOrBlank()) return "" to emptyList()
        val arr = parseJsonArray(payload) ?: return "" to emptyList()
        val rows = arr.mapNotNull { it as? JsonObject }
        val latestDate = rows.mapNotNull { it.str("date").ifBlank { null } }.maxOrNull().orEmpty()
        val latestRows = if (latestDate.isNotBlank()) rows.filter { it.str("date") == latestDate } else rows

        val grouped = mutableMapOf<String, MutableList<Double>>()
        for (obj in latestRows) {
            val poll = obj.str("pollutant").ifBlank { obj.str("type") }
            if (poll.isBlank()) continue
            val conc = obj.doubleVal("concentration") ?: obj.doubleVal("value") ?: continue
            grouped.getOrPut(poll) { mutableListOf() }.add(conc)
        }

        val stats = grouped.entries.map { (poll, vals) ->
            val avg = if (vals.isNotEmpty()) vals.sum() / vals.size.toDouble() else 0.0
            val unit = when {
                poll.contains("pm", true) -> "µg/m³"
                else -> "ppm"
            }
            PollutantStat(
                pollutant = poll.uppercase(),
                value = avg,
                unit = unit,
                year = latestDate.take(4)
            )
        }.sortedByDescending { it.value }

        return latestDate.take(4) to stats
    }

    private fun isAggregateSector(sector: String): Boolean {
        val s = sector.trim().lowercase()
        return s.isBlank() || s == "overall" || s == "total" || s == "all" || s == "semua"
    }

    private fun isAggregateState(state: String): Boolean {
        val s = state.trim().lowercase()
        return s.isBlank() || s == "malaysia" || s == "overall" || s == "all"
    }

    private fun normalizeStateKey(raw: String): String {
        val cleaned = raw.trim()
            .lowercase()
            .replace("w.p.", "")
            .replace("wp ", "")
            .replace("wilayah persekutuan", "")
            .replace(Regex("""[^a-z0-9]+"""), "")
        return when (cleaned) {
            "penang" -> "pulaupinang"
            "malacca" -> "melaka"
            "kl" -> "kualalumpur"
            else -> cleaned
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

    private fun JsonObject.doubleVal(key: String): Double? =
        (this[key] as? JsonPrimitive)?.doubleOrNull
}
