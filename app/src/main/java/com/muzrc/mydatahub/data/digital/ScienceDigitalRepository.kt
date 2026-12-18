package com.muzrc.mydatahub.data.digital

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
import java.net.URLEncoder

class ScienceDigitalRepository(
    private val apiClient: DataGovApiClient
) {

    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val BUCKET_CATALOGUE = "data-catalogue"
        private const val BUCKET_OPENDOSM = "opendosm"
        private const val TTL_DIGITAL_MS = 7L * 24L * 60L * 60L * 1000L // 7 days
    }

    suspend fun loadDigitalAccessBundle(
        forceRefresh: Boolean = false
    ): DigitalAccessBundle = withContext(Dispatchers.IO) {
        // Try official Household ICT Access dataset on data-catalogue, fallback to opendosm
        var res = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=hh_access_ict&sort=-date&limit=120",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "digital_hh_access_ict_120",
            ttlMs = TTL_DIGITAL_MS,
            forceRefresh = forceRefresh
        )
        var parsed = parseIctPayload(extractPayload(res))

        if (parsed.second.isEmpty()) {
            val altRes = apiClient.getJson(
                endpointPathAndQuery = "/opendosm?id=hh_access_ict&sort=-date&limit=120",
                bucket = BUCKET_OPENDOSM,
                cacheKey = "digital_opendosm_ict_120",
                ttlMs = TTL_DIGITAL_MS,
                forceRefresh = forceRefresh
            )
            val altParsed = parseIctPayload(extractPayload(altRes))
            if (altParsed.second.isNotEmpty()) {
                res = altRes
                parsed = altParsed
            }
        }

        val (year, indicators) = parsed
        val internet = indicators.firstOrNull { it.indicatorKey.contains("internet", true) }?.percentage
        val mobile = indicators.firstOrNull {
            it.indicatorKey.contains("mobile", true) || it.indicatorKey.contains("telefon", true)
        }?.percentage
        val computer = indicators.firstOrNull {
            it.indicatorKey.contains("computer", true) || it.indicatorKey.contains("komputer", true)
        }?.percentage
        val broadband = indicators.firstOrNull {
            it.indicatorKey.contains("broadband", true) || it.indicatorKey.contains("jalur", true)
        }?.percentage

        DigitalAccessBundle(
            latestYear = year,
            internetAccessPct = internet,
            mobilePhonePct = mobile,
            computerAccessPct = computer,
            broadbandPct = broadband,
            indicators = indicators,
            status = toStatus(res)
        )
    }

    suspend fun loadLookupDictionary(
        type: LookupCodeType,
        query: String = "",
        forceRefresh: Boolean = false
    ): LookupDictionaryBundle = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        val datasetId = if (type == LookupCodeType.MSIC) "msic" else "mcoicop"
        val endpoint = if (cleanQuery.isNotBlank()) {
            val enc = URLEncoder.encode(cleanQuery, "UTF-8")
            "/data-catalogue?id=$datasetId&contains=$enc@description&limit=120"
        } else {
            "/data-catalogue?id=$datasetId&limit=150"
        }
        val cacheKey = "lookup_${datasetId}_${cleanQuery.lowercase().take(24)}"

        val res = apiClient.getJson(
            endpointPathAndQuery = endpoint,
            bucket = BUCKET_CATALOGUE,
            cacheKey = cacheKey,
            ttlMs = TTL_DIGITAL_MS,
            forceRefresh = forceRefresh
        )

        val remoteEntries = parseLookupEntries(extractPayload(res), type)
        if (remoteEntries.isNotEmpty()) {
            return@withContext LookupDictionaryBundle(
                type = type,
                entries = remoteEntries,
                fromBuiltInReference = false,
                status = toStatus(res)
            )
        }

        // Curated offline Malaysian MSIC / MCOICOP reference fallback so Kamus Data is always useful
        val fallbackAll = if (type == LookupCodeType.MSIC) BUILTIN_MSIC else BUILTIN_MCOICOP
        val filteredFallback = if (cleanQuery.isBlank()) {
            fallbackAll
        } else {
            val terms = cleanQuery.lowercase().split(" ").filter { it.isNotBlank() }
            fallbackAll.filter { entry ->
                val hay = "${entry.code} ${entry.titleBm} ${entry.titleEn} ${entry.groupLabel}".lowercase()
                terms.all { hay.contains(it) }
            }
        }

        LookupDictionaryBundle(
            type = type,
            entries = filteredFallback,
            fromBuiltInReference = true,
            status = DataFeedStatus.Cached(
                updatedLabel = "Rujukan MSIC/MCOICOP DOSM",
                rateLimited = false
            )
        )
    }

    private fun parseIctPayload(payload: String?): Pair<String, List<IctIndicatorStat>> {
        if (payload.isNullOrBlank()) return "" to emptyList()
        val arr = parseJsonArray(payload) ?: return "" to emptyList()
        val rows = arr.mapNotNull { it as? JsonObject }
        val latestDate = rows.mapNotNull { it.str("date").ifBlank { null } }.maxOrNull().orEmpty()
        val latestRows = if (latestDate.isNotBlank()) rows.filter { it.str("date") == latestDate } else rows

        val out = mutableListOf<IctIndicatorStat>()
        for (obj in latestRows) {
            // Format A: long table with indicator / access / item + proportion / value
            val ind = obj.str("access")
                .ifBlank { obj.str("indicator") }
                .ifBlank { obj.str("ict") }
                .ifBlank { obj.str("type") }
            val prop = obj.doubleVal("proportion")
                ?: obj.doubleVal("percentage")
                ?: obj.doubleVal("value")

            if (ind.isNotBlank() && prop != null) {
                out.add(IctIndicatorStat(indicatorKey = ind, percentage = prop, year = latestDate.take(4)))
            } else {
                // Format B: wide table with numeric columns like internet, mobile_phone, computer, etc.
                for ((k, v) in obj) {
                    val kl = k.lowercase()
                    if (kl == "date" || kl == "state" || kl == "strata") continue
                    val num = (v as? JsonPrimitive)?.doubleOrNull ?: continue
                    if (num in 0.0..100.0) {
                        out.add(IctIndicatorStat(indicatorKey = k, percentage = num, year = latestDate.take(4)))
                    }
                }
            }
        }

        val distinct = out
            .distinctBy { it.indicatorKey.lowercase() }
            .sortedByDescending { it.percentage }
        return latestDate.take(4) to distinct
    }

    private fun parseLookupEntries(payload: String?, type: LookupCodeType): List<LookupCodeEntry> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()
        val out = mutableListOf<LookupCodeEntry>()
        for (el in arr) {
            val obj = el as? JsonObject ?: continue
            val code = obj.str("msic")
                .ifBlank { obj.str("mcoicop") }
                .ifBlank { obj.str("code") }
                .ifBlank { obj.str("id") }
            val descEn = obj.str("description_en")
                .ifBlank { obj.str("description") }
                .ifBlank { obj.str("desc_en") }
                .ifBlank { obj.str("name") }
            val descBm = obj.str("description_bm")
                .ifBlank { obj.str("desc_bm") }
                .ifBlank { descEn }
            val grp = obj.str("section")
                .ifBlank { obj.str("division") }
                .ifBlank { obj.str("group") }
            if (code.isBlank() || (descEn.isBlank() && descBm.isBlank())) continue
            out.add(
                LookupCodeEntry(
                    code = code,
                    titleBm = descBm,
                    titleEn = descEn.ifBlank { descBm },
                    groupLabel = grp,
                    type = type
                )
            )
        }
        return out.distinctBy { it.code }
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

    private val BUILTIN_MSIC = listOf(
        LookupCodeEntry("A", "Pertanian, Perhutanan dan Perikanan", "Agriculture, Forestry and Fishing", "Seksyen A", LookupCodeType.MSIC),
        LookupCodeEntry("01261", "Penanaman kelapa sawit (estet)", "Growing of oil palm (estate)", "Seksyen A • Pertanian", LookupCodeType.MSIC),
        LookupCodeEntry("01262", "Penanaman kelapa sawit (pekebun kecil)", "Growing of oil palm (smallholdings)", "Seksyen A • Pertanian", LookupCodeType.MSIC),
        LookupCodeEntry("10401", "Pembuatan minyak kelapa sawit mentah (CPO)", "Manufacture of crude palm oil", "Seksyen C • Pembuatan", LookupCodeType.MSIC),
        LookupCodeEntry("10402", "Pembuatan minyak kelapa sawit bertapis", "Manufacture of refined palm oil", "Seksyen C • Pembuatan", LookupCodeType.MSIC),
        LookupCodeEntry("B", "Perlombongan dan Pengkuarian", "Mining and Quarrying", "Seksyen B", LookupCodeType.MSIC),
        LookupCodeEntry("C", "Pembuatan", "Manufacturing", "Seksyen C", LookupCodeType.MSIC),
        LookupCodeEntry("26101", "Pembuatan peranti semikonduktor", "Manufacture of semiconductor devices", "Seksyen C • Elektronik", LookupCodeType.MSIC),
        LookupCodeEntry("D", "Bekalan Elektrik, Gas, Wap dan Penyaman Udara", "Electricity, Gas, Steam and Air Conditioning Supply", "Seksyen D", LookupCodeType.MSIC),
        LookupCodeEntry("E", "Bekalan Air, Pembetungan & Pengurusan Sisa", "Water Supply, Sewerage & Waste Management", "Seksyen E", LookupCodeType.MSIC),
        LookupCodeEntry("F", "Pembinaan", "Construction", "Seksyen F", LookupCodeType.MSIC),
        LookupCodeEntry("G", "Perdagangan Borong dan Runcit; Pembaikan Kenderaan", "Wholesale and Retail Trade; Repair of Motor Vehicles", "Seksyen G", LookupCodeType.MSIC),
        LookupCodeEntry("47111", "Kedai runcit dan pasar mini", "Provision stores & mini markets", "Seksyen G • Runcit", LookupCodeType.MSIC),
        LookupCodeEntry("H", "Pengangkutan dan Penyimpanan", "Transportation and Storage", "Seksyen H", LookupCodeType.MSIC),
        LookupCodeEntry("I", "Penginapan dan Aktiviti Perkhidmatan Makanan", "Accommodation and Food Service Activities", "Seksyen I", LookupCodeType.MSIC),
        LookupCodeEntry("56101", "Restoran dan perkhidmatan makanan", "Restaurants and mobile food service", "Seksyen I • Makanan", LookupCodeType.MSIC),
        LookupCodeEntry("J", "Maklumat dan Komunikasi", "Information and Communication", "Seksyen J", LookupCodeType.MSIC),
        LookupCodeEntry("62010", "Aktiviti pengaturcaraan komputer", "Computer programming activities", "Seksyen J • Digital", LookupCodeType.MSIC),
        LookupCodeEntry("63111", "Pemprosesan data dan pengehosan", "Data processing and hosting", "Seksyen J • Digital", LookupCodeType.MSIC),
        LookupCodeEntry("K", "Aktiviti Kewangan dan Insurans/Takaful", "Financial and Insurance/Takaful Activities", "Seksyen K", LookupCodeType.MSIC),
        LookupCodeEntry("M", "Aktiviti Profesional, Saintifik dan Teknikal", "Professional, Scientific and Technical Activities", "Seksyen M", LookupCodeType.MSIC),
        LookupCodeEntry("N", "Aktiviti Pentadbiran dan Khidmat Sokongan", "Administrative and Support Service Activities", "Seksyen N", LookupCodeType.MSIC),
        LookupCodeEntry("80100", "Aktiviti keselamatan swasta", "Private security activities", "Seksyen N • Keselamatan", LookupCodeType.MSIC),
        LookupCodeEntry("P", "Pendidikan", "Education", "Seksyen P", LookupCodeType.MSIC),
        LookupCodeEntry("Q", "Kesihatan Kemanusiaan dan Kerja Sosial", "Human Health and Social Work Activities", "Seksyen Q", LookupCodeType.MSIC)
    )

    private val BUILTIN_MCOICOP = listOf(
        LookupCodeEntry("01", "Makanan dan Minuman Bukan Alkohol", "Food and Non-Alcoholic Beverages", "Kumpulan 01", LookupCodeType.MCOICOP),
        LookupCodeEntry("0111", "Beras, roti dan bijirin lain", "Rice, bread and other cereals", "Kumpulan 01 • Makanan", LookupCodeType.MCOICOP),
        LookupCodeEntry("0112", "Daging dan ayam itik", "Meat and poultry", "Kumpulan 01 • Makanan", LookupCodeType.MCOICOP),
        LookupCodeEntry("0113", "Ikan dan makanan laut", "Fish and seafood", "Kumpulan 01 • Makanan", LookupCodeType.MCOICOP),
        LookupCodeEntry("0114", "Susu, keju dan telur", "Milk, cheese and eggs", "Kumpulan 01 • Makanan", LookupCodeType.MCOICOP),
        LookupCodeEntry("0115", "Minyak masak dan lemak", "Cooking oils and fats", "Kumpulan 01 • Makanan", LookupCodeType.MCOICOP),
        LookupCodeEntry("0117", "Sayur-sayuran", "Vegetables", "Kumpulan 01 • Makanan", LookupCodeType.MCOICOP),
        LookupCodeEntry("03", "Pakaian dan Kasut", "Clothing and Footwear", "Kumpulan 03", LookupCodeType.MCOICOP),
        LookupCodeEntry("04", "Perumahan, Air, Elektrik, Gas & Bahan Api Lain", "Housing, Water, Electricity, Gas & Other Fuels", "Kumpulan 04", LookupCodeType.MCOICOP),
        LookupCodeEntry("0441", "Bekalan air kediaman", "Residential water supply", "Kumpulan 04 • Utiliti", LookupCodeType.MCOICOP),
        LookupCodeEntry("0451", "Bekalan elektrik", "Electricity supply", "Kumpulan 04 • Utiliti", LookupCodeType.MCOICOP),
        LookupCodeEntry("05", "Hiasan, Perkakasan & Penyelenggaraan Isi Rumah", "Furnishings, Household Equipment & Maintenance", "Kumpulan 05", LookupCodeType.MCOICOP),
        LookupCodeEntry("06", "Kesihatan", "Health", "Kumpulan 06", LookupCodeType.MCOICOP),
        LookupCodeEntry("07", "Pengangkutan", "Transport", "Kumpulan 07", LookupCodeType.MCOICOP),
        LookupCodeEntry("0722", "Bahan api dan pelincir kenderaan persendirian", "Fuels and lubricants for personal transport", "Kumpulan 07 • Pengangkutan", LookupCodeType.MCOICOP),
        LookupCodeEntry("08", "Komunikasi dan Maklumat", "Information and Communication", "Kumpulan 08", LookupCodeType.MCOICOP),
        LookupCodeEntry("09", "Rekreasi, Sukan dan Kebudayaan", "Recreation, Sport and Culture", "Kumpulan 09", LookupCodeType.MCOICOP),
        LookupCodeEntry("10", "Pendidikan", "Education", "Kumpulan 10", LookupCodeType.MCOICOP),
        LookupCodeEntry("11", "Restoran dan Perkhidmatan Penginapan", "Restaurants and Accommodation Services", "Kumpulan 11", LookupCodeType.MCOICOP),
        LookupCodeEntry("12", "Insurans dan Perkhidmatan Kewangan", "Insurance and Financial Services", "Kumpulan 12", LookupCodeType.MCOICOP)
    )
}
