package com.muzrc.mydatahub.core.cache

import android.content.Context
import com.muzrc.mydatahub.core.nativebridge.RustCore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest

@Serializable
data class CacheEnvelope(
    val key: String,
    val savedAtEpochMs: Long,
    val ttlMs: Long,
    val payload: String
)

data class CacheReadResult(
    val payload: String,
    val savedAtEpochMs: Long,
    val isExpired: Boolean
)

class LocalCacheManager(context: Context) {

    private val cacheDir = File(context.cacheDir, "mydatahub_zlib").apply { mkdirs() }
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun put(key: String, payload: String, ttlMs: Long) = withContext(Dispatchers.IO) {
        val envelope = CacheEnvelope(
            key = key,
            savedAtEpochMs = System.currentTimeMillis(),
            ttlMs = ttlMs,
            payload = payload
        )
        val rawBytes = json.encodeToString(envelope).toByteArray(Charsets.UTF_8)
        val compressed = RustCore.compressCache(rawBytes)
        val targetFile = fileForKey(key)
        val tempFile = File(cacheDir, "${targetFile.name}.tmp")
        tempFile.writeBytes(compressed)
        if (!tempFile.renameTo(targetFile)) {
            targetFile.writeBytes(compressed)
            tempFile.delete()
        }
    }

    suspend fun get(key: String): CacheReadResult? = withContext(Dispatchers.IO) {
        val file = fileForKey(key)
        if (!file.exists()) return@withContext null
        runCatching {
            val decompressed = RustCore.decompressCache(file.readBytes())
            val envelope = json.decodeFromString<CacheEnvelope>(decompressed.toString(Charsets.UTF_8))
            val age = System.currentTimeMillis() - envelope.savedAtEpochMs
            CacheReadResult(
                payload = envelope.payload,
                savedAtEpochMs = envelope.savedAtEpochMs,
                isExpired = age > envelope.ttlMs
            )
        }.getOrNull()
    }

    suspend fun getCacheSizeBytes(): Long = withContext(Dispatchers.IO) {
        cacheDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        cacheDir.listFiles()?.forEach { it.delete() }
    }

    private fun fileForKey(key: String): File {
        val digest = MessageDigest.getInstance("SHA-256").digest(key.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }.take(32)
        return File(cacheDir, "$hex.zcache")
    }
}
