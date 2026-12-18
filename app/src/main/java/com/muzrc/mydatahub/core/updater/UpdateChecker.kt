package com.muzrc.mydatahub.core.updater

import com.muzrc.mydatahub.BuildConfig
import com.muzrc.mydatahub.core.network.HttpClientProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.CacheControl
import okhttp3.Request

object UpdateChecker {

    private val json = Json { ignoreUnknownKeys = true }

    private fun versionJsonUrl(): String =
        "https://raw.githubusercontent.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/main/version.json?t=${System.currentTimeMillis()}"

    private fun githubReleaseApiUrl(): String =
        "https://api.github.com/repos/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases/latest"

    suspend fun checkLatestVersion(): Result<RemoteVersionInfo?> = withContext(Dispatchers.IO) {
        val primary = runCatching { fetchFromVersionJson() }.getOrNull()
        if (primary != null && primary.downloadUrl.isNotBlank()) {
            return@withContext Result.success(primary)
        }
        runCatching { fetchFromReleasesApi() }
    }

    fun isNewerThanInstalled(remote: RemoteVersionInfo): Boolean {
        if (remote.versionCode > 0 && BuildConfig.VERSION_CODE > 0) {
            if (remote.versionCode > BuildConfig.VERSION_CODE) return true
            if (remote.versionCode < BuildConfig.VERSION_CODE) return false
        }
        return compareSemVer(remote.latestVersion, BuildConfig.VERSION_NAME) > 0
    }

    private fun fetchFromVersionJson(): RemoteVersionInfo? {
        val request = Request.Builder()
            .url(versionJsonUrl())
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("User-Agent", "MYDataHub-Android/${BuildConfig.VERSION_NAME}")
            .build()

        HttpClientProvider.apiClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string().orEmpty()
            if (body.isBlank()) return null
            return json.decodeFromString<RemoteVersionInfo>(body)
        }
    }

    private fun fetchFromReleasesApi(): RemoteVersionInfo? {
        val request = Request.Builder()
            .url(githubReleaseApiUrl())
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "MYDataHub-Android/${BuildConfig.VERSION_NAME}")
            .build()

        HttpClientProvider.apiClient.newCall(request).execute().use { resp ->
            if (resp.code == 404) return null
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val body = resp.body?.string().orEmpty()
            val root = json.parseToJsonElement(body).jsonObject
            val tag = root["tag_name"]?.jsonPrimitive?.content.orEmpty().removePrefix("v")
            val notes = root["body"]?.jsonPrimitive?.content.orEmpty()
            val assets = root["assets"]?.jsonArray.orEmpty()
            val apkUrl = assets.firstOrNull { asset ->
                val name = asset.jsonObject["name"]?.jsonPrimitive?.content.orEmpty()
                name.endsWith(".apk", ignoreCase = true)
            }?.jsonObject?.get("browser_download_url")?.jsonPrimitive?.content.orEmpty()

            if (tag.isBlank() || apkUrl.isBlank()) return null

            return RemoteVersionInfo(
                latestVersion = tag,
                versionCode = 0,
                releaseNotes = notes,
                downloadUrl = apkUrl
            )
        }
    }

    private fun compareSemVer(a: String, b: String): Int {
        val cleanA = a.removePrefix("v").substringBefore("-").split(".").map { it.toIntOrNull() ?: 0 }
        val cleanB = b.removePrefix("v").substringBefore("-").split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(cleanA.size, cleanB.size)
        for (i in 0 until maxLen) {
            val va = cleanA.getOrElse(i) { 0 }
            val vb = cleanB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }
}
