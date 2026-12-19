package com.muzrc.mydatahub.data.flood

import com.muzrc.mydatahub.core.location.MalaysiaLocations
import com.muzrc.mydatahub.core.nativebridge.RustCore
import com.muzrc.mydatahub.core.network.ApiFetchResult
import com.muzrc.mydatahub.core.network.DataGovApiClient
import com.muzrc.mydatahub.ui.components.DataFeedStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import java.util.Locale

class FloodRepository(
    private val apiClient: DataGovApiClient
) {

    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val BUCKET_JKM = "jkm-infobencana"
        private const val BUCKET_OPEN_METEO_FLOOD = "open-meteo-flood"

        const val JKM_PORTAL_URL = "https://infobencanajkmv2.jkm.gov.my/landing/"
        private const val JKM_PUSAT_BUKA_URL =
            "https://infobencanajkmv2.jkm.gov.my/api/pusat-buka.php?a=0&b=0"

        private const val TTL_JKM_PPS_MS = 5L * 60L * 1000L          // 5 minutes
        private const val TTL_RIVER_MS = 3L * 60L * 60L * 1000L      // 3 hours

        fun jpsStateCodeFor(state: String): String {
            return when (normalizeStateKey(state)) {
                "perlis" -> "PLS"
                "kedah" -> "KDH"
                "pulau pinang" -> "PNG"
                "perak" -> "PRK"
                "selangor" -> "SEL"
                "kuala lumpur" -> "WLH"
                "putrajaya" -> "PTJ"
                "negeri sembilan" -> "NSN"
                "melaka" -> "MLK"
                "johor" -> "JHR"
                "pahang" -> "PHG"
                "terengganu" -> "TRG"
                "kelantan" -> "KEL"
                "sarawak" -> "SRK"
                "sabah" -> "SAB"
                "labuan" -> "WLP"
                else -> "SAB"
            }
        }

        fun jpsWaterLevelUrlFor(state: String): String {
            val code = jpsStateCodeFor(state)
            return "https://publicinfobanjir.water.gov.my/aras-air/data-paras-air/?state=$code&lang=en"
        }

        fun normalizeStateKey(raw: String): String {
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
                "trengganu" -> "terengganu"
                else -> s
            }
        }

        fun formatStateDisplay(raw: String): String {
            return when (normalizeStateKey(raw)) {
                "kuala lumpur" -> "W.P. Kuala Lumpur"
                "labuan" -> "W.P. Labuan"
                "putrajaya" -> "W.P. Putrajaya"
                "pulau pinang" -> "Pulau Pinang"
                "negeri sembilan" -> "Negeri Sembilan"
                else -> raw.trim().lowercase().split(Regex("""\s+"""))
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { w -> w.replaceFirstChar { it.titlecase() } }
            }
        }
    }

    suspend fun loadFloodPpsBundle(
        state: String,
        district: String,
        forceRefresh: Boolean = false
    ): FloodPpsBundle = withContext(Dispatchers.IO) {
        val userLoc = MalaysiaLocations.find(state, district)
        val userStateKey = normalizeStateKey(state)
        val distSlug = "${userLoc.state}_${userLoc.district}"
            .lowercase()
            .replace(Regex("""[^a-z0-9]+"""), "_")

        // Fetch InfoBencana JKM v2 (all Malaysia in 1 compact call) & Open-Meteo Flood concurrently
        val jkmDeferred = async {
            apiClient.getJson(
                endpointPathAndQuery = JKM_PUSAT_BUKA_URL,
                bucket = BUCKET_JKM,
                cacheKey = "flood_jkm_pps_all_my_v1",
                ttlMs = TTL_JKM_PPS_MS,
                forceRefresh = forceRefresh,
                maxPerMinute = 6,
                cacheEmptyPayload = false,
                extraHeaders = mapOf("Referer" to JKM_PORTAL_URL),
                fallbackToCacheOnEmpty = false
            )
        }

        val latStr = String.format(Locale.US, "%.4f", userLoc.lat)
        val lonStr = String.format(Locale.US, "%.4f", userLoc.lon)
        val riverUrl =
            "https://flood-api.open-meteo.com/v1/flood?latitude=$latStr&longitude=$lonStr&daily=river_discharge&forecast_days=7"

        val riverDeferred = async {
            apiClient.getJson(
                endpointPathAndQuery = riverUrl,
                bucket = BUCKET_OPEN_METEO_FLOOD,
                cacheKey = "flood_river_7d_$distSlug",
                ttlMs = TTL_RIVER_MS,
                forceRefresh = forceRefresh,
                maxPerMinute = 6,
                cacheEmptyPayload = false
            )
        }

        val jkmRes = jkmDeferred.await()
        val riverRes = riverDeferred.await()

        val ppsItems = parseJkmPpsList(
            payload = extractPayload(jkmRes),
            userLat = userLoc.lat,
            userLon = userLoc.lon
        ).sortedWith(
            compareByDescending<PpsCenterItem> { it.stateKey == userStateKey }
                .thenByDescending { it.isFlood }
                .thenByDescending { it.victims }
                .thenBy { it.distanceFromUserKm ?: Double.MAX_VALUE }
        )

        val stateItems = ppsItems.filter { it.stateKey == userStateKey }
        val stateSummary = PpsAggregateStats(
            ppsCount = stateItems.size,
            totalVictims = stateItems.sumOf { it.victims },
            totalFamilies = stateItems.sumOf { it.families }
        )
        val malaysiaSummary = PpsAggregateStats(
            ppsCount = ppsItems.size,
            totalVictims = ppsItems.sumOf { it.victims },
            totalFamilies = ppsItems.sumOf { it.families }
        )

        val stateBreakdown = ppsItems
            .groupBy { it.stateKey }
            .map { (key, grp) ->
                PpsStateSummary(
                    stateDisplay = formatStateDisplay(grp.first().state),
                    normalizedKey = key,
                    ppsCount = grp.size,
                    totalVictims = grp.sumOf { it.victims },
                    totalFamilies = grp.sumOf { it.families }
                )
            }
            .sortedByDescending { it.totalVictims.coerceAtLeast(it.ppsCount) }

        val ppsStatus = toStatus(jkmRes)
        val riverStatus = toStatus(riverRes)
        val riverForecast = parseRiverForecast(
            payload = extractPayload(riverRes),
            locationLabel = "${userLoc.district}, ${userLoc.state}",
            lat = userLoc.lat,
            lon = userLoc.lon,
            status = riverStatus
        )

        val overallStatus = when {
            ppsStatus !is DataFeedStatus.Error -> ppsStatus
            riverForecast != null && riverStatus !is DataFeedStatus.Error -> riverStatus
            else -> ppsStatus
        }

        FloodPpsBundle(
            stateName = state,
            districtName = district,
            userStateKey = userStateKey,
            jpsStateCode = jpsStateCodeFor(state),
            jpsWaterLevelUrl = jpsWaterLevelUrlFor(state),
            jkmPortalUrl = JKM_PORTAL_URL,
            allActivePps = ppsItems,
            stateSummary = stateSummary,
            malaysiaSummary = malaysiaSummary,
            stateBreakdown = stateBreakdown,
            ppsStatus = ppsStatus,
            riverForecast = riverForecast,
            overallStatus = overallStatus
        )
    }

    /**
     * Crash-safe parser for InfoBencana JKM v2 `pusat-buka.php`:
     * - When PPS centers are active -> JSON Object: `{"points": [...]}`
     * - When 0 PPS centers are active -> empty JSON Array: `[]`
     */
    private fun parseJkmPpsList(
        payload: String?,
        userLat: Double,
        userLon: Double
    ): List<PpsCenterItem> {
        val trimmed = payload?.trim().orEmpty()
        if (trimmed.isBlank() || trimmed == "[]" || trimmed == "{}") return emptyList()

        val rootElement: JsonElement = runCatching {
            json.parseToJsonElement(trimmed)
        }.getOrNull() ?: return emptyList()

        val pointsArray: JsonArray = when (rootElement) {
            is JsonArray -> rootElement
            is JsonObject -> {
                (rootElement["points"] as? JsonArray)
                    ?: (rootElement["data"] as? JsonArray)
                    ?: return emptyList()
            }
            else -> return emptyList()
        }

        return pointsArray.mapIndexedNotNull { idx, el ->
            val obj = el as? JsonObject ?: return@mapIndexedNotNull null
            val name = obj.str("name").ifBlank { obj.str("nama_pps") }
            if (name.isBlank()) return@mapIndexedNotNull null

            val rawState = obj.str("negeri").ifBlank { obj.str("state") }
            val stateKey = normalizeStateKey(rawState)
            val district = obj.str("daerah").ifBlank { obj.str("district") }
            val mukim = obj.str("mukim")
            val disaster = obj.str("bencana").ifBlank { "Banjir" }
            val isFlood = disaster.contains("banjir", ignoreCase = true) ||
                disaster.contains("flood", ignoreCase = true)

            val victims = (obj.intVal("mangsa") ?: 0).coerceAtLeast(0)
            val families = (obj.intVal("keluarga") ?: 0).coerceAtLeast(0)
            val capacity = obj.doubleVal("kapasiti")?.coerceAtLeast(0.0)

            val rawLat = obj.doubleVal("latti") ?: obj.doubleVal("lat")
            val rawLon = obj.doubleVal("longi") ?: obj.doubleVal("lon")
            val validCoords = rawLat != null && rawLon != null &&
                rawLat in 0.5..8.5 && rawLon in 98.5..120.5
            val lat = if (validCoords) rawLat else null
            val lon = if (validCoords) rawLon else null

            val distKm = if (lat != null && lon != null) {
                RustCore.haversineKm(userLat, userLon, lat, lon)
            } else {
                null
            }

            val id = obj.str("id").ifBlank { "${stateKey}_${name.lowercase()}_$idx" }

            PpsCenterItem(
                id = id,
                name = name,
                state = formatStateDisplay(rawState).ifBlank { rawState },
                stateKey = stateKey,
                district = district,
                mukim = mukim,
                disasterType = disaster,
                isFlood = isFlood,
                victims = victims,
                families = families,
                capacityPercent = capacity,
                lat = lat,
                lon = lon,
                distanceFromUserKm = distKm
            )
        }
    }

    private fun parseRiverForecast(
        payload: String?,
        locationLabel: String,
        lat: Double,
        lon: Double,
        status: DataFeedStatus
    ): RiverDischargeForecast? {
        if (payload.isNullOrBlank()) return null
        val root = runCatching { json.parseToJsonElement(payload) as? JsonObject }.getOrNull()
            ?: return null
        val daily = root["daily"] as? JsonObject ?: return null
        val times = daily["time"] as? JsonArray ?: return null
        val discharges = daily["river_discharge"] as? JsonArray ?: return null

        val count = minOf(times.size, discharges.size)
        val days = mutableListOf<RiverDischargeDay>()
        for (i in 0 until count) {
            val dt = (times[i] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            val valElem = discharges[i]
            if (dt.isBlank() || valElem is JsonNull) continue
            val m3s = (valElem as? JsonPrimitive)?.doubleOrNull ?: continue
            if (m3s.isNaN() || m3s.isInfinite()) continue
            days.add(RiverDischargeDay(date = dt, dischargeM3s = m3s.coerceAtLeast(0.0)))
        }

        if (days.isEmpty()) return null

        val todayVal = days.first().dischargeM3s
        val peak = days.maxByOrNull { it.dischargeM3s }
        val lastVal = days.last().dischargeM3s

        val trend = when {
            days.size < 2 -> RiverTrendDirection.STABLE
            peak != null && todayVal > 0.0 && peak.dischargeM3s >= todayVal * 1.15 && peak.date != days.first().date ->
                RiverTrendDirection.RISING
            todayVal > 0.0 && lastVal <= todayVal * 0.85 ->
                RiverTrendDirection.FALLING
            todayVal == 0.0 && (peak?.dischargeM3s ?: 0.0) > 0.1 ->
                RiverTrendDirection.RISING
            else -> RiverTrendDirection.STABLE
        }

        return RiverDischargeForecast(
            locationLabel = locationLabel,
            lat = lat,
            lon = lon,
            days = days,
            todayDischargeM3s = todayVal,
            peakDischargeM3s = peak?.dischargeM3s,
            peakDate = peak?.date.orEmpty(),
            trendDirection = trend,
            status = status
        )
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

    private fun JsonObject.str(key: String): String {
        val el = this[key] ?: return ""
        if (el is JsonNull) return ""
        return (el as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
    }

    private fun JsonObject.intVal(key: String): Int? {
        val p = this[key] as? JsonPrimitive ?: return null
        if (p is JsonNull) return null
        return p.intOrNull
            ?: p.doubleOrNull?.toInt()
            ?: p.contentOrNull?.trim()?.replace(",", "")?.toDoubleOrNull()?.toInt()
    }

    private fun JsonObject.doubleVal(key: String): Double? {
        val p = this[key] as? JsonPrimitive ?: return null
        if (p is JsonNull) return null
        return p.doubleOrNull
            ?: p.contentOrNull?.trim()?.replace(",", "")?.toDoubleOrNull()
    }
}
