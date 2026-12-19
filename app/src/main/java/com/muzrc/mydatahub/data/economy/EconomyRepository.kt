package com.muzrc.mydatahub.data.economy

import com.muzrc.mydatahub.BuildConfig
import com.muzrc.mydatahub.core.cache.LocalCacheManager
import com.muzrc.mydatahub.core.nativebridge.RustCore
import com.muzrc.mydatahub.core.network.ApiFetchResult
import com.muzrc.mydatahub.core.network.DataGovApiClient
import com.muzrc.mydatahub.core.network.HttpClientProvider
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
import okhttp3.Request

class EconomyRepository(
    private val apiClient: DataGovApiClient,
    private val cacheManager: LocalCacheManager
) {

    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val BNM_BASE = "https://api.bnm.gov.my/public"
        private const val BNM_ACCEPT = "application/vnd.BNM.API.v1+json"
        private const val BUCKET_BNM = "bnm"
        private const val BUCKET_OPENDOSM = "opendosm"
        private const val BUCKET_CATALOGUE = "data-catalogue"

        private const val TTL_FX_MS = 2L * 60L * 60L * 1000L        // 2 hours
        private const val TTL_FX_HIST_MS = 6L * 60L * 60L * 1000L   // 6 hours (daily closing rates)
        private const val TTL_MACRO_MS = 24L * 60L * 60L * 1000L    // 24 hours
        private const val TTL_EPF_MS = 7L * 24L * 60L * 60L * 1000L // 7 days (annual dataset)

        private val POPULAR_ORDER = listOf(
            "USD", "SGD", "GBP", "EUR", "JPY", "AUD", "CNY", "RMB",
            "THB", "IDR", "BND", "SAR", "KRW", "HKD", "CAD", "CHF", "NZD"
        )
        private val META_COLUMNS = setOf("date", "series", "rate_type", "indicator")
    }

    suspend fun loadEconomyBundle(forceRefresh: Boolean = false): EconomyBundle = withContext(Dispatchers.IO) {
        // 1. Exchange Rates (Primary: BNM Open API)
        val bnmFxRes = fetchBnmJson(
            url = "$BNM_BASE/exchange-rate",
            cacheKey = "bnm_fx_latest",
            ttlMs = TTL_FX_MS,
            forceRefresh = forceRefresh
        )
        var currencies = parseBnmFx(extractPayload(bnmFxRes))
        var primaryStatus = toStatus(bnmFxRes)

        // 1b. Daily FX Historical Middle Rates (1 call covers all 27 currencies for 90 trading days + fallback)
        val fxHistRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=exchangerates_daily_1200&filter=middle@rate_type&sort=-date&limit=90",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "datagov_fx_history_middle_90",
            ttlMs = TTL_FX_HIST_MS,
            forceRefresh = forceRefresh,
            cacheEmptyPayload = false
        )
        val fxHistPayload = extractPayload(fxHistRes)
        val fxHistoryByCode = parseFxHistory(fxHistPayload)

        // Reuse history payload as zero-extra-call fallback if BNM is unavailable
        if (currencies.isEmpty() && !fxHistPayload.isNullOrBlank()) {
            currencies = parseDataGovFx(fxHistPayload)
            primaryStatus = toStatus(fxHistRes)
        }

        // 2. BNM Overnight Policy Rate (OPR)
        val oprRes = fetchBnmJson(
            url = "$BNM_BASE/opr",
            cacheKey = "bnm_opr_latest",
            ttlMs = TTL_MACRO_MS,
            forceRefresh = forceRefresh
        )
        val opr = parseBnmOpr(extractPayload(oprRes))

        // 3. OpenDOSM CPI Core (National Inflation Index)
        val cpiRes = apiClient.getJson(
            endpointPathAndQuery = "/opendosm?id=cpi_core&filter=overall@division&sort=-date&limit=36",
            bucket = BUCKET_OPENDOSM,
            cacheKey = "opendosm_cpi_core_36",
            ttlMs = TTL_MACRO_MS,
            forceRefresh = forceRefresh,
            cacheEmptyPayload = false
        )
        val cpiSeries = parseCpiSeries(extractPayload(cpiRes))
        val cpiYoY = computeYoYInflation(cpiSeries)

        // 4. OpenDOSM State Inflation (cpi_state_inflation — 16 states x ~12 recent months in 1 call)
        val stateCpiRes = apiClient.getJson(
            endpointPathAndQuery = "/opendosm?id=cpi_state_inflation&filter=overall@division&sort=-date&limit=200",
            bucket = BUCKET_OPENDOSM,
            cacheKey = "opendosm_cpi_state_overall_200",
            ttlMs = TTL_MACRO_MS,
            forceRefresh = forceRefresh,
            cacheEmptyPayload = false
        )
        val stateInflationAll = parseStateInflation(extractPayload(stateCpiRes))
        val latestStateDate = stateInflationAll.maxOfOrNull { it.date }.orEmpty()
        val latestStateList = buildLatestStateInflationSnapshot(stateInflationAll)

        // 5. OpenDOSM Labour Force Survey (Monthly unemployment & participation)
        val lfsRes = apiClient.getJson(
            endpointPathAndQuery = "/opendosm?id=lfs_month&sort=-date&limit=36",
            bucket = BUCKET_OPENDOSM,
            cacheKey = "opendosm_lfs_month_36",
            ttlMs = TTL_MACRO_MS,
            forceRefresh = forceRefresh,
            cacheEmptyPayload = false
        )
        val labourSeries = parseLabourSeries(extractPayload(lfsRes))

        // 6. Data Catalogue EPF Dividend History (Conventional & Shariah)
        val epfRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=epf_dividend&sort=-date&limit=25",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "datagov_epf_dividend_25",
            ttlMs = TTL_EPF_MS,
            forceRefresh = forceRefresh,
            cacheEmptyPayload = false
        )
        val epfDividends = parseEpfDividends(extractPayload(epfRes))

        if (primaryStatus is DataFeedStatus.Error) {
            primaryStatus = when {
                fxHistoryByCode.isNotEmpty() -> toStatus(fxHistRes)
                cpiSeries.isNotEmpty() -> toStatus(cpiRes)
                stateInflationAll.isNotEmpty() -> toStatus(stateCpiRes)
                labourSeries.isNotEmpty() -> toStatus(lfsRes)
                epfDividends.isNotEmpty() -> toStatus(epfRes)
                else -> primaryStatus
            }
        }

        val fxDate = currencies.firstOrNull()?.date.orEmpty()

        EconomyBundle(
            currencies = currencies,
            fxDate = fxDate,
            fxHistoryByCode = fxHistoryByCode,
            opr = opr,
            cpiSeriesAscending = cpiSeries,
            cpiYoYPercent = cpiYoY,
            stateInflationLatestDate = latestStateDate,
            stateInflationLatestByState = latestStateList,
            stateInflationAllAscending = stateInflationAll,
            epfDividendsAscending = epfDividends,
            labourSeriesAscending = labourSeries,
            status = primaryStatus
        )
    }

    private suspend fun fetchBnmJson(
        url: String,
        cacheKey: String,
        ttlMs: Long,
        forceRefresh: Boolean
    ): ApiFetchResult {
        val cached = cacheManager.get(cacheKey)
        if (!forceRefresh && cached != null && !cached.isExpired) {
            return ApiFetchResult.FromCache(cached.payload, cached.savedAtEpochMs, rateLimited = false)
        }

        val waitMs = RustCore.checkRateLimit(BUCKET_BNM, maxPerMinute = 30)
        if (waitMs > 0L) {
            return if (cached != null) {
                ApiFetchResult.FromCache(cached.payload, cached.savedAtEpochMs, rateLimited = true)
            } else {
                ApiFetchResult.Error("Had kadar BNM API dicapai.", isRateLimited = true)
            }
        }

        val req = Request.Builder()
            .url(url)
            .header("Accept", BNM_ACCEPT)
            .header("User-Agent", "MYDataHub-Android/${BuildConfig.VERSION_NAME}")
            .build()

        return runCatching {
            HttpClientProvider.apiClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    if (cached != null) {
                        return ApiFetchResult.FromCache(cached.payload, cached.savedAtEpochMs, offlineFallback = true)
                    }
                    return ApiFetchResult.Error("BNM HTTP ${resp.code}")
                }
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) {
                    if (cached != null) {
                        return ApiFetchResult.FromCache(cached.payload, cached.savedAtEpochMs, offlineFallback = true)
                    }
                    return ApiFetchResult.Error("Respons BNM kosong.")
                }
                cacheManager.put(cacheKey, body, ttlMs)
                ApiFetchResult.Fresh(body, System.currentTimeMillis())
            }
        }.getOrElse { err ->
            if (cached != null) {
                ApiFetchResult.FromCache(cached.payload, cached.savedAtEpochMs, offlineFallback = true)
            } else {
                ApiFetchResult.Error(err.message ?: "Ralat rangkaian BNM")
            }
        }
    }

    private fun parseBnmFx(payload: String?): List<CurrencyRateItem> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        val items = arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val code = obj.str("currency_code").uppercase()
            if (code.isBlank()) return@mapNotNull null
            val unit = obj.intVal("unit") ?: 1
            val rateObj = obj["rate"] as? JsonObject ?: return@mapNotNull null
            val mid = rateObj.doubleVal("middle_rate") ?: return@mapNotNull null
            val buy = rateObj.doubleVal("buying_rate")
            val sell = rateObj.doubleVal("selling_rate")
            val date = rateObj.str("date")
            CurrencyRateItem(
                code = code,
                unit = unit,
                buyingRate = buy,
                sellingRate = sell,
                middleRate = mid,
                date = date
            )
        }
        return sortCurrencies(items)
    }

    private fun parseFxHistory(payload: String?): Map<String, List<FxHistoryPoint>> {
        if (payload.isNullOrBlank()) return emptyMap()
        val arr = parseJsonArray(payload) ?: return emptyMap()
        val grouped = LinkedHashMap<String, MutableList<FxHistoryPoint>>()

        for (el in arr) {
            val obj = el as? JsonObject ?: continue
            val date = obj.str("date")
            if (date.isBlank()) continue
            val rateType = obj.str("rate_type").lowercase()
            if (rateType.isNotBlank() && rateType != "middle") continue

            for ((k, v) in obj) {
                val keyLower = k.lowercase()
                if (keyLower in META_COLUMNS) continue
                val rateVal = (v as? JsonPrimitive)?.doubleOrNull ?: continue
                if (rateVal <= 0.0) continue
                val code = keyLower.removePrefix("myr_").uppercase()
                if (code.length == 3 && code.all { it.isLetter() }) {
                    grouped.getOrPut(code) { mutableListOf() }
                        .add(FxHistoryPoint(date = date, ratePerOne = rateVal))
                }
            }
        }

        return grouped.mapValues { (_, list) ->
            list.distinctBy { it.date }.sortedBy { it.date }
        }
    }

    private fun parseDataGovFx(payload: String?): List<CurrencyRateItem> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        val latestObj = arr.firstOrNull { el ->
            val obj = el as? JsonObject ?: return@firstOrNull false
            val rt = obj.str("rate_type").lowercase()
            rt.isBlank() || rt == "middle"
        } as? JsonObject ?: arr.firstOrNull() as? JsonObject ?: return emptyList()

        val date = latestObj.str("date")
        val list = mutableListOf<CurrencyRateItem>()

        for ((k, v) in latestObj) {
            val keyLower = k.lowercase()
            if (keyLower in META_COLUMNS) continue
            val rateVal = (v as? JsonPrimitive)?.doubleOrNull ?: continue
            if (rateVal <= 0.0) continue
            val cleaned = keyLower.removePrefix("myr_").uppercase()
            val explicit100 = cleaned.startsWith("100")
            val code = cleaned.removePrefix("100").take(3)
            if (code.length == 3 && code.all { it.isLetter() }) {
                val unit = if (explicit100 || rateVal < 0.25) 100 else 1
                val displayRate = if (!explicit100 && unit == 100) rateVal * 100.0 else rateVal
                list.add(
                    CurrencyRateItem(
                        code = code,
                        unit = unit,
                        buyingRate = null,
                        sellingRate = null,
                        middleRate = displayRate,
                        date = date
                    )
                )
            }
        }
        return sortCurrencies(list)
    }

    private fun sortCurrencies(items: List<CurrencyRateItem>): List<CurrencyRateItem> {
        return items.sortedWith(
            compareBy<CurrencyRateItem> {
                val idx = POPULAR_ORDER.indexOf(it.code)
                if (idx >= 0) idx else 999
            }.thenBy { it.code }
        )
    }

    private fun parseBnmOpr(payload: String?): OprInfo? {
        if (payload.isNullOrBlank()) return null
        val root = runCatching { json.parseToJsonElement(payload) as? JsonObject }.getOrNull() ?: return null
        val dataEl = root["data"] ?: return null
        val obj = when (dataEl) {
            is JsonObject -> dataEl
            is JsonArray -> dataEl.firstOrNull() as? JsonObject
            else -> null
        } ?: return null

        val rate = obj.doubleVal("new_opr_level") ?: obj.doubleVal("opr") ?: return null
        val date = obj.str("date")
        val change = obj.doubleVal("change_in_opr")
        return OprInfo(
            ratePercent = rate,
            effectiveDate = date,
            changeBps = change
        )
    }

    private fun parseCpiSeries(payload: String?): List<CpiPoint> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val date = obj.str("date")
            val value = obj.doubleVal("index") ?: obj.doubleVal("cpi") ?: return@mapNotNull null
            if (date.isBlank()) return@mapNotNull null
            CpiPoint(date = date, indexValue = value)
        }.distinctBy { it.date }.sortedBy { it.date }
    }

    private fun parseStateInflation(payload: String?): List<StateInflationPoint> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val date = obj.str("date")
            val state = obj.str("state")
            if (date.isBlank() || state.isBlank()) return@mapNotNull null
            val yoy = obj.doubleVal("inflation_yoy")
            val mom = obj.doubleVal("inflation_mom")
            if (yoy == null && mom == null) return@mapNotNull null
            StateInflationPoint(
                date = date,
                state = state,
                yoyPercent = yoy,
                momPercent = mom
            )
        }.distinctBy { "${it.date}|${it.state}" }
            .sortedWith(compareBy<StateInflationPoint> { it.date }.thenBy { it.state })
    }

    private fun buildLatestStateInflationSnapshot(allAscending: List<StateInflationPoint>): List<StateInflationPoint> {
        if (allAscending.isEmpty()) return emptyList()
        val latestPerState = allAscending
            .groupBy { EconomyBundle.normalizeStateKey(it.state) }
            .mapNotNull { (_, rows) -> rows.maxByOrNull { it.date } }
        return latestPerState.sortedWith(
            compareByDescending<StateInflationPoint> { it.yoyPercent ?: Double.NEGATIVE_INFINITY }
                .thenBy { it.state }
        )
    }

    private fun parseEpfDividends(payload: String?): List<EpfDividendPoint> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val date = obj.str("date")
            val conv = obj.doubleVal("conventional") ?: return@mapNotNull null
            if (date.isBlank()) return@mapNotNull null
            val shariah = obj.doubleVal("shariah")
            val year = date.take(4)
            EpfDividendPoint(
                year = year,
                date = date,
                conventionalPercent = conv,
                shariahPercent = shariah
            )
        }.distinctBy { it.year }.sortedBy { it.date }
    }

    private fun computeYoYInflation(ascending: List<CpiPoint>): Double? {
        if (ascending.size < 13) return null
        val latest = ascending.last()
        val yearAgo = ascending[ascending.size - 13]
        if (yearAgo.indexValue <= 0.0) return null
        return ((latest.indexValue - yearAgo.indexValue) / yearAgo.indexValue) * 100.0
    }

    private fun parseLabourSeries(payload: String?): List<LabourPoint> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val date = obj.str("date")
            if (date.isBlank()) return@mapNotNull null
            val uRate = obj.doubleVal("u_rate")
            val pRate = obj.doubleVal("p_rate")
            val emp = obj.doubleVal("lf_employed")
            val unemp = obj.doubleVal("lf_unemployed")
            if (uRate == null && pRate == null && emp == null) return@mapNotNull null
            LabourPoint(
                date = date,
                unemploymentRate = uRate,
                participationRate = pRate,
                employedThousands = emp,
                unemployedThousands = unemp
            )
        }.distinctBy { it.date }.sortedBy { it.date }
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
