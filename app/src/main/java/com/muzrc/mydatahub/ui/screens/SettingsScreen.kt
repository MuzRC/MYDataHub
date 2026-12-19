package com.muzrc.mydatahub.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.muzrc.mydatahub.BuildConfig
import com.muzrc.mydatahub.core.cache.LocalCacheManager
import com.muzrc.mydatahub.core.i18n.LocalAppStrings
import com.muzrc.mydatahub.core.notifications.AppNotificationHelper
import com.muzrc.mydatahub.core.preferences.AppLanguage
import com.muzrc.mydatahub.core.preferences.AppThemeMode
import com.muzrc.mydatahub.core.preferences.UserPreferences
import com.muzrc.mydatahub.core.updater.ApkInstallerHelper
import com.muzrc.mydatahub.core.updater.RemoteVersionInfo
import com.muzrc.mydatahub.core.updater.UpdateChecker
import com.muzrc.mydatahub.core.updater.UpdateDownloadService
import com.muzrc.mydatahub.core.updater.UpdateStateHolder
import com.muzrc.mydatahub.core.updater.UpdateUiState
import com.muzrc.mydatahub.data.pricecatcher.PriceCatcherRepository
import com.muzrc.mydatahub.data.vehicles.VehiclesRepository
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    updateState: UpdateUiState,
    cacheManager: LocalCacheManager,
    priceCatcherRepository: PriceCatcherRepository,
    vehiclesRepository: VehiclesRepository,
    isDetectingLocation: Boolean = false,
    locationStatusMessage: String? = null,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (AppThemeMode) -> Unit,
    onAutoSyncChange: (Boolean) -> Unit,
    onSyncIntervalChange: (Int) -> Unit,
    onNotifyWarningsChange: (Boolean) -> Unit,
    onNotifyMyStateOnlyChange: (Boolean) -> Unit,
    onNotifyQuakesChange: (Boolean) -> Unit,
    onNotifyFloodPpsChange: (Boolean) -> Unit = {},
    onNotifyFloodPpsMyStateOnlyChange: (Boolean) -> Unit = {},
    onNotifyDataUpdatesChange: (Boolean) -> Unit,
    onNotifyAppUpdatesChange: (Boolean) -> Unit,
    onAutoDetectLocationChange: (Boolean) -> Unit = {},
    onDetectCurrentLocation: () -> Unit = {},
    onOpenLocationPicker: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var cacheSizeBytes by remember { mutableLongStateOf(0L) }
    var pcStorageBytes by remember { mutableLongStateOf(0L) }
    var jpjStorageBytes by remember { mutableLongStateOf(0L) }
    var cacheStatusMsg by remember { mutableStateOf<String?>(null) }
    var testNotifMsg by remember { mutableStateOf<String?>(null) }
    var pendingDownloadInfo by remember { mutableStateOf<RemoteVersionInfo?>(null) }
    var hasNotifPermission by remember {
        mutableStateOf(AppNotificationHelper.hasNotificationPermission(context))
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || AppNotificationHelper.hasNotificationPermission(context)
        val pending = pendingDownloadInfo
        if (pending != null) {
            pendingDownloadInfo = null
            UpdateDownloadService.startDownload(context, pending.downloadUrl, pending.latestVersion)
        }
    }

    LaunchedEffect(Unit) {
        cacheSizeBytes = cacheManager.getCacheSizeBytes()
        pcStorageBytes = priceCatcherRepository.getStorageUsageBytes()
        jpjStorageBytes = vehiclesRepository.getStorageUsageBytes()
        hasNotifPermission = AppNotificationHelper.hasNotificationPermission(context)
    }

    fun startUpdateDownload(info: RemoteVersionInfo) {
        if (!ApkInstallerHelper.canRequestPackageInstalls(context)) {
            ApkInstallerHelper.openInstallPermissionSettings(context)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
            pendingDownloadInfo = info
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        UpdateDownloadService.startDownload(context, info.downloadUrl, info.latestVersion)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        // Section 1: Manual In-App Update (Rule 8 — Screen-off download + Auto-install without freeze)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.sectionUpdate,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "${strings.currentVersionLabel}: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    when (updateState) {
                        is UpdateUiState.Idle, is UpdateUiState.UpToDate -> {
                            if (updateState is UpdateUiState.UpToDate) {
                                Text(
                                    text = strings.upToDateMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        UpdateStateHolder.update(UpdateUiState.Checking)
                                        val res = UpdateChecker.checkLatestVersion()
                                        res.onSuccess { remote ->
                                            if (remote != null && UpdateChecker.isNewerThanInstalled(remote)) {
                                                UpdateStateHolder.update(UpdateUiState.Available(remote))
                                            } else {
                                                UpdateStateHolder.update(
                                                    UpdateUiState.UpToDate(BuildConfig.VERSION_NAME)
                                                )
                                            }
                                        }.onFailure { err ->
                                            UpdateStateHolder.update(
                                                UpdateUiState.Error(err.message ?: "Ralat rangkaian")
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(strings.checkUpdateBtn)
                            }
                        }

                        is UpdateUiState.Checking -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text(strings.checkingUpdate, style = MaterialTheme.typography.bodyMedium)
                            }
                        }

                        is UpdateUiState.Available -> {
                            val canInstall = ApkInstallerHelper.canRequestPackageInstalls(context)
                            Text(
                                text = "${strings.updateAvailableTitle}: v${updateState.info.latestVersion}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (updateState.info.releaseNotes.isNotBlank()) {
                                Text(
                                    text = updateState.info.releaseNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!canInstall) {
                                Text(
                                    text = strings.installPermissionHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            Button(
                                onClick = { startUpdateDownload(updateState.info) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    if (canInstall) strings.downloadAndInstallBtn
                                    else strings.grantInstallPermissionBtn
                                )
                            }
                        }

                        is UpdateUiState.Downloading -> {
                            Text(
                                text = "${strings.downloadingTitle} v${updateState.versionName} (${updateState.progressPercent}%)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (updateState.totalBytes > 0L) {
                                LinearProgressIndicator(
                                    progress = { updateState.progressPercent / 100f },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "${formatBytes(updateState.downloadedBytes)} / ${formatBytes(updateState.totalBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                            Text(
                                text = strings.screenOffSafeHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { UpdateDownloadService.cancelDownload(context) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(strings.cancelDownloadBtn)
                            }
                        }

                        is UpdateUiState.Verifying -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text(strings.verifyingApkMsg, style = MaterialTheme.typography.bodyMedium)
                            }
                        }

                        is UpdateUiState.ReadyToInstall -> {
                            Text(
                                text = "${strings.readyToInstallMsg} (v${updateState.versionName})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Button(
                                onClick = {
                                    if (!ApkInstallerHelper.canRequestPackageInstalls(context)) {
                                        ApkInstallerHelper.openInstallPermissionSettings(context)
                                    } else {
                                        ApkInstallerHelper.launchInstaller(context, File(updateState.apkPath))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(strings.installNowBtn)
                            }
                        }

                        is UpdateUiState.Error -> {
                            Text(
                                text = "${strings.updateErrorPrefix}${updateState.message}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            OutlinedButton(
                                onClick = { UpdateStateHolder.reset() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(strings.checkUpdateBtn)
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Auto-Refresh & Notification Bar Controls
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.sectionAutoSyncNotif,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Text(
                            text = strings.notifPermissionNeeded,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Button(
                            onClick = {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(strings.grantNotifPermissionBtn)
                        }
                        HorizontalDivider()
                    }

                    SettingSwitchRow(
                        title = strings.autoSyncToggleTitle,
                        subtitle = strings.autoSyncToggleSub,
                        checked = prefs.autoSyncEnabled,
                        onCheckedChange = onAutoSyncChange
                    )

                    if (prefs.autoSyncEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = strings.syncIntervalLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(15, 30, 60).forEach { mins ->
                                    FilterChip(
                                        selected = prefs.syncIntervalMinutes == mins,
                                        onClick = { onSyncIntervalChange(mins) },
                                        label = { Text("${mins}m") }
                                    )
                                }
                            }
                        }

                        HorizontalDivider()

                        SettingSwitchRow(
                            title = strings.notifyWarningsTitle,
                            checked = prefs.notifyWeatherWarnings,
                            onCheckedChange = onNotifyWarningsChange
                        )

                        if (prefs.notifyWeatherWarnings) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = strings.notifyWarningsScopeLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    FilterChip(
                                        selected = prefs.notifyWarningsMyStateOnly,
                                        onClick = { onNotifyMyStateOnlyChange(true) },
                                        label = { Text("${strings.notifyScopeMyDistrict} (${prefs.selectedDistrict})") }
                                    )
                                    FilterChip(
                                        selected = !prefs.notifyWarningsMyStateOnly,
                                        onClick = { onNotifyMyStateOnlyChange(false) },
                                        label = { Text(strings.notifyScopeAllMsia) }
                                    )
                                }
                            }
                        }

                        SettingSwitchRow(
                            title = strings.notifyQuakesTitle,
                            checked = prefs.notifyEarthquakes,
                            onCheckedChange = onNotifyQuakesChange
                        )

                        SettingSwitchRow(
                            title = strings.notifyFloodPpsTitle,
                            checked = prefs.notifyFloodPps,
                            onCheckedChange = onNotifyFloodPpsChange
                        )

                        if (prefs.notifyFloodPps) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = strings.notifyFloodPpsScopeLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    FilterChip(
                                        selected = prefs.notifyFloodPpsMyStateOnly,
                                        onClick = { onNotifyFloodPpsMyStateOnlyChange(true) },
                                        label = { Text("${strings.notifyScopeMyState} (${prefs.selectedState})") }
                                    )
                                    FilterChip(
                                        selected = !prefs.notifyFloodPpsMyStateOnly,
                                        onClick = { onNotifyFloodPpsMyStateOnlyChange(false) },
                                        label = { Text(strings.notifyScopeAllMsia) }
                                    )
                                }
                            }
                        }

                        SettingSwitchRow(
                            title = strings.notifyDataUpdatesTitle,
                            checked = prefs.notifyDataUpdates,
                            onCheckedChange = onNotifyDataUpdatesChange
                        )

                        SettingSwitchRow(
                            title = strings.notifyAppUpdatesTitle,
                            checked = prefs.notifyAppUpdates,
                            onCheckedChange = onNotifyAppUpdatesChange
                        )
                    }

                    if (testNotifMsg != null) {
                        Text(
                            text = testNotifMsg.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val sent = AppNotificationHelper.showTestNotification(context, prefs.language)
                                if (sent) {
                                    testNotifMsg = strings.testNotificationSentMsg
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(strings.testNotificationBtn)
                    }
                }
            }
        }

        // Section 3: Hybrid Global Location (Auto + Manual Fallback)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenLocationPicker() },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            if (prefs.autoDetectLocation) Icons.Rounded.MyLocation else Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strings.sectionLocation,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (prefs.autoDetectLocation) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                ) {
                                    Text(
                                        text = if (prefs.autoDetectLocation) {
                                            strings.locationModeAutoBadge
                                        } else {
                                            strings.locationModeManualBadge
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (prefs.autoDetectLocation) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${prefs.selectedDistrict}, ${prefs.selectedState}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = onOpenLocationPicker) {
                            Text(strings.changeLocation)
                        }
                    }

                    HorizontalDivider()

                    SettingSwitchRow(
                        title = strings.locationAutoToggleTitle,
                        subtitle = strings.locationAutoToggleSub,
                        checked = prefs.autoDetectLocation,
                        onCheckedChange = onAutoDetectLocationChange
                    )

                    if (!locationStatusMessage.isNullOrBlank()) {
                        Text(
                            text = locationStatusMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedButton(
                        onClick = onDetectCurrentLocation,
                        enabled = !isDetectingLocation,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isDetectingLocation) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(if (isDetectingLocation) strings.locationDetectingMsg else strings.locationDetectNowBtn)
                    }
                }
            }
        }

        // Section 4: Language & Theme
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.languageLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = prefs.language == AppLanguage.BM,
                            onClick = { onLanguageChange(AppLanguage.BM) },
                            label = { Text("Bahasa Melayu") }
                        )
                        FilterChip(
                            selected = prefs.language == AppLanguage.EN,
                            onClick = { onLanguageChange(AppLanguage.EN) },
                            label = { Text("English") }
                        )
                    }

                    HorizontalDivider()

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.themeLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = prefs.themeMode == AppThemeMode.SYSTEM,
                            onClick = { onThemeChange(AppThemeMode.SYSTEM) },
                            label = { Text(strings.themeSystem) }
                        )
                        FilterChip(
                            selected = prefs.themeMode == AppThemeMode.LIGHT,
                            onClick = { onThemeChange(AppThemeMode.LIGHT) },
                            label = { Text(strings.themeLight) }
                        )
                        FilterChip(
                            selected = prefs.themeMode == AppThemeMode.DARK,
                            onClick = { onThemeChange(AppThemeMode.DARK) },
                            label = { Text(strings.themeDark) }
                        )
                    }
                }
            }
        }

        // Section 5: Rust Compressed Cache & Offline CSV Storage
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.sectionStorage, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }

                    StorageMetricRow(label = strings.cacheSizeLabel, value = formatBytes(cacheSizeBytes))
                    StorageMetricRow(label = strings.pcStorageUsageLabel, value = formatBytes(pcStorageBytes))
                    StorageMetricRow(label = strings.vehJpjStorageLabel, value = formatBytes(jpjStorageBytes))

                    if (cacheStatusMsg != null) {
                        Text(
                            text = cacheStatusMsg.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                cacheManager.clearAll()
                                cacheSizeBytes = cacheManager.getCacheSizeBytes()
                                cacheStatusMsg = strings.apiCacheClearedMsg
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(strings.clearApiCacheOnlyBtn)
                    }

                    TextButton(
                        onClick = {
                            scope.launch {
                                cacheManager.clearAll()
                                priceCatcherRepository.clearAllData()
                                vehiclesRepository.clearAllData()
                                cacheSizeBytes = cacheManager.getCacheSizeBytes()
                                pcStorageBytes = priceCatcherRepository.getStorageUsageBytes()
                                jpjStorageBytes = vehiclesRepository.getStorageUsageBytes()
                                cacheStatusMsg = strings.cacheClearedMsg
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = strings.clearAllStorageBtn,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun StorageMetricRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "%.1f KB".format(bytes / 1024.0)
        else -> "%.2f MB".format(bytes / (1024.0 * 1024.0))
    }
}
