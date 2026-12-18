package com.muzrc.mydatahub.core.updater

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.muzrc.mydatahub.MainActivity
import com.muzrc.mydatahub.R
import com.muzrc.mydatahub.core.network.HttpClientProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile

class UpdateDownloadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    private val notificationManager by lazy {
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL -> {
                downloadJob?.cancel()
                releaseLocks()
                UpdateStateHolder.reset()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_START -> {
                val url = intent.getStringExtra(EXTRA_URL).orEmpty()
                val version = intent.getStringExtra(EXTRA_VERSION).orEmpty()
                if (url.isBlank()) {
                    stopSelf()
                    return START_NOT_STICKY
                }

                startForegroundSafe(
                    buildProgressNotification(
                        version = version,
                        progress = 0,
                        indeterminate = true
                    )
                )

                downloadJob?.cancel()
                downloadJob = serviceScope.launch {
                    runDownloadPipeline(url, version)
                }
            }
        }
        return START_REDELIVER_INTENT
    }

    private suspend fun runDownloadPipeline(url: String, version: String) {
        acquireLocks()
        val updatesDir = File(cacheDir, "updates").apply { mkdirs() }
        val partFile = File(updatesDir, "MYDataHub-v${version}.apk.part")
        val finalFile = File(updatesDir, "MYDataHub-v${version}.apk")

        try {
            updatesDir.listFiles()?.forEach { f ->
                if (f.name != partFile.name && f.name != finalFile.name) {
                    f.delete()
                }
            }

            if (finalFile.exists() && ApkInstallerHelper.isValidApkFile(applicationContext, finalFile)) {
                finishAndTriggerInstall(version, finalFile)
                return
            } else {
                finalFile.delete()
            }

            UpdateStateHolder.update(
                UpdateUiState.Downloading(
                    versionName = version,
                    downloadedBytes = 0L,
                    totalBytes = -1L,
                    progressPercent = 0
                )
            )

            downloadWithResume(url, version, partFile)

            UpdateStateHolder.update(UpdateUiState.Verifying(version))

            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }

            val valid = ApkInstallerHelper.isValidApkFile(applicationContext, finalFile)
            if (!valid) {
                finalFile.delete()
                throw IllegalStateException("Fail APK tidak sah atau tidak lengkap / Invalid APK archive.")
            }

            finishAndTriggerInstall(version, finalFile)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            UpdateStateHolder.update(
                UpdateUiState.Error(t.message ?: "Muat turun gagal / Download failed")
            )
            releaseLocks()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private suspend fun downloadWithResume(url: String, version: String, partFile: File) {
        var attempt = 0
        val maxAttempts = 3

        while (attempt < maxAttempts) {
            attempt++
            val existingBytes = if (partFile.exists()) partFile.length() else 0L

            val reqBuilder = Request.Builder()
                .url(url)
                .header("User-Agent", "MYDataHub-Android-Updater")
            if (existingBytes > 0L) {
                reqBuilder.header("Range", "bytes=$existingBytes-")
            }

            try {
                HttpClientProvider.downloadClient.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 206) {
                        if (resp.code == 416) {
                            partFile.delete()
                            throw IllegalStateException("HTTP 416 retry")
                        }
                        throw IllegalStateException("HTTP ${resp.code}")
                    }

                    val body = resp.body ?: throw IllegalStateException("Empty body")
                    val isResume = resp.code == 206 && existingBytes > 0L
                    val contentLen = body.contentLength()
                    val totalBytes = if (contentLen > 0L) {
                        if (isResume) existingBytes + contentLen else contentLen
                    } else {
                        -1L
                    }

                    var downloaded = if (isResume) existingBytes else 0L
                    var lastNotifyTime = 0L
                    var lastPercent = -1

                    body.byteStream().use { input ->
                        if (isResume) {
                            RandomAccessFile(partFile, "rw").use { raf ->
                                raf.seek(existingBytes)
                                val buffer = ByteArray(16 * 1024)
                                while (serviceScope.isActive) {
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    raf.write(buffer, 0, read)
                                    downloaded += read
                                    val now = System.currentTimeMillis()
                                    val pct = if (totalBytes > 0L) {
                                        ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                    } else 0

                                    if (now - lastNotifyTime >= 400L || pct >= lastPercent + 2 || pct == 100) {
                                        lastNotifyTime = now
                                        lastPercent = pct
                                        publishProgress(version, downloaded, totalBytes, pct)
                                    }
                                }
                            }
                        } else {
                            FileOutputStream(partFile, false).use { output ->
                                val buffer = ByteArray(16 * 1024)
                                while (serviceScope.isActive) {
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    output.write(buffer, 0, read)
                                    downloaded += read
                                    val now = System.currentTimeMillis()
                                    val pct = if (totalBytes > 0L) {
                                        ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                    } else 0

                                    if (now - lastNotifyTime >= 400L || pct >= lastPercent + 2 || pct == 100) {
                                        lastNotifyTime = now
                                        lastPercent = pct
                                        publishProgress(version, downloaded, totalBytes, pct)
                                    }
                                }
                            }
                        }
                    }
                    return
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (attempt >= maxAttempts) throw e
            }
        }
    }

    private fun publishProgress(version: String, downloaded: Long, total: Long, pct: Int) {
        UpdateStateHolder.update(
            UpdateUiState.Downloading(
                versionName = version,
                downloadedBytes = downloaded,
                totalBytes = total,
                progressPercent = pct
            )
        )
        notificationManager.notify(
            PROGRESS_NOTIFICATION_ID,
            buildProgressNotification(
                version = version,
                progress = pct,
                indeterminate = total <= 0L
            )
        )
    }

    private fun finishAndTriggerInstall(version: String, apkFile: File) {
        releaseLocks()
        UpdateStateHolder.update(
            UpdateUiState.ReadyToInstall(
                versionName = version,
                apkPath = apkFile.absolutePath,
                autoInstallLaunched = false
            )
        )

        val installIntent = ApkInstallerHelper.buildInstallIntent(applicationContext, apkFile)
        val installPendingIntent = PendingIntent.getActivity(
            applicationContext,
            1002,
            installIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val doneNotif = NotificationCompat.Builder(this, CHANNEL_COMPLETE_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("MYDataHub v$version sedia dipasang")
            .setContentText("Ketik di sini untuk pasang kemas kini / Tap to install update")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(installPendingIntent)
            .build()

        stopForeground(STOP_FOREGROUND_REMOVE)
        notificationManager.notify(COMPLETE_NOTIFICATION_ID, doneNotif)

        Handler(Looper.getMainLooper()).postDelayed({
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (pm.isInteractive && ApkInstallerHelper.canRequestPackageInstalls(applicationContext)) {
                val launched = ApkInstallerHelper.launchInstaller(applicationContext, apkFile)
                if (launched) {
                    UpdateStateHolder.markAutoInstallLaunched()
                }
            }
            stopSelf()
        }, 300L)
    }

    private fun startForegroundSafe(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                PROGRESS_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(PROGRESS_NOTIFICATION_ID, notification)
        }
    }

    private fun buildProgressNotification(
        version: String,
        progress: Int,
        indeterminate: Boolean
    ): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            1000,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = PendingIntent.getService(
            this,
            1001,
            Intent(this, UpdateDownloadService::class.java).apply {
                action = ACTION_CANCEL
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val subtitle = if (indeterminate) {
            "Menyambung muat turun..."
        } else {
            "Memuat turun v$version ($progress%) • Skrin off disokong"
        }

        return NotificationCompat.Builder(this, CHANNEL_PROGRESS_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Kemas Kini MYDataHub")
            .setContentText(subtitle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setProgress(100, progress, indeterminate)
            .setContentIntent(openAppIntent)
            .addAction(0, "Batal", cancelIntent)
            .build()
    }

    private fun ensureChannels() {
        val progressChannel = NotificationChannel(
            CHANNEL_PROGRESS_ID,
            "Muat Turun Kemas Kini",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Kemajuan muat turun kemas kini MYDataHub di latar belakang"
            setShowBadge(false)
        }

        val completeChannel = NotificationChannel(
            CHANNEL_COMPLETE_ID,
            "Kemas Kini Sedia Dipasang",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Makluman apabila fail APK selesai dimuat turun"
        }

        notificationManager.createNotificationChannel(progressChannel)
        notificationManager.createNotificationChannel(completeChannel)
    }

    private fun acquireLocks() {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (wakeLock == null) {
                wakeLock = pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "MYDataHub:ApkUpdateWakeLock"
                ).apply { setReferenceCounted(false) }
            }
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(30L * 60L * 1000L)
            }
        }
        runCatching {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            if (wifiLock == null) {
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    @Suppress("DEPRECATION")
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                wifiLock = wm.createWifiLock(mode, "MYDataHub:ApkUpdateWifiLock").apply {
                    setReferenceCounted(false)
                }
            }
            if (wifiLock?.isHeld == false) {
                wifiLock?.acquire()
            }
        }
    }

    private fun releaseLocks() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        runCatching {
            if (wifiLock?.isHeld == true) wifiLock?.release()
        }
    }

    override fun onDestroy() {
        releaseLocks()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_PROGRESS_ID = "mydatahub_update_progress"
        private const val CHANNEL_COMPLETE_ID = "mydatahub_update_complete"
        private const val PROGRESS_NOTIFICATION_ID = 7001
        private const val COMPLETE_NOTIFICATION_ID = 7002

        const val ACTION_START = "com.muzrc.mydatahub.action.START_UPDATE_DOWNLOAD"
        const val ACTION_CANCEL = "com.muzrc.mydatahub.action.CANCEL_UPDATE_DOWNLOAD"
        const val EXTRA_URL = "extra_url"
        const val EXTRA_VERSION = "extra_version"

        fun startDownload(context: Context, downloadUrl: String, versionName: String) {
            val intent = Intent(context, UpdateDownloadService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_URL, downloadUrl)
                putExtra(EXTRA_VERSION, versionName)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun cancelDownload(context: Context) {
            val intent = Intent(context, UpdateDownloadService::class.java).apply {
                action = ACTION_CANCEL
            }
            context.startService(intent)
        }
    }
}
