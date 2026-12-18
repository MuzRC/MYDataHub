package com.muzrc.mydatahub.data.transit

import com.muzrc.mydatahub.BuildConfig
import com.muzrc.mydatahub.core.cache.LocalCacheManager
import com.muzrc.mydatahub.core.location.MalaysiaLocations
import com.muzrc.mydatahub.core.nativebridge.RustCore
import com.muzrc.mydatahub.core.network.DataGovApiClient
import com.muzrc.mydatahub.core.network.HttpClientProvider
import com.muzrc.mydatahub.ui.components.DataFeedStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Request

class TransitRepository(
    private val cacheManager: LocalCacheManager
) {

    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val BUCKET_GTFS = "gtfs-realtime"
        private const val TTL_GTFS_MS = 30L * 1000L // 30 seconds live window

        val agencies: List<TransitAgencyOption> = listOf(
            TransitAgencyOption("ktmb", "KTMB (ETS & Komuter)", "Semenanjung", "/gtfs-realtime/vehicle-position/ktmb"),
            TransitAgencyOption("rapid_bus_kl", "Rapid Bus KL", "Lembah Klang", "/gtfs-realtime/vehicle-position/prasarana?category=rapid-bus-kl"),
            TransitAgencyOption("rapid_mrt_feeder", "Bas Pengantara MRT", "Lembah Klang", "/gtfs-realtime/vehicle-position/prasarana?category=rapid-bus-mrtfeeder"),
            TransitAgencyOption("rapid_penang", "Rapid Penang", "Pulau Pinang", "/gtfs-realtime/vehicle-position/prasarana?category=rapid-bus-penang"),
            TransitAgencyOption("mybas_kuching", "BAS.MY Kuching", "Sarawak", "/gtfs-realtime/vehicle-position/mybas-kuching"),
            TransitAgencyOption("mybas_johor", "BAS.MY Johor Bahru", "Johor", "/gtfs-realtime/vehicle-position/mybas-johor"),
            TransitAgencyOption("mybas_ipoh", "BAS.MY Ipoh", "Perak", "/gtfs-realtime/vehicle-position/mybas-ipoh"),
            TransitAgencyOption("mybas_melaka", "BAS.MY Melaka", "Melaka", "/gtfs-realtime/vehicle-position/mybas-melaka"),
            TransitAgencyOption("mybas_seremban", "BAS.MY Seremban", "N. Sembilan", "/gtfs-realtime/vehicle-position/mybas-seremban"),
            TransitAgencyOption("mybas_kota_bharu", "BAS.MY Kota Bharu", "Kelantan", "/gtfs-realtime/vehicle-position/mybas-kota-bharu"),
            TransitAgencyOption("mybas_alor_setar", "BAS.MY Alor Setar", "Kedah", "/gtfs-realtime/vehicle-position/mybas-alor-setar"),
            TransitAgencyOption("mybas_kuala_terengganu", "BAS.MY Kuala Terengganu", "Terengganu", "/gtfs-realtime/vehicle-position/mybas-kuala-terengganu")
        )
    }

    suspend fun loadLiveVehicles(
        agency: TransitAgencyOption,
        userState: String,
        userDistrict: String,
        forceRefresh: Boolean = false
    ): TransitFeedBundle = withContext(Dispatchers.IO) {
        val cacheKey = "gtfs_decoded_${agency.id}"
        val cached = cacheManager.get(cacheKey)

        if (!forceRefresh && cached != null && !cached.isExpired) {
            val parsed = parseDecoded(cached.payload)
            if (parsed != null) {
                return@withContext TransitFeedBundle(
                    agency = agency,
                    feedTimestampSec = parsed.feedTimestamp,
                    vehicles = parsed.vehicles,
                    status = DataFeedStatus.Cached(
                        updatedLabel = DataGovApiClient.formatTimestamp(cached.savedAtEpochMs),
                        rateLimited = false
                    )
                )
            }
        }

        val waitMs = RustCore.checkRateLimit(BUCKET_GTFS, maxPerMinute = 4)
        if (waitMs > 0L) {
            if (cached != null) {
                val parsed = parseDecoded(cached.payload)
                if (parsed != null) {
                    return@withContext TransitFeedBundle(
                        agency = agency,
                        feedTimestampSec = parsed.feedTimestamp,
                        vehicles = parsed.vehicles,
                        status = DataFeedStatus.Cached(
                            updatedLabel = DataGovApiClient.formatTimestamp(cached.savedAtEpochMs),
                            rateLimited = true
                        )
                    )
                }
            }
            val sec = ((waitMs + 999L) / 1000L).coerceAtLeast(1L)
            return@withContext TransitFeedBundle(
                agency = agency,
                feedTimestampSec = 0L,
                vehicles = emptyList(),
                status = DataFeedStatus.Error("Had kadar API GTFS dicapai. Cuba lagi dalam ${sec}s.")
            )
        }

        val userLoc = MalaysiaLocations.find(userState, userDistrict)
        val url = "${BuildConfig.DATA_GOV_BASE_URL.trimEnd('/')}${agency.endpointPath}"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "MYDataHub-Android/${BuildConfig.VERSION_NAME}")
            .build()

        runCatching {
            HttpClientProvider.apiClient.newCall(req).execute().use { resp ->
                if (resp.code == 429) {
                    return@withContext fallbackOrError(agency, cached, rateLimited = true, msg = "HTTP 429: Had kadar GTFS dicapai.")
                }
                if (!resp.isSuccessful) {
                    return@withContext fallbackOrError(agency, cached, rateLimited = false, msg = "HTTP ${resp.code}")
                }
                val rawBytes = resp.body?.bytes() ?: ByteArray(0)
                if (rawBytes.isEmpty()) {
                    return@withContext fallbackOrError(agency, cached, rateLimited = false, msg = "Suapan GTFS kosong.")
                }

                // Decode binary Protobuf directly in Rust JNI + compute Haversine distance
                val decodedJson = RustCore.decodeGtfsRealtime(rawBytes, userLoc.lat, userLoc.lon)
                val decoded = parseDecoded(decodedJson)
                if (decoded == null || !decoded.ok) {
                    return@withContext fallbackOrError(
                        agency,
                        cached,
                        rateLimited = false,
                        msg = decoded?.error?.ifBlank { null } ?: "Gagal nyahkod Protobuf GTFS."
                    )
                }

                cacheManager.put(cacheKey, decodedJson, TTL_GTFS_MS)
                TransitFeedBundle(
                    agency = agency,
                    feedTimestampSec = decoded.feedTimestamp,
                    vehicles = decoded.vehicles,
                    status = DataFeedStatus.Fresh(DataGovApiClient.formatTimestamp(System.currentTimeMillis()))
                )
            }
        }.getOrElse { err ->
            fallbackOrError(agency, cached, rateLimited = false, msg = err.message ?: "Ralat rangkaian GTFS")
        }
    }

    private fun fallbackOrError(
        agency: TransitAgencyOption,
        cached: com.muzrc.mydatahub.core.cache.CacheReadResult?,
        rateLimited: Boolean,
        msg: String
    ): TransitFeedBundle {
        if (cached != null) {
            val parsed = parseDecoded(cached.payload)
            if (parsed != null) {
                return TransitFeedBundle(
                    agency = agency,
                    feedTimestampSec = parsed.feedTimestamp,
                    vehicles = parsed.vehicles,
                    status = DataFeedStatus.Cached(
                        updatedLabel = DataGovApiClient.formatTimestamp(cached.savedAtEpochMs),
                        rateLimited = rateLimited
                    )
                )
            }
        }
        return TransitFeedBundle(
            agency = agency,
            feedTimestampSec = 0L,
            vehicles = emptyList(),
            status = DataFeedStatus.Error(msg)
        )
    }

    private fun parseDecoded(raw: String): GtfsDecodedPayload? =
        runCatching { json.decodeFromString<GtfsDecodedPayload>(raw) }.getOrNull()
}
