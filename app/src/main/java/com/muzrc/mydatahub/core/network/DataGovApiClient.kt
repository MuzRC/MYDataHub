package com.muzrc.mydatahub.core.network

import com.muzrc.mydatahub.BuildConfig
import com.muzrc.mydatahub.core.cache.LocalCacheManager
import com.muzrc.mydatahub.core.nativebridge.RustCore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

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
 * Unified HTTP client for api.data.gov.my and official storage.dosm.gov.my / storage.data.gov.my CSVs.
 * Enforces Rust sliding-window rate limiting, anti-abuse bulk cooldowns, and compressed local caching.
 */
class DataGovApiClient(
    private val cacheManager: LocalCacheManager
) {

    private val bulkStreamClient by lazy {
        HttpClientProvider.apiClient.newBuilder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .build()
    }

    suspend fun getJson(
        endpointPathAndQuery: String,
        bucket: String,
        cacheKey: String,
        ttlMs: Long,
        forceRefresh: Boolean = false,
        maxPerMinute: Int = 4,
        cacheEmptyPayload: Boolean = true,
        extraHeaders: Map<String, String> = emptyMap(),
        fallbackToCacheOnEmpty: Boolean = true
    ): ApiFetchResult = withContext(Dispatchers.IO) {
        val cached = cacheManager.get(cacheKey)
        val cachedUsable = cached != null && (cacheEmptyPayload || !isEmptyJsonPayload(cached.payload))

        // Return valid cache immediately unless user explicitly pulled to refresh
        if (!forceRefresh && cachedUsable && !cached!!.isExpired) {
            return@withContext ApiFetchResult.FromCache(
                payload = cached.payload,
                savedAtEpochMs = cached.savedAtEpochMs,
                rateLimited = false
            )
        }

        // Check Rust JNI sliding-window rate limiter before hitting api.data.gov.my
        val waitMs = RustCore.checkRateLimit(bucket, maxPerMinute)
        if (waitMs > 0L) {
            if (cachedUsable) {
                return@withContext ApiFetchResult.FromCache(
                    payload = cached!!.payload,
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

        val requestBuilder = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "MYDataHub-Android/${BuildConfig.VERSION_NAME}")
        extraHeaders.forEach { (key, value) ->
            requestBuilder.header(key, value)
        }
        val request = requestBuilder.build()

        runCatching {
            HttpClientProvider.apiClient.newCall(request).execute().use { resp ->
                if (resp.code == 429) {
                    if (cachedUsable) {
                        return@withContext ApiFetchResult.FromCache(
                            payload = cached!!.payload,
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
                    if (cachedUsable) {
                        return@withContext ApiFetchResult.FromCache(
                            payload = cached!!.payload,
                            savedAtEpochMs = cached.savedAtEpochMs,
                            offlineFallback = true
                        )
                    }
                    return@withContext ApiFetchResult.Error("HTTP ${resp.code}")
                }

                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) {
                    if (cachedUsable) {
                        return@withContext ApiFetchResult.FromCache(
                            payload = cached!!.payload,
                            savedAtEpochMs = cached.savedAtEpochMs,
                            offlineFallback = true
                        )
                    }
                    return@withContext ApiFetchResult.Error("Respons kosong dari pelayan.")
                }

                if (!cacheEmptyPayload && isEmptyJsonPayload(body)) {
                    if (fallbackToCacheOnEmpty && cachedUsable) {
                        return@withContext ApiFetchResult.FromCache(
                            payload = cached!!.payload,
                            savedAtEpochMs = cached.savedAtEpochMs,
                            offlineFallback = true
                        )
                    }
                    return@withContext ApiFetchResult.Fresh(
                        payload = body,
                        fetchedAtEpochMs = System.currentTimeMillis()
                    )
                }

                cacheManager.put(cacheKey, body, ttlMs)
                ApiFetchResult.Fresh(
                    payload = body,
                    fetchedAtEpochMs = System.currentTimeMillis()
                )
            }
        }.getOrElse { err ->
            if (cachedUsable) {
                ApiFetchResult.FromCache(
                    payload = cached!!.payload,
                    savedAtEpochMs = cached.savedAtEpochMs,
                    offlineFallback = true
                )
            } else {
                ApiFetchResult.Error(err.message ?: "Ralat rangkaian")
            }
        }
    }

    /**
     * Streams a public static CSV dataset (storage.dosm.gov.my / storage.data.gov.my) line-by-line
     * in constant low RAM, transforms it into a tiny filtered JSON cache, and enforces an anti-abuse
     * minimum refresh cooldown so users cannot repeatedly re-download large static files.
     */
    suspend fun getOrTransformStream(
        url: String,
        bucket: String,
        cacheKey: String,
        ttlMs: Long,
        forceRefresh: Boolean = false,
        maxPerMinute: Int = 1,
        minRefreshCooldownMs: Long = 15L * 60L * 1000L,
        transform: (BufferedReader) -> String?
    ): ApiFetchResult = withContext(Dispatchers.IO) {
        val cached = cacheManager.get(cacheKey)
        val cachedUsable = cached != null && !isEmptyJsonPayload(cached.payload)

        if (cachedUsable) {
            val ageMs = (System.currentTimeMillis() - cached!!.savedAtEpochMs).coerceAtLeast(0L)
            if (!forceRefresh && !cached.isExpired) {
                return@withContext ApiFetchResult.FromCache(
                    payload = cached.payload,
                    savedAtEpochMs = cached.savedAtEpochMs,
                    rateLimited = false
                )
            }
            if (forceRefresh && ageMs < minRefreshCooldownMs) {
                return@withContext ApiFetchResult.FromCache(
                    payload = cached.payload,
                    savedAtEpochMs = cached.savedAtEpochMs,
                    rateLimited = true
                )
            }
        }

        val waitMs = RustCore.checkRateLimit(bucket, maxPerMinute)
        if (waitMs > 0L) {
            if (cachedUsable) {
                return@withContext ApiFetchResult.FromCache(
                    payload = cached!!.payload,
                    savedAtEpochMs = cached.savedAtEpochMs,
                    rateLimited = true
                )
            }
            val waitSec = ((waitMs + 999L) / 1000L).coerceAtLeast(1L)
            return@withContext ApiFetchResult.Error(
                message = "Had kadar dicapai. Cuba lagi dalam ${waitSec}s.",
                isRateLimited = true
            )
        }

        val request = Request.Builder()
            .url(url)
            .header("Accept", "text/csv,text/plain,*/*")
            .header("User-Agent", "MYDataHub-Android/${BuildConfig.VERSION_NAME}")
            .build()

        runCatching {
            bulkStreamClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    if (cachedUsable) {
                        return@withContext ApiFetchResult.FromCache(
                            payload = cached!!.payload,
                            savedAtEpochMs = cached.savedAtEpochMs,
                            offlineFallback = true
                        )
                    }
                    return@withContext ApiFetchResult.Error("HTTP ${resp.code}")
                }

                val stream = resp.body?.byteStream()
                if (stream == null) {
                    if (cachedUsable) {
                        return@withContext ApiFetchResult.FromCache(
                            payload = cached!!.payload,
                            savedAtEpochMs = cached.savedAtEpochMs,
                            offlineFallback = true
                        )
                    }
                    return@withContext ApiFetchResult.Error("Strim kosong dari pelayan.")
                }

                val transformed = BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8), 32 * 1024).use { reader ->
                    transform(reader)
                }

                if (transformed.isNullOrBlank() || isEmptyJsonPayload(transformed)) {
                    if (cachedUsable) {
                        return@withContext ApiFetchResult.FromCache(
                            payload = cached!!.payload,
                            savedAtEpochMs = cached.savedAtEpochMs,
                            offlineFallback = true
                        )
                    }
                    return@withContext ApiFetchResult.Error("Tiada rekod sah ditemui dalam fail CSV.")
                }

                cacheManager.put(cacheKey, transformed, ttlMs)
                ApiFetchResult.Fresh(
                    payload = transformed,
                    fetchedAtEpochMs = System.currentTimeMillis()
                )
            }
        }.getOrElse { err ->
            if (cachedUsable) {
                ApiFetchResult.FromCache(
                    payload = cached!!.payload,
                    savedAtEpochMs = cached.savedAtEpochMs,
                    offlineFallback = true
                )
            } else {
                ApiFetchResult.Error(err.message ?: "Ralat rangkaian")
            }
        }
    }

    private fun isEmptyJsonPayload(body: String): Boolean {
        val t = body.trim()
        return t.isBlank() || t == "[]" || t == "{}"
    }

    companion object {
        fun formatTimestamp(epochMs: Long): String {
            val fmt = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
            return fmt.format(Date(epochMs))
        }
    }
}
