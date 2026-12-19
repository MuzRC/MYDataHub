package com.muzrc.mydatahub.data.pricecatcher

import android.content.Context
import com.muzrc.mydatahub.BuildConfig
import com.muzrc.mydatahub.core.nativebridge.RustCore
import com.muzrc.mydatahub.core.network.HttpClientProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.time.YearMonth
import java.time.format.DateTimeFormatter

sealed interface PriceCatcherAutoSyncResult {
    data class Updated(val ready: PriceCatcherSyncState.Ready) : PriceCatcherAutoSyncResult
    data class Unchanged(val ready: PriceCatcherSyncState.Ready) : PriceCatcherAutoSyncResult
    data class Failed(val message: String) : PriceCatcherAutoSyncResult
}

/**
 * Manages bulk KPDN PriceCatcher CSV datasets from storage.data.gov.my (unlimited CDN, no 4 req/min cap)
 * and delegates streaming CSV indexing + millisecond offline search to Rust JNI (`mydatahub_core`).
 */
class PriceCatcherRepository(context: Context) {

    private val baseDir = File(context.filesDir, "pricecatcher").apply { mkdirs() }
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val STORAGE_BASE = "https://storage.data.gov.my/pricecatcher"
        private const val URL_LOOKUP_ITEM = "$STORAGE_BASE/lookup_item.csv"
        private const val URL_LOOKUP_PREMISE = "$STORAGE_BASE/lookup_premise.csv"

