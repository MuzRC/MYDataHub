package com.muzrc.mydatahub.core.nativebridge

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.DeflaterOutputStream
import java.util.zip.InflaterInputStream
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * JNI bridge to native Rust library `libmydatahub_core.so`.
 * Includes safe Kotlin fallbacks so UI Previews or non-NDK test runs never crash.
 */
object RustCore {

    @Volatile
    var isNativeLoaded: Boolean = false
        private set

    init {
        isNativeLoaded = try {
            System.loadLibrary("mydatahub_core")
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        }
    }

    @JvmStatic
    private external fun nativeHealthCheck(): String

    @JvmStatic
    private external fun nativeCheckRateLimit(
        bucket: String,
        nowEpochMs: Long,
        maxPerMinute: Int
    ): Long

    @JvmStatic
    private external fun nativeCompressCache(input: ByteArray): ByteArray?

    @JvmStatic
    private external fun nativeDecompressCache(input: ByteArray): ByteArray?

    @JvmStatic
    private external fun nativeHaversineKm(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double

    @JvmStatic
    private external fun nativeFilterJsonArray(
        jsonArray: String,
        query: String,
        fieldNamesCsv: String,
        limit: Int
    ): String

    fun healthCheck(): String {
        return if (isNativeLoaded) {
            runCatching { nativeHealthCheck() }.getOrElse {
                """{"engine":"mydatahub_core","status":"fallback"}"""
            }
        } else {
            """{"engine":"kotlin_fallback","status":"ok"}"""
        }
    }

    /**
     * Returns 0 if request is allowed, or positive wait time in ms if bucket rate limit reached.
     * For api.data.gov.my, use maxPerMinute = 4 per category bucket.
     */
    fun checkRateLimit(bucket: String, maxPerMinute: Int = 4): Long {
        val now = System.currentTimeMillis()
        if (isNativeLoaded) {
            return runCatching { nativeCheckRateLimit(bucket, now, maxPerMinute) }.getOrDefault(0L)
        }
        return 0L
    }

    fun compressCache(input: ByteArray): ByteArray {
        if (isNativeLoaded) {
            val nativeRes = runCatching { nativeCompressCache(input) }.getOrNull()
            if (nativeRes != null) return nativeRes
        }
        val out = ByteArrayOutputStream()
        DeflaterOutputStream(out).use { it.write(input) }
        return out.toByteArray()
    }

    fun decompressCache(input: ByteArray): ByteArray {
        if (isNativeLoaded) {
            val nativeRes = runCatching { nativeDecompressCache(input) }.getOrNull()
            if (nativeRes != null) return nativeRes
        }
        return InflaterInputStream(ByteArrayInputStream(input)).use { it.readBytes() }
    }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        if (isNativeLoaded) {
            return runCatching { nativeHaversineKm(lat1, lon1, lat2, lon2) }
                .getOrElse { fallbackHaversineKm(lat1, lon1, lat2, lon2) }
        }
        return fallbackHaversineKm(lat1, lon1, lat2, lon2)
    }

    fun filterJsonArray(
        jsonArray: String,
        query: String,
        fieldNamesCsv: String = "",
        limit: Int = 100
    ): String {
        if (isNativeLoaded) {
            return runCatching { nativeFilterJsonArray(jsonArray, query, fieldNamesCsv, limit) }
                .getOrDefault("[]")
        }
        return jsonArray
    }

    private fun fallbackHaversineKm(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val earthRadiusKm = 6371.0088
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(max(0.0, 1.0 - a)))
        return earthRadiusKm * c
    }
}
