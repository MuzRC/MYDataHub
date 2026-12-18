package com.muzrc.mydatahub.data.fuel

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

class FuelRepository(
    private val apiClient: DataGovApiClient
) {

    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val BUCKET_CATALOGUE = "data-catalogue"
        private const val CACHE_KEY_FUEL = "fuelprice_latest_120"
        private const val TTL_FUEL_MS = 12L * 60L * 60L * 1000L // 12 hours
    }

    suspend fun loadFuelPrices(forceRefresh: Boolean = false): FuelPriceBundle = withContext(Dispatchers.IO) {
        val res = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=fuelprice&sort=-date&limit=120",
            bucket = BUCKET_CATALOGUE,
            cacheKey = CACHE_KEY_FUEL,
            ttlMs = TTL_FUEL_MS,
            forceRefresh = forceRefresh,
            cacheEmptyPayload = false
        )

        val status = when (res) {
            is ApiFetchResult.Fresh -> DataFeedStatus.Fresh(
                DataGovApiClient.formatTimestamp(res.fetchedAtEpochMs)
            )
            is ApiFetchResult.FromCache -> DataFeedStatus.Cached(
                updatedLabel = DataGovApiClient.formatTimestamp(res.savedAtEpochMs),
                rateLimited = res.rateLimited
            )
            is ApiFetchResult.Error -> DataFeedStatus.Error(res.message)
        }

        val payload = when (res) {
            is ApiFetchResult.Fresh -> res.payload
            is ApiFetchResult.FromCache -> res.payload
            is ApiFetchResult.Error -> null
        }

        if (payload.isNullOrBlank()) {
            return@withContext FuelPriceBundle(
                latest = null,
                weeklyDelta = FuelDelta(null, null, null, null),
                historyAscending = emptyList(),
                status = status
            )
        }

        parseFuelBundle(payload, status)
    }

    private fun parseFuelBundle(payload: String, status: DataFeedStatus): FuelPriceBundle {
        val array = parseJsonArray(payload)
            ?: return FuelPriceBundle(null, FuelDelta(null, null, null, null), emptyList(), status)

        val levelRecords = mutableListOf<FuelPriceRecord>()
        val changeByDate = mutableMapOf<String, FuelDelta>()

        for (el in array) {
            val obj = el as? JsonObject ?: continue
            val date = obj.str("date")
            if (date.isBlank()) continue
            val seriesType = obj.str("series_type").lowercase()

            val ron95 = obj.doubleVal("ron95")
            val ron97 = obj.doubleVal("ron97")
            val diesel = obj.doubleVal("diesel")
            val dieselEast = obj.doubleVal("diesel_eastmsia")
            val ron95Budi = obj.doubleVal("ron95_budi95")
            val ron95Skps = obj.doubleVal("ron95_skps")
            val dieselBudi = obj.doubleVal("diesel_budi")
            val dieselSkds = obj.doubleVal("diesel_skds")

            if (seriesType == "change_weekly") {
                changeByDate[date] = FuelDelta(
                    ron95Delta = ron95,
                    ron97Delta = ron97,
                    dieselPeninsularDelta = diesel,
                    dieselEastMsiaDelta = dieselEast,
                    ron95Budi95Delta = ron95Budi,
                    dieselBudiDelta = dieselBudi
                )
            } else {
                levelRecords.add(
                    FuelPriceRecord(
                        date = date,
                        ron95 = ron95,
                        ron97 = ron97,
                        dieselPeninsular = diesel,
                        dieselEastMsia = dieselEast,
                        ron95Budi95 = ron95Budi,
                        ron95Skps = ron95Skps,
                        dieselBudi = dieselBudi,
                        dieselSkds = dieselSkds
                    )
                )
            }
        }

        val ascending = levelRecords
            .distinctBy { it.date }
            .sortedBy { it.date }

        val latest = ascending.lastOrNull()
        val previous = if (ascending.size >= 2) ascending[ascending.size - 2] else null

        val officialDelta = latest?.let { changeByDate[it.date] }
        val resolvedDelta = officialDelta ?: FuelDelta(
            ron95Delta = diff(latest?.ron95, previous?.ron95),
            ron97Delta = diff(latest?.ron97, previous?.ron97),
            dieselPeninsularDelta = diff(latest?.dieselPeninsular, previous?.dieselPeninsular),
            dieselEastMsiaDelta = diff(latest?.dieselEastMsia, previous?.dieselEastMsia),
            ron95Budi95Delta = diff(latest?.ron95Budi95, previous?.ron95Budi95),
            dieselBudiDelta = diff(latest?.dieselBudi, previous?.dieselBudi)
        )

        return FuelPriceBundle(
            latest = latest,
            weeklyDelta = resolvedDelta,
            historyAscending = ascending,
            status = status
        )
    }

    private fun diff(curr: Double?, prev: Double?): Double? {
        if (curr == null || prev == null) return null
        return curr - prev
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

    private fun JsonObject.doubleVal(key: String): Double? =
        (this[key] as? JsonPrimitive)?.doubleOrNull
}
