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

    @JvmStatic
    private external fun nativeBuildPriceCatcherIndex(
        itemsCsvPath: String,
        premisesCsvPath: String,
        pricesCsvPath: String,
        stateFilter: String,
        outputIndexPath: String
    ): String

    @JvmStatic
    private external fun nativeGetPriceCatcherMeta(
        indexPath: String
    ): String

    @JvmStatic
    private external fun nativeSearchPriceCatcherItems(
        indexPath: String,
        query: String,
        categoryFilter: String,
        districtFilter: String,
        sortMode: String,
        limit: Int
    ): String

    @JvmStatic
    private external fun nativeGetPriceCatcherItemStores(
        indexPath: String,
        itemCode: String,
        districtFilter: String
    ): String

    @JvmStatic
    private external fun nativeDecodeGtfsRealtime(
        pbBytes: ByteArray,
        userLat: Double,
        userLon: Double
    ): String

    @JvmStatic
    private external fun nativeBuildVehiclesSummary(
        csvPath: String,
        stateFilter: String,
        yearTag: String,
        outputIndexPath: String
    ): String

    @JvmStatic
    private external fun nativeGetVehiclesSummary(
        indexPath: String
    ): String

    @JvmStatic
    private external fun nativeSearchVehicleModels(
        indexPath: String,
        query: String,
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

    fun buildPriceCatcherIndex(
        itemsCsvPath: String,
        premisesCsvPath: String,
        pricesCsvPath: String,
        stateFilter: String,
        outputIndexPath: String
    ): String {
        if (!isNativeLoaded) {
            return """{"ok":false,"error":"Enjin Rust JNI tidak tersedia"}"""
        }
        return runCatching {
            nativeBuildPriceCatcherIndex(
                itemsCsvPath,
                premisesCsvPath,
                pricesCsvPath,
                stateFilter,
                outputIndexPath
            )
        }.getOrElse { err ->
            """{"ok":false,"error":"${err.message.orEmpty().replace("\"", "'")}"}"""
        }
    }

    fun getPriceCatcherMeta(indexPath: String): String {
        if (!isNativeLoaded) return """{"ok":false,"error":"native_unavailable"}"""
        return runCatching { nativeGetPriceCatcherMeta(indexPath) }
            .getOrDefault("""{"ok":false,"error":"jni_error"}""")
    }

    fun searchPriceCatcherItems(
        indexPath: String,
        query: String,
        categoryFilter: String = "",
        districtFilter: String = "",
        sortMode: String = "name",
        limit: Int = 120
    ): String {
        if (!isNativeLoaded) return "[]"
        return runCatching {
            nativeSearchPriceCatcherItems(
                indexPath,
                query,
                categoryFilter,
                districtFilter,
                sortMode,
                limit
            )
        }.getOrDefault("[]")
    }

    fun getPriceCatcherItemStores(
        indexPath: String,
        itemCode: String,
        districtFilter: String = ""
    ): String {
        if (!isNativeLoaded) return "[]"
        return runCatching {
            nativeGetPriceCatcherItemStores(indexPath, itemCode, districtFilter)
        }.getOrDefault("[]")
    }

    fun decodeGtfsRealtime(
        pbBytes: ByteArray,
        userLat: Double,
        userLon: Double
    ): String {
        if (!isNativeLoaded) {
            return """{"ok":false,"error":"Enjin Protobuf Rust tidak tersedia"}"""
        }
        return runCatching {
            nativeDecodeGtfsRealtime(pbBytes, userLat, userLon)
        }.getOrElse { err ->
            """{"ok":false,"error":"${err.message.orEmpty().replace("\"", "'")}"}"""
        }
    }

    fun buildVehiclesSummary(
        csvPath: String,
        stateFilter: String,
        yearTag: String,
        outputIndexPath: String
    ): String {
        if (!isNativeLoaded) {
            return """{"ok":false,"error":"Enjin Rust JNI tidak tersedia"}"""
        }
        return runCatching {
            nativeBuildVehiclesSummary(csvPath, stateFilter, yearTag, outputIndexPath)
        }.getOrElse { err ->
            """{"ok":false,"error":"${err.message.orEmpty().replace("\"", "'")}"}"""
        }
    }

    fun getVehiclesSummary(indexPath: String): String {
        if (!isNativeLoaded) return """{"ok":false,"error":"native_unavailable"}"""
        return runCatching { nativeGetVehiclesSummary(indexPath) }
            .getOrDefault("""{"ok":false,"error":"jni_error"}""")
    }

    fun searchVehicleModels(
        indexPath: String,
        query: String,
        limit: Int = 80
    ): String {
        if (!isNativeLoaded) return "[]"
        return runCatching { nativeSearchVehicleModels(indexPath, query, limit) }
            .getOrDefault("[]")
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