        private const val LOOKUP_TTL_MS = 7L * 24L * 60L * 60L * 1000L // 7 days
        private const val PRICES_TTL_MS = 24L * 60L * 60L * 1000L      // 24 hours
    }

    private val itemsCsvFile get() = File(baseDir, "lookup_item.csv")
    private val premisesCsvFile get() = File(baseDir, "lookup_premise.csv")
    private val pricesCsvFile get() = File(baseDir, "pricecatcher_latest.csv")
    private val monthTagFile get() = File(baseDir, "month_tag.txt")
    private val remoteSigFile get() = File(baseDir, "prices_remote_sig.txt")

    private data class RemoteHeadInfo(
        val monthTag: String,
        val url: String,
        val signature: String
    )

    fun indexFileForState(stateName: String): File {
        val slug = stateName.lowercase().replace(Regex("""[^a-z0-9]+"""), "_").trim('_')
        return File(baseDir, "index_${slug.ifBlank { "default" }}.json")
    }

    /**
     * Returns true if the user has already downloaded PriceCatcher data at least once.
     */
    fun hasAnyDownloadedData(): Boolean {
        if (pricesCsvFile.exists() && pricesCsvFile.length() >= 64L) return true
        return baseDir.listFiles()?.any {
            it.name.startsWith("index_") && it.name.endsWith(".json") && it.length() >= 64L
        } == true
    }

    /**
     * Returns true when the local prices CSV is older than 24 hours or the active state index is missing.
     */
    fun isPriceDataStale(stateName: String): Boolean {
        val idxFile = indexFileForState(stateName)
        if (!idxFile.exists() || idxFile.length() < 64L) return true
        return !isFresh(pricesCsvFile, PRICES_TTL_MS)
    }

    /**
     * Quickly reads an already-built local Rust index if present (no network call).
     */
    suspend fun loadCachedReadyState(stateName: String): PriceCatcherSyncState.Ready? =
        withContext(Dispatchers.IO) {
            val idxFile = indexFileForState(stateName)
            if (!idxFile.exists() || idxFile.length() < 64L) return@withContext null
            val metaRaw = RustCore.getPriceCatcherMeta(idxFile.absolutePath)
            val meta = runCatching { json.decodeFromString<PriceCatcherIndexMeta>(metaRaw) }.getOrNull()
                ?: return@withContext null
            if (!meta.ok || meta.totalItems == 0) return@withContext null
            val tag = if (monthTagFile.exists()) monthTagFile.readText().trim() else meta.latestDate.take(7)
            PriceCatcherSyncState.Ready(
                meta = meta,
                indexFilePath = idxFile.absolutePath,
                sourceMonthTag = tag
            )
        }

    /**
     * Daily lightweight auto-update for background WorkManager & stale-tab checks.
     * Uses HTTP HEAD (ETag / Last-Modified / Content-Length) first to avoid re-downloading
     * unchanged monthly CSVs on mobile data, and re-indexes silently in Rust when new data arrives.
     */
    suspend fun autoSyncDailyForState(stateName: String): PriceCatcherAutoSyncResult =
        withContext(Dispatchers.IO) {
            val idxFile = indexFileForState(stateName)
            val existingReady = loadCachedReadyState(stateName)
            val storedSig = if (remoteSigFile.exists()) remoteSigFile.readText().trim() else ""

            val headInfo = probeLatestMonthlyHead()
            if (headInfo != null &&
                headInfo.signature.isNotBlank() &&
                storedSig.isNotBlank() &&
                headInfo.signature == storedSig &&
                pricesCsvFile.exists() &&
                idxFile.exists() &&
                existingReady != null
            ) {
                // Server file has not changed; refresh mtime so we don't re-probe for another 24h
                runCatching { pricesCsvFile.setLastModified(System.currentTimeMillis()) }
                return@withContext PriceCatcherAutoSyncResult.Unchanged(existingReady)
            }

            // Either server published newer prices, new month arrived, or active state index is missing
            val shouldForceDownload = headInfo != null &&
                (storedSig.isBlank() || headInfo.signature != storedSig)

            val resultState = syncAndIndexForState(
                stateName = stateName,
                forceRefresh = shouldForceDownload,
                onProgress = { /* silent background sync */ }
            )

            when (resultState) {
                is PriceCatcherSyncState.Ready -> {
                    val prevDate = existingReady?.meta?.latestDate.orEmpty()
                    val prevQuotes = existingReady?.meta?.totalQuotes ?: 0
                    val changed = existingReady == null ||
                        resultState.meta.latestDate != prevDate ||
                        resultState.meta.totalQuotes != prevQuotes ||
                        shouldForceDownload
                    if (changed) {
                        PriceCatcherAutoSyncResult.Updated(resultState)
                    } else {
                        PriceCatcherAutoSyncResult.Unchanged(resultState)
                    }
                }
                is PriceCatcherSyncState.Error -> PriceCatcherAutoSyncResult.Failed(resultState.message)
                else -> PriceCatcherAutoSyncResult.Failed("Status kemas kini PriceCatcher tidak selesai.")
            }
        }

    /**
     * Downloads KPDN PriceCatcher bulk CSVs if missing/stale (or forced),
     * then builds a compact state-level index in Rust JNI.
     */
    suspend fun syncAndIndexForState(
        stateName: String,
        forceRefresh: Boolean = false,
        onProgress: (PriceCatcherSyncState) -> Unit
    ): PriceCatcherSyncState = withContext(Dispatchers.IO) {
        val idxFile = indexFileForState(stateName)

        // 1. If index already exists and CSVs are still fresh and not forcing refresh, return immediately
        if (!forceRefresh && isFresh(pricesCsvFile, PRICES_TTL_MS) && idxFile.exists()) {
            val ready = loadCachedReadyState(stateName)
            if (ready != null) {
                onProgress(ready)
                return@withContext ready
            }
        }

        // 2. Download lookup_item.csv (small ~60 KB)
        if (forceRefresh || !isFresh(itemsCsvFile, LOOKUP_TTL_MS)) {
            val ok = downloadFileToDisk(
                url = URL_LOOKUP_ITEM,
                target = itemsCsvFile,
                stepLabel = "lookup_item.csv",
                onProgress = onProgress
            ) != null
            if (!ok && !itemsCsvFile.exists()) {
                val err = PriceCatcherSyncState.Error("Gagal muat turun senarai barang PriceCatcher.")
                onProgress(err)
                return@withContext err
            }
        }

        // 3. Download lookup_premise.csv (~2 MB)
        if (forceRefresh || !isFresh(premisesCsvFile, LOOKUP_TTL_MS)) {
            val ok = downloadFileToDisk(
                url = URL_LOOKUP_PREMISE,
                target = premisesCsvFile,
                stepLabel = "lookup_premise.csv",
                onProgress = onProgress
            ) != null
            if (!ok && !premisesCsvFile.exists()) {
                val err = PriceCatcherSyncState.Error("Gagal muat turun direktori premis PriceCatcher.")
                onProgress(err)
                return@withContext err
            }
        }

        // 4. Download latest monthly pricecatcher_YYYY-MM.csv (auto-fallback current -> prev -> -2 months)
        var resolvedMonthTag = if (monthTagFile.exists()) monthTagFile.readText().trim() else ""
        if (forceRefresh || !isFresh(pricesCsvFile, PRICES_TTL_MS)) {
            val downloaded = downloadLatestMonthlyPrices(onProgress)
            if (downloaded != null) {
                resolvedMonthTag = downloaded.first
                runCatching { monthTagFile.writeText(downloaded.first) }
                if (downloaded.second.isNotBlank()) {
                    runCatching { remoteSigFile.writeText(downloaded.second) }
                }
                // Invalidate old state indexes so they rebuild cleanly with newest data
                baseDir.listFiles()?.forEach { f ->
                    if (f.name.startsWith("index_") && f.name.endsWith(".json")) {
                        f.delete()
                    }
                }
            } else if (!pricesCsvFile.exists()) {
                // Offline and no cached CSV -> try existing index if any
                val cached = loadCachedReadyState(stateName)
                if (cached != null) {
                    onProgress(cached)
                    return@withContext cached
                }
                val err = PriceCatcherSyncState.Error("Gagal muat turun fail harga bulanan PriceCatcher.")
                onProgress(err)
                return@withContext err
            }
        }

        // 5. Build state index via Rust JNI streaming CSV engine
        onProgress(PriceCatcherSyncState.IndexingRust(stateName))
        val metaJson = RustCore.buildPriceCatcherIndex(
            itemsCsvPath = itemsCsvFile.absolutePath,
            premisesCsvPath = premisesCsvFile.absolutePath,
            pricesCsvPath = pricesCsvFile.absolutePath,
            stateFilter = stateName,
            outputIndexPath = idxFile.absolutePath
        )

        val meta = runCatching { json.decodeFromString<PriceCatcherIndexMeta>(metaJson) }.getOrNull()
        if (meta == null || !meta.ok) {
            val msg = meta?.error?.ifBlank { null } ?: "Gagal membina indeks PriceCatcher dalam Rust."
            val err = PriceCatcherSyncState.Error(msg)
            onProgress(err)
            return@withContext err
        }

        val ready = PriceCatcherSyncState.Ready(
            meta = meta,
            indexFilePath = idxFile.absolutePath,
            sourceMonthTag = resolvedMonthTag.ifBlank { meta.latestDate.take(7) }
        )
        onProgress(ready)
        ready
    }

    suspend fun searchItems(
        indexFilePath: String,
        query: String,
        categoryFilter: String = "",
        districtFilter: String = "",
        sortMode: PriceCatcherSortMode = PriceCatcherSortMode.NAME,
        limit: Int = 150
    ): List<PriceCatcherItemSummary> = withContext(Dispatchers.IO) {
        val raw = RustCore.searchPriceCatcherItems(
            indexPath = indexFilePath,
            query = query,
            categoryFilter = categoryFilter,
            districtFilter = districtFilter,
            sortMode = sortMode.rustKey,
            limit = limit
        )
        runCatching { json.decodeFromString<List<PriceCatcherItemSummary>>(raw) }
            .getOrDefault(emptyList())
    }

    suspend fun getItemStores(
        indexFilePath: String,
        itemCode: String,
        districtFilter: String = ""
    ): List<PriceCatcherStoreQuote> = withContext(Dispatchers.IO) {
        val raw = RustCore.getPriceCatcherItemStores(
            indexPath = indexFilePath,
            itemCode = itemCode,
            districtFilter = districtFilter
        )
        runCatching { json.decodeFromString<List<PriceCatcherStoreQuote>>(raw) }
            .getOrDefault(emptyList())
    }

    suspend fun getStorageUsageBytes(): Long = withContext(Dispatchers.IO) {
        baseDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        baseDir.listFiles()?.forEach { it.delete() }
    }

    private fun isFresh(file: File, ttlMs: Long): Boolean {
        if (!file.exists() || file.length() < 64L) return false
        return (System.currentTimeMillis() - file.lastModified()) < ttlMs
    }

    private fun probeLatestMonthlyHead(): RemoteHeadInfo? {
        val fmt = DateTimeFormatter.ofPattern("yyyy-MM")
        val nowYm = YearMonth.now()
        for (offset in 0L..2L) {
            val tag = nowYm.minusMonths(offset).format(fmt)
            val url = "$STORAGE_BASE/pricecatcher_$tag.csv"
            val req = Request.Builder()
                .url(url)
                .head()
                .header("User-Agent", "MYDataHub-Android/${BuildConfig.VERSION_NAME}")
                .build()
            val hit = runCatching {
                HttpClientProvider.apiClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val sig = buildRemoteSignature(tag, resp)
                    RemoteHeadInfo(monthTag = tag, url = url, signature = sig)
                }
            }.getOrNull()
            if (hit != null) return hit
        }
        return null
    }

    private fun buildRemoteSignature(monthTag: String, resp: Response): String {
        val etag = resp.header("ETag").orEmpty().trim()
        val lastMod = resp.header("Last-Modified").orEmpty().trim()
        val len = resp.header("Content-Length").orEmpty().trim()
        if (etag.isBlank() && lastMod.isBlank() && len.isBlank()) return ""
        return "$monthTag|$etag|$lastMod|$len"
    }

    private fun downloadLatestMonthlyPrices(
        onProgress: (PriceCatcherSyncState) -> Unit
    ): Pair<String, String>? {
        val fmt = DateTimeFormatter.ofPattern("yyyy-MM")
        val nowYm = YearMonth.now()
        // Try current month, previous month, and 2 months prior (handles early-month KPDN publishing lag)
        for (offset in 0L..2L) {
            val tag = nowYm.minusMonths(offset).format(fmt)
            val url = "$STORAGE_BASE/pricecatcher_$tag.csv"
            val sig = downloadFileToDisk(
                url = url,
                target = pricesCsvFile,
                stepLabel = "pricecatcher_$tag.csv",
                signatureMonthTag = tag,
                onProgress = onProgress
            )
            if (sig != null) return tag to sig
        }
        return null
    }

    /**
     * Downloads [url] atomically into [target]. Returns the remote header signature (possibly empty string)
     * on success, or null on failure.
     */
    private fun downloadFileToDisk(
        url: String,
        target: File,
        stepLabel: String,
        signatureMonthTag: String = "",
        onProgress: (PriceCatcherSyncState) -> Unit
    ): String? {
        val tmp = File(baseDir, "${target.name}.tmp")
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "MYDataHub-Android/${BuildConfig.VERSION_NAME}")
                .build()

            HttpClientProvider.downloadClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body ?: return null
                val total = body.contentLength()
                val sig = if (signatureMonthTag.isNotBlank()) buildRemoteSignature(signatureMonthTag, resp) else ""
                var downloaded = 0L
                var lastEmit = 0L

                onProgress(
                    PriceCatcherSyncState.Downloading(
                        stepLabel = stepLabel,
                        downloadedBytes = 0L,
                        totalBytes = total,
                        progressPercent = 0
                    )
                )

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
                                onProgress(
                                    PriceCatcherSyncState.Downloading(
                                        stepLabel = stepLabel,
                                        downloadedBytes = downloaded,
                                        totalBytes = total,
                                        progressPercent = pct
                                    )
                                )
                            }
                        }
                    }
                }

                if (downloaded < 64L) {
                    tmp.delete()
                    return null
                }

                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                }
                sig
            }
        }.getOrElse {
            tmp.delete()
            null
        }
    }
}
