package com.muzrc.mydatahub.data.vehicles

import android.content.Context
import com.muzrc.mydatahub.BuildConfig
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
import kotlinx.serialization.json.longOrNull
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.time.Year

class VehiclesRepository(
    context: Context,
    private val apiClient: DataGovApiClient
) {

    private val baseDir = File(context.filesDir, "jpj_vehicles").apply { mkdirs() }
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val BUCKET_CATALOGUE = "data-catalogue"
        private const val TTL_RIDERSHIP_MS = 12L * 60L * 60L * 1000L // 12 hours
        private const val TTL_REG_FUEL_MS = 24L * 60L * 60L * 1000L  // 24 hours (monthly dataset)
        private const val JPJ_CSV_TTL_MS = 7L * 24L * 60L * 60L * 1000L // 7 days
        private const val STORAGE_CARS_BASE = "https://storage.data.gov.my/transportation"
    }

    private val csvFile get() = File(baseDir, "cars_latest.csv")
    private val yearTagFile get() = File(baseDir, "year_tag.txt")

    private fun indexFileForScope(stateFilter: String): File {
        val slug = if (stateFilter.isBlank()) {
            "malaysia"
        } else {
            stateFilter.lowercase().replace(Regex("""[^a-z0-9]+"""), "_").trim('_')
        }
        return File(baseDir, "jpj_index_$slug.json")
    }

    // === Part 1: Daily Public Transport Ridership (ridership_headline) ===
    suspend fun loadRidership(forceRefresh: Boolean = false): RidershipBundle = withContext(Dispatchers.IO) {
        val res = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=ridership_headline&sort=-date&limit=45",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "ridership_headline_45",
            ttlMs = TTL_RIDERSHIP_MS,
            forceRefresh = forceRefresh,
            cacheEmptyPayload = false
        )

        val status = toStatus(res)
        val payload = extractPayload(res)

        if (payload.isNullOrBlank()) {
            return@withContext RidershipBundle(null, emptyList(), status)
        }

        val records = parseRidership(payload)
        RidershipBundle(
            latest = records.lastOrNull(),
            historyAscending = records,
            status = status
        )
    }

    // === Part 2: Monthly Vehicle Registrations by Fuel & Type (registrations_type_fuel) ===
    suspend fun loadRegTypeFuel(forceRefresh: Boolean = false): VehicleRegFuelBundle = withContext(Dispatchers.IO) {
        // 7 fuel rows/month x ~24 months = 168 rows (limit=175 safely captures 24 full months)
        val fuelRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=registrations_type_fuel&filter=all_types@type&sort=-date&limit=175",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "reg_type_fuel_by_fuel_175",
            ttlMs = TTL_REG_FUEL_MS,
            forceRefresh = forceRefresh,
            cacheEmptyPayload = false
        )

        // 7 vehicle types/month x ~4 recent months = 28 rows
        val typeRes = apiClient.getJson(
            endpointPathAndQuery = "/data-catalogue?id=registrations_type_fuel&filter=all_fuels@fuel&sort=-date&limit=28",
            bucket = BUCKET_CATALOGUE,
            cacheKey = "reg_type_fuel_by_type_28",
            ttlMs = TTL_REG_FUEL_MS,
            forceRefresh = forceRefresh,
            cacheEmptyPayload = false
        )

        val monthlyTrend = parseFuelTrendMonthly(extractPayload(fuelRes))
        val latestMonth = monthlyTrend.lastOrNull()
        val latestFuelDate = latestMonth?.date.orEmpty()
        val fuelBreakdown = latestMonth?.let { buildFuelBreakdown(it) }.orEmpty()
        val (latestTypeDate, typeBreakdown) = parseLatestTypeBreakdown(extractPayload(typeRes), preferredDate = latestFuelDate)

        var status = toStatus(fuelRes)
        if (status is DataFeedStatus.Error && typeBreakdown.isNotEmpty()) {
            status = toStatus(typeRes)
        }

        VehicleRegFuelBundle(
            latestDate = latestFuelDate.ifBlank { latestTypeDate },
            latestMonth = latestMonth,
            monthlyTrendAscending = monthlyTrend,
            latestFuelBreakdown = fuelBreakdown,
            latestTypeBreakdown = typeBreakdown,
            status = status
        )
    }

    private fun parseFuelTrendMonthly(payload: String?): List<VehicleRegFuelMonth> {
        if (payload.isNullOrBlank()) return emptyList()
        val arr = parseJsonArray(payload) ?: return emptyList()

        val byDate = LinkedHashMap<String, MutableMap<String, Long>>()
        for (el in arr) {
            val obj = el as? JsonObject ?: continue
            val date = obj.str("date")
            val fuel = obj.str("fuel").lowercase()
            val count = obj.longVal("registrations")
            if (date.isBlank() || fuel.isBlank()) continue
            val bucket = byDate.getOrPut(date) { mutableMapOf() }
            bucket[fuel] = count
        }

        return byDate.entries
            .mapNotNull { (date, map) ->
                val petrol = map["petrol"] ?: 0L
                val diesel = map["diesel"] ?: 0L
                val greenDiesel = map["greendiesel"] ?: 0L
                val hybrid = map["hybrid"] ?: 0L
                val electric = map["electric"] ?: 0L
                val other = map["other"] ?: 0L
                val sumParts = petrol + diesel + greenDiesel + hybrid + electric + other
                val total = (map["all_fuels"] ?: 0L).takeIf { it > 0L } ?: sumParts
                // Skip partial trailing months from the limit boundary if only 1-2 rows arrived
                if (total <= 0L || (map.size < 3 && sumParts == 0L)) return@mapNotNull null
                VehicleRegFuelMonth(
                    date = date,
                    totalRegistrations = total,
                    petrol = petrol,
                    diesel = diesel,
                    greenDiesel = greenDiesel,
                    hybrid = hybrid,
                    electric = electric,
                    other = other
                )
            }
            .sortedBy { it.date }
            .takeLast(24)
    }

    private fun buildFuelBreakdown(month: VehicleRegFuelMonth): List<VehicleRegBreakdownItem> {
        val entries = listOf(
            "petrol" to month.petrol,
            "greendiesel" to month.greenDiesel,
            "hybrid" to month.hybrid,
            "electric" to month.electric,
            "diesel" to month.diesel,
            "other" to month.other
        ).filter { it.second > 0L }
            .sortedByDescending { it.second }

        val denom = month.totalRegistrations
            .takeIf { it > 0L }
            ?: entries.sumOf { it.second }.coerceAtLeast(1L)

        return entries.map { (key, count) ->
            VehicleRegBreakdownItem(
                key = key,
                count = count,
                sharePct = (count * 100.0) / denom.toDouble()
            )
        }
    }

    private fun parseLatestTypeBreakdown(
        payload: String?,
        preferredDate: String
    ): Pair<String, List<VehicleRegBreakdownItem>> {
        if (payload.isNullOrBlank()) return "" to emptyList()
        val arr = parseJsonArray(payload) ?: return "" to emptyList()

        val byDate = LinkedHashMap<String, MutableMap<String, Long>>()
        for (el in arr) {
            val obj = el as? JsonObject ?: continue
            val date = obj.str("date")
            val type = obj.str("type").lowercase()
            val count = obj.longVal("registrations")
            if (date.isBlank() || type.isBlank()) continue
            val bucket = byDate.getOrPut(date) { mutableMapOf() }
            bucket[type] = count
        }

        if (byDate.isEmpty()) return "" to emptyList()

        val chosenDate = when {
            preferredDate.isNotBlank() && byDate.containsKey(preferredDate) -> preferredDate
            else -> byDate.keys.maxOrNull().orEmpty()
        }
        val rowMap = byDate[chosenDate] ?: return "" to emptyList()

        val entries = rowMap.entries
            .filter { (k, v) -> k != "all_types" && v > 0L }
            .sortedByDescending { it.value }

        val denom = (rowMap["all_types"] ?: 0L)
            .takeIf { it > 0L }
            ?: entries.sumOf { it.value }.coerceAtLeast(1L)

        val breakdown = entries.map { (key, count) ->
            VehicleRegBreakdownItem(
                key = key,
                count = count,
                sharePct = (count * 100.0) / denom.toDouble()
            )
        }
        return chosenDate to breakdown
    }

    private fun parseRidership(payload: String): List<RidershipDayRecord> {
        val arr = parseJsonArray(payload) ?: return emptyList()

        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val date = obj.str("date")
            if (date.isBlank()) return@mapNotNull null

            val lrtKj = obj.longVal("rail_lrt_kj")
            val lrtAmpang = obj.longVal("rail_lrt_ampang")
            val mrtKajang = obj.longVal("rail_mrt_kajang")
            val mrtPj = obj.longVal("rail_mrt_pjy")
            val monorail = obj.longVal("rail_monorail")
            val komuter = obj.longVal("rail_komuter") + obj.longVal("rail_komuter_utara")
            val ets = obj.longVal("rail_ets")
            val busRkl = obj.longVal("bus_rkl") + obj.longVal("bus_rkn") + obj.longVal("bus_rpn")

            val totalRail = lrtKj + lrtAmpang + mrtKajang + mrtPj + monorail + komuter + ets +
                obj.longVal("rail_intercity") + obj.longVal("rail_tebrau")

            RidershipDayRecord(
                date = date,
                railLrtKj = lrtKj,
                railLrtAmpang = lrtAmpang,
                railMrtKajang = mrtKajang,
                railMrtPutrajaya = mrtPj,
                railMonorail = monorail,
                railKomuter = komuter,
                railEts = ets,
                busRapidKl = busRkl,
                totalRail = totalRail,
                totalBus = busRkl
            )
        }.distinctBy { it.date }.sortedBy { it.date }
    }

    // === Part 3: JPJ Vehicle Registrations (Bulk CSV -> Rust JNI Aggregator) ===
    suspend fun loadCachedJpjReady(stateFilter: String): JpjSyncState.Ready? = withContext(Dispatchers.IO) {
        val idxFile = indexFileForScope(stateFilter)
        if (!idxFile.exists() || idxFile.length() < 64L) return@withContext null
        val raw = RustCore.getVehiclesSummary(idxFile.absolutePath)
        val summary = runCatching { json.decodeFromString<VehiclesSummaryData>(raw) }.getOrNull()
            ?: return@withContext null
        if (!summary.ok || summary.totalRegistrations == 0) return@withContext null
        JpjSyncState.Ready(summary = summary, indexFilePath = idxFile.absolutePath)
    }

    suspend fun syncAndIndexJpj(
        stateFilter: String,
        forceRefresh: Boolean = false,
        onProgress: (JpjSyncState) -> Unit
    ): JpjSyncState = withContext(Dispatchers.IO) {
        val idxFile = indexFileForScope(stateFilter)
        val scopeLabel = stateFilter.ifBlank { "Malaysia" }

        if (!forceRefresh && isFresh(csvFile, JPJ_CSV_TTL_MS) && idxFile.exists()) {
            val cached = loadCachedJpjReady(stateFilter)
            if (cached != null) {
                onProgress(cached)
                return@withContext cached
            }
        }

        var yearTag = if (yearTagFile.exists()) yearTagFile.readText().trim() else Year.now().value.toString()

        if (forceRefresh || !isFresh(csvFile, JPJ_CSV_TTL_MS)) {
            val downloadedYear = downloadLatestCarsCsv(onProgress)
            if (downloadedYear != null) {
                yearTag = downloadedYear
                runCatching { yearTagFile.writeText(downloadedYear) }
                // Clear old scoped indexes so they rebuild cleanly with latest CSV
                baseDir.listFiles()?.forEach { f ->
                    if (f.name.startsWith("jpj_index_") && f.name.endsWith(".json")) {
                        f.delete()
                    }
                }
            } else if (!csvFile.exists()) {
                val cached = loadCachedJpjReady(stateFilter)
                if (cached != null) {
                    onProgress(cached)
                    return@withContext cached
                }
                val err = JpjSyncState.Error("Gagal muat turun fail pendaftaran kenderaan JPJ.")
                onProgress(err)
                return@withContext err
            }
        }

        onProgress(JpjSyncState.IndexingRust(scopeLabel))
        val raw = RustCore.buildVehiclesSummary(
            csvPath = csvFile.absolutePath,
            stateFilter = stateFilter,
            yearTag = yearTag,
            outputIndexPath = idxFile.absolutePath
        )
        val summary = runCatching { json.decodeFromString<VehiclesSummaryData>(raw) }.getOrNull()
        if (summary == null || !summary.ok) {
            val err = JpjSyncState.Error(
                summary?.error?.ifBlank { null } ?: "Gagal memproses data kenderaan JPJ dalam Rust."
            )
            onProgress(err)
            return@withContext err
        }

        val ready = JpjSyncState.Ready(summary = summary, indexFilePath = idxFile.absolutePath)
        onProgress(ready)
        ready
    }

    suspend fun searchModels(
        indexFilePath: String,
        query: String,
        limit: Int = 80
    ): List<VehicleModelStat> = withContext(Dispatchers.IO) {
        val raw = RustCore.searchVehicleModels(indexFilePath, query, limit)
        runCatching { json.decodeFromString<List<VehicleModelStat>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun getStorageUsageBytes(): Long = withContext(Dispatchers.IO) {
        baseDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        baseDir.listFiles()?.forEach { it.delete() }
    }

    private fun isFresh(file: File, ttlMs: Long): Boolean {
        if (!file.exists() || file.length() < 128L) return false
        return (System.currentTimeMillis() - file.lastModified()) < ttlMs
    }

    private fun downloadLatestCarsCsv(onProgress: (JpjSyncState) -> Unit): String? {
        val currentYear = Year.now().value
        for (offset in 0..2) {
            val yr = (currentYear - offset).toString()
            val url = "$STORAGE_CARS_BASE/cars_$yr.csv"
            val ok = downloadFile(url, yr, onProgress)
            if (ok) return yr
        }
        return null
    }

    private fun downloadFile(
        url: String,
        yearTag: String,
        onProgress: (JpjSyncState) -> Unit
    ): Boolean {
        val tmp = File(baseDir, "${csvFile.name}.tmp")
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "MYDataHub-Android/${BuildConfig.VERSION_NAME}")
                .build()

            HttpClientProvider.downloadClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return false
                val body = resp.body ?: return false
                val total = body.contentLength()
                var downloaded = 0L
                var lastEmit = 0L

                onProgress(JpjSyncState.Downloading(yearTag, 0L, total, 0))

                body.byteStream().use { input ->
                    FileOutputStream(tmp, false).use { out ->
                        val buf = ByteArray(32 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n == -1) break
                            out.write(buf, 0, n)
                            downloaded += n
                            val now = System.currentTimeMillis()
                            if (now - lastEmit >= 200L) {
                                lastEmit = now
                                val pct = if (total > 0L) {
                                    ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                                } else 0
                                onProgress(JpjSyncState.Downloading(yearTag, downloaded, total, pct))
                            }
                        }
                    }
                }

                if (downloaded < 128L) {
                    tmp.delete()
                    return false
                }
                if (csvFile.exists()) csvFile.delete()
                if (!tmp.renameTo(csvFile)) {
                    tmp.copyTo(csvFile, overwrite = true)
                    tmp.delete()
                }
                true
            }
        }.getOrElse {
            tmp.delete()
            false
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

    private fun JsonObject.longVal(key: String): Long =
        (this[key] as? JsonPrimitive)?.let { it.longOrNull ?: it.doubleOrNull?.toLong() } ?: 0L
}
