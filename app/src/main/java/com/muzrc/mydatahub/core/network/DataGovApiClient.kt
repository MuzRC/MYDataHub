package com.muzrc.mydatahub.core.network

import com.muzrc.mydatahub.BuildConfig
import com.muzrc.mydatahub.core.cache.LocalCacheManager
import com.muzrc.mydatahub.core.nativebridge.RustCore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface ApiFetchResult {
    data class Fresh(
        val payload: String,
        val fetchedAtEpochMs: Long
    ) : ApiFetchResult

    data class FromCache(
        val payload: String,
        val savedAtEpochMs: Long,
        val rateLimited: Boolean = false,
        val offlineFallback: Boolean = false
    ) : ApiFetchResult

    data class Error(
        val message: String,
        val isRateLimited: Boolean = false
    ) : ApiFetchResult
}

/**
 * Unified HTTP client for api.data.gov.my shared across all 10 categories.
 * Enforces Rust sliding-window rate limiting (4 req/min per bucket) and compressed local caching.
 */
class DataGovApiClient(
    private val cacheManager: LocalCacheManager
) {

    suspend fun getJson(
        endpointPathAndQuery: String,
        bucket: String,
        cacheKey: String,
        ttlMs: Long,
        forceRefresh: Boolean = false,
        maxPerMinute: Int = 4
    ): ApiFetchResult = withContext(Dispatchers.IO) {
        val cached = cacheManager.get(cacheKey)

        // Return valid cache immediately unless user explicitly pulled to refresh
        if (!forceRefresh && cached != null && !cached.isExpired) {
            return@withContext ApiFetchResult.FromCache(
                payload = cached.payload,
                savedAtEpochMs = cached.savedAtEpochMs,
                rateLimited = false
            )
        }

        // Check Rust JNI sliding-window rate limiter before hitting api.data.gov.my
        val waitMs = RustCore.checkRateLimit(bucket, maxPerMinute)
        if (waitMs > 0L) {
            if (cached != null) {
                return@withContext ApiFetchResult.FromCache(
                    payload = cached.payload,
                    savedAtEpochMs = cached.savedAtEpochMs,
                    rateLimited = true
                )
            }
            val waitSec = ((waitMs + 999L) / 1000L).coerceAtLeast(1L)
            return@withContext ApiFetchResult.Error(
                message = "Had kadar API dicapai. Cuba lagi dalam ${waitSec}s.",
                isRateLimited = true
            )
        }

        val url = if (endpointPathAndQuery.startsWith("http")) {
            endpointPathAndQuery
        } else {
            val base = BuildConfig.DATA_GOV_BASE_URL.trimEnd('/')
            val path = if (endpointPathAndQuery.startsWith("/")) {
                endpointPathAndQuery
            } else {
                "/$endpointPathAndQuery"
            }
            "$base$path"
        }

        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "MYDataHub-Android/${BuildConfig.VERSION_NAME}")
            .build()

        runCatching {
            HttpClientProvider.apiClient.newCall(request).execute().use { resp ->
                if (resp.code == 429) {
                    if (cached != null) {
                        return@withContext ApiFetchResult.FromCache(
                            payload = cached.payload,
                            savedAtEpochMs = cached.savedAtEpochMs,
                            rateLimited = true
                        )
                    }
                    return@withContext ApiFetchResult.Error(
                        message = "HTTP 429: Had kadar api.data.gov.my dicapai.",
                        isRateLimited = true
                    )
                }

                if (!resp.isSuccessful) {
                    if (cached != null) {
                        return@withContext ApiFetchResult.FromCache(
                            payload = cached.payload,
                            savedAtEpochMs = cached.savedAtEpochMs,
                            offlineFallback = true
                        )
                    }
                    return@withContext ApiFetchResult.Error("HTTP ${resp.code}")
                }

                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) {
                    if (cached != null) {
                        return@withContext ApiFetchResult.FromCache(
                            payload = cached.payload,
                            savedAtEpochMs = cached.savedAtEpochMs,
                            offlineFallback = true
                        )
                    }
                    return@withContext ApiFetchResult.Error("Respons kosong dari pelayan.")
                }

                cacheManager.put(cacheKey, body, ttlMs)
                ApiFetchResult.Fresh(
                    payload = body,
                    fetchedAtEpochMs = System.currentTimeMillis()
                )
            }
        }.getOrElse { err ->
            if (cached != null) {
                ApiFetchResult.FromCache(
                    payload = cached.payload,
                    savedAtEpochMs = cached.savedAtEpochMs,
                    offlineFallback = true
                )
            } else {
                ApiFetchResult.Error(err.message ?: "Ralat rangkaian")
            }
        }
    }

    companion object {
        fun formatTimestamp(epochMs: Long): String {
            val fmt = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
            return fmt.format(Date(epochMs))
        }
    }
}
