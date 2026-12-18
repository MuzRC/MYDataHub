package com.muzrc.mydatahub.core.updater

import kotlinx.serialization.Serializable

@Serializable
data class RemoteVersionInfo(
    val latestVersion: String = "",
    val versionCode: Int = 0,
    val releaseNotes: String = "",
    val downloadUrl: String = "",
    val updatedAt: String = ""
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val currentVersion: String) : UpdateUiState
    data class Available(val info: RemoteVersionInfo) : UpdateUiState
    data class Downloading(
        val versionName: String,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val progressPercent: Int
    ) : UpdateUiState
    data class Verifying(val versionName: String) : UpdateUiState
    data class ReadyToInstall(
        val versionName: String,
        val apkPath: String,
        val autoInstallLaunched: Boolean = false
    ) : UpdateUiState
    data class Error(val message: String) : UpdateUiState
}
