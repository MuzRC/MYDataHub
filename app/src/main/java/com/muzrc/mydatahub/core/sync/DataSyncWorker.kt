package com.muzrc.mydatahub.core.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.muzrc.mydatahub.MYDataHubApp
import com.muzrc.mydatahub.core.location.MalaysiaLocations
import com.muzrc.mydatahub.core.notifications.AppNotificationHelper
import com.muzrc.mydatahub.core.preferences.AppLanguage
import com.muzrc.mydatahub.core.updater.UpdateChecker
import com.muzrc.mydatahub.core.updater.UpdateStateHolder
import com.muzrc.mydatahub.core.updater.UpdateUiState
import com.muzrc.mydatahub.data.pricecatcher.PriceCatcherAutoSyncResult
import com.muzrc.mydatahub.data.weather.WarningFormatter
import com.muzrc.mydatahub.ui.components.DataFeedStatus
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.flow.first

/**
 * Background periodic sync worker for MYDataHub.
 * Respects api.data.gov.my rate limits via RustCore + LocalCacheManager TTLs,
 * refreshes caches & daily PriceCatcher CSVs silently over Wi-Fi or mobile data,
 * and posts anti-spam notifications to the Android notification bar.
 */
class DataSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        private const val FUEL_SYNC_MIN_INTERVAL_MS = 6L * 60L * 60L * 1000L          // 6 hours
        private const val PRICECATCHER_SYNC_MIN_INTERVAL_MS = 24L * 60L * 60L * 1000L // 24 hours (daily)
        private const val FLOOD_SYNC_MIN_INTERVAL_MS = 15L * 60L * 1000L              // 15 minutes
        private const val APP_CHECK_MIN_INTERVAL_MS = 2L * 60L * 60L * 1000L          // 2 hours
        private const val QUAKE_ALERT_MIN_MAG = 5.0
        private const val QUAKE_ALERT_NEAR_KM = 500.0
    }

    override suspend fun doWork(): Result {
        val app = applicationContext as? MYDataHubApp ?: return Result.success()
        val prefsRepo = app.preferencesRepository
        val prefs = prefsRepo.preferencesFlow.first()

        if (!prefs.autoSyncEnabled) {
            return Result.success()
        }

        val tracking = prefsRepo.readTrackingState()
        val now = System.currentTimeMillis()

        // 1. Sync Weather Forecast, Warnings & Earthquakes (TTL-guarded & Rust rate-limited)
        runCatching {
            val bundle = app.weatherRepository.loadWeatherBundle(
                state = prefs.selectedState,
                district = prefs.selectedDistrict,
                forceRefresh = false
            )

            // 1a. Weather Warnings Notification (strict active-district filtering + anti-spam + read check)
            if (prefs.notifyWeatherWarnings && bundle.warnings.isNotEmpty()) {
                val formatted = WarningFormatter.formatList(
                    warnings = bundle.warnings,
                    language = prefs.language,
                    userState = prefs.selectedState,
                    userDistrict = prefs.selectedDistrict
                )
                val unread = formatted.filter {
                    WarningFormatter.warningKey(it.raw) !in prefs.readWarningIds
                }
                val relevant = if (prefs.notifyWarningsMyStateOnly) {
                    // Only trigger when the user's active district is explicitly listed
                    unread.filter { it.affectsUserDistrict }
                } else {
                    unread
                }
                val top = relevant.firstOrNull()
                if (top != null) {
                    val sig = "${top.raw.issuedAt}|${top.raw.titleBm}|${top.raw.headingBm}"
                    if (sig != tracking.lastWarningSig) {
                        val notifTitle = when {
                            top.affectsUserDistrict -> "${top.badgeTitle} (${prefs.selectedDistrict})"
                            top.affectsUserLocation -> "${top.badgeTitle} (${prefs.selectedState})"
                            else -> top.badgeTitle
                        }
                        AppNotificationHelper.notifyWeatherWarning(
                            context = applicationContext,
                            title = notifTitle,
                            summary = top.summaryPreview
                        )
                        prefsRepo.saveLastWarningSig(sig)
                    }
                }
            }

            // 1b. Significant or Nearby Earthquake Notification (anti-spam)
            if (prefs.notifyEarthquakes && bundle.earthquakes.isNotEmpty()) {
                val notable = bundle.earthquakes.firstOrNull { q ->
                    q.magnitude >= QUAKE_ALERT_MIN_MAG ||
                        (q.distanceFromUserKm != null && q.distanceFromUserKm <= QUAKE_ALERT_NEAR_KM)
                }
                if (notable != null) {
                    val sig = "${notable.localDateTime}|${notable.location}|${notable.magnitude}"
                    if (sig != tracking.lastQuakeSig) {
                        val distPart = notable.distanceFromUserKm?.let {
                            if (prefs.language == AppLanguage.EN) {
                                " • %.0f km from ${prefs.selectedDistrict}".format(it)
                            } else {
                                " • %.0f km dari ${prefs.selectedDistrict}".format(it)
                            }
                        }.orEmpty()
                        val title = if (prefs.language == AppLanguage.EN) {
                            "Earthquake M%.1f — ${notable.location}".format(notable.magnitude)
                        } else {
                            "Gempa Bumi M%.1f — ${notable.location}".format(notable.magnitude)
                        }
                        val formattedTime = WarningFormatter.formatDateTime(notable.localDateTime, prefs.language)
                        val body = "$formattedTime$distPart"
                        AppNotificationHelper.notifyEarthquake(
                            context = applicationContext,
                            title = title,
                            summary = body
                        )
                        prefsRepo.saveLastQuakeSig(sig)
                    }
                }
            }
        }


        // 1c. InfoBencana JKM v2 Active Flood & PPS Monitoring (anti-spam, scope-aware)
        if (prefs.notifyFloodPps && now - tracking.lastFloodSyncEpochMs >= FLOOD_SYNC_MIN_INTERVAL_MS) {
            runCatching {
                val floodBundle = app.floodRepository.loadFloodPpsBundle(
                    state = prefs.selectedState,
                    district = prefs.selectedDistrict,
                    forceRefresh = false
                )
                if (floodBundle.ppsStatus !is DataFeedStatus.Error) {
                    val scopedPps = if (prefs.notifyFloodPpsMyStateOnly) {
                        floodBundle.allActivePps.filter { it.stateKey == floodBundle.userStateKey }
                    } else {
                        floodBundle.allActivePps
                    }

                    if (scopedPps.isEmpty()) {
                        // Clear previous signature when all PPS close so future openings alert cleanly
                        if (tracking.lastFloodPpsSig.isNotEmpty()) {
                            prefsRepo.saveFloodSyncResult("", now)
                        } else {
                            prefsRepo.saveFloodCheckTimestamp(now)
                        }
                    } else {
                        val scopeTag = if (prefs.notifyFloodPpsMyStateOnly) {
                            floodBundle.userStateKey
                        } else {
                            "all_my"
                        }
                        val idsSig = scopedPps.map { it.id }.sorted().joinToString(",")
                        val sig = "$scopeTag|$idsSig"

                        if (sig != tracking.lastFloodPpsSig) {
                            val districtMatches = scopedPps.filter {
                                matchesUserDistrict(it.district, prefs.selectedDistrict)
                            }
                            val totalPps = scopedPps.size
                            val totalVictims = scopedPps.sumOf { it.victims }
                            val totalFamilies = scopedPps.sumOf { it.families }
                            val nf = NumberFormat.getIntegerInstance(Locale.US)
                            val victimsStr = nf.format(totalVictims)
                            val familiesStr = nf.format(totalFamilies)

                            val topCenter = (districtMatches.firstOrNull() ?: scopedPps.first())
                            val topLabel = if (topCenter.district.isNotBlank()) {
                                "${topCenter.name} (${topCenter.district})"
                            } else {
                                topCenter.name
                            }

                            val title = when {
                                districtMatches.isNotEmpty() -> {
                                    if (prefs.language == AppLanguage.EN) {
                                        "Active PPS in ${prefs.selectedDistrict} (${districtMatches.size} PPS)"
                                    } else {
                                        "PPS Aktif di ${prefs.selectedDistrict} (${districtMatches.size} PPS)"
                                    }
                                }
                                prefs.notifyFloodPpsMyStateOnly -> {
                                    if (prefs.language == AppLanguage.EN) {
                                        "Active PPS in ${prefs.selectedState} ($totalPps PPS)"
                                    } else {
                                        "PPS Aktif di ${prefs.selectedState} ($totalPps PPS)"
                                    }
                                }
                                else -> {
                                    if (prefs.language == AppLanguage.EN) {
                                        "Active PPS Malaysia ($totalPps PPS)"
                                    } else {
                                        "PPS Aktif Malaysia ($totalPps PPS)"
                                    }
                                }
                            }

                            val body = if (prefs.language == AppLanguage.EN) {
                                "$victimsStr evacuees ($familiesStr families) • $topLabel"
                            } else {
                                "$victimsStr mangsa ($familiesStr keluarga) • $topLabel"
                            }

                            AppNotificationHelper.notifyFloodPps(
                                context = applicationContext,
                                title = title,
                                summary = body
                            )
                            prefsRepo.saveFloodSyncResult(sig, now)
                        } else {
                            prefsRepo.saveFloodCheckTimestamp(now)
                        }
                    }
                }
            }
        }

        // 2. Staggered Weekly Fuel Prices Sync (separate "data-catalogue" bucket, every 6h)
        if (now - tracking.lastFuelSyncEpochMs >= FUEL_SYNC_MIN_INTERVAL_MS) {
            runCatching {
                val fuelBundle = app.fuelRepository.loadFuelPrices(forceRefresh = false)
                val latest = fuelBundle.latest
                if (latest != null) {
                    val prevDate = tracking.lastFuelDate
                    // Only notify when a brand-new effective date arrives (avoid notifying on first baseline sync)
                    if (prefs.notifyDataUpdates && prevDate.isNotBlank() && latest.date != prevDate) {
                        val userLoc = MalaysiaLocations.find(prefs.selectedState, prefs.selectedDistrict)
                        val dieselVal = if (userLoc.isEastMalaysia) latest.dieselEastMsia else latest.dieselPeninsular
                        val dieselTag = if (userLoc.isEastMalaysia) "Diesel S/S/L" else "Diesel Sem."
                        val title = if (prefs.language == AppLanguage.EN) {
                            "New Weekly Fuel Prices (${latest.date})"
                        } else {
                            "Harga Minyak Mingguan Baharu (${latest.date})"
                        }
                        val body = "RON95 RM %.2f • RON97 RM %.2f • $dieselTag RM %.2f".format(
                            latest.ron95 ?: 0.0,
                            latest.ron97 ?: 0.0,
                            dieselVal ?: 0.0
                        )
                        AppNotificationHelper.notifyDataUpdate(
                            context = applicationContext,
                            title = title,
                            summary = body,
                            navTarget = AppNotificationHelper.TARGET_FUEL
                        )
                    }
                    prefsRepo.saveFuelSyncResult(latest.date, now)
                }
            }
        }

        // 2b. Daily Auto-Update PriceCatcher (runs once every 24h over Wi-Fi/Mobile Data when initialized)
        if (now - tracking.lastPriceCatcherSyncEpochMs >= PRICECATCHER_SYNC_MIN_INTERVAL_MS &&
            app.priceCatcherRepository.hasAnyDownloadedData()
        ) {
            runCatching {
                val prevCachedDate = app.priceCatcherRepository
                    .loadCachedReadyState(prefs.selectedState)
                    ?.meta
                    ?.latestDate
                    .orEmpty()
                val baselineDate = tracking.lastPriceCatcherDate.ifBlank { prevCachedDate }

                when (val pcRes = app.priceCatcherRepository.autoSyncDailyForState(prefs.selectedState)) {
                    is PriceCatcherAutoSyncResult.Updated -> {
                        val meta = pcRes.ready.meta
                        val newDate = meta.latestDate.ifBlank { pcRes.ready.sourceMonthTag }
                        if (prefs.notifyDataUpdates && newDate.isNotBlank() && newDate != baselineDate) {
                            val title = if (prefs.language == AppLanguage.EN) {
                                "PriceCatcher Updated ($newDate)"
                            } else {
                                "Harga PriceCatcher Dikemas Kini ($newDate)"
                            }
                            val body = if (prefs.language == AppLanguage.EN) {
                                "${meta.state} • ${meta.totalItems} items across ${meta.totalPremises} stores ready."
                            } else {
                                "${meta.state} • ${meta.totalItems} barang di ${meta.totalPremises} premis sedia disemak."
                            }
                            AppNotificationHelper.notifyDataUpdate(
                                context = applicationContext,
                                title = title,
                                summary = body,
                                navTarget = AppNotificationHelper.TARGET_PRICECATCHER
                            )
                        }
                        prefsRepo.savePriceCatcherSyncResult(newDate, now)
                    }
                    is PriceCatcherAutoSyncResult.Unchanged -> {
                        val currentDate = pcRes.ready.meta.latestDate.ifBlank { baselineDate }
                        prefsRepo.savePriceCatcherSyncResult(currentDate, now)
                    }
                    is PriceCatcherAutoSyncResult.Failed -> {
                        // Do not advance timestamp on network failure so WorkManager can retry next window
                    }
                }
            }
        }

        // 3. Periodic App Update Check (version.json on GitHub, every 2h)
        if (now - tracking.lastAppCheckEpochMs >= APP_CHECK_MIN_INTERVAL_MS) {
            runCatching {
                val res = UpdateChecker.checkLatestVersion()
                val remote = res.getOrNull()
                if (remote != null && UpdateChecker.isNewerThanInstalled(remote)) {
                    // Expose to in-app floating banner if app process is warm
                    if (UpdateStateHolder.state.value is UpdateUiState.Idle ||
                        UpdateStateHolder.state.value is UpdateUiState.UpToDate
                    ) {
                        UpdateStateHolder.update(UpdateUiState.Available(remote))
                    }

                    val alreadyNotified = remote.versionCode == tracking.lastAppVersionCode &&
                        remote.latestVersion == tracking.lastAppVersionName
                    if (prefs.notifyAppUpdates && !alreadyNotified) {
                        AppNotificationHelper.notifyAppUpdate(
                            context = applicationContext,
                            versionName = remote.latestVersion,
                            releaseNotes = remote.releaseNotes,
                            language = prefs.language
                        )
                        prefsRepo.saveAppUpdateNotified(remote.versionCode, remote.latestVersion, now)
                    } else {
                        prefsRepo.saveAppCheckTimestamp(now)
                    }
                } else {
                    prefsRepo.saveAppCheckTimestamp(now)
                }
            }
        }

        return Result.success()
    }

    private fun matchesUserDistrict(ppsDistrict: String, userDistrict: String): Boolean {
        val a = ppsDistrict.trim().lowercase()
        val b = userDistrict.trim().lowercase()
        if (a.isBlank() || b.isBlank()) return false
        return a == b || a.contains(b) || b.contains(a)
    }
}
