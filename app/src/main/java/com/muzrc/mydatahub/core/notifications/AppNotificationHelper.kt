package com.muzrc.mydatahub.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.muzrc.mydatahub.MainActivity
import com.muzrc.mydatahub.R
import com.muzrc.mydatahub.core.preferences.AppLanguage

object AppNotificationHelper {

    const val CHANNEL_WEATHER_WARNINGS = "mydatahub_alerts_weather"
    const val CHANNEL_EARTHQUAKES = "mydatahub_alerts_quake"
    const val CHANNEL_FLOOD_PPS = "mydatahub_alerts_flood_pps"
    const val CHANNEL_DATA_UPDATES = "mydatahub_data_updates"
    const val CHANNEL_APP_UPDATES = "mydatahub_app_updates"

    const val EXTRA_NAV_TARGET = "extra_nav_target"
    const val TARGET_WEATHER_ALERTS = "weather_alerts"
    const val TARGET_WEATHER_QUAKES = "weather_quakes"
    const val TARGET_FLOOD_PPS = "flood_pps"
    const val TARGET_FUEL = "fuel"
    const val TARGET_PRICECATCHER = "pricecatcher"
    const val TARGET_APP_UPDATE = "app_update"

    private const val NOTIF_ID_WEATHER_WARNING = 8101
    private const val NOTIF_ID_EARTHQUAKE = 8102
    private const val NOTIF_ID_DATA_UPDATE = 8103
    private const val NOTIF_ID_APP_UPDATE = 8104
    private const val NOTIF_ID_PRICECATCHER_UPDATE = 8105
    private const val NOTIF_ID_FLOOD_PPS = 8106
    private const val NOTIF_ID_TEST = 8199

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channels = listOf(
            NotificationChannel(
                CHANNEL_WEATHER_WARNINGS,
                "Amaran Cuaca (MET)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Amaran cuaca buruk, ribut petir dan laut bergelora daripada MET Malaysia"
            },
            NotificationChannel(
                CHANNEL_EARTHQUAKES,
                "Gempa Bumi (MET)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Makluman kejadian gempa bumi terkini"
            },
            NotificationChannel(
                CHANNEL_FLOOD_PPS,
                "Banjir & PPS (JKM)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Makluman pembukaan Pusat Pemindahan Sementara (PPS) daripada InfoBencana JKM"
            },
            NotificationChannel(
                CHANNEL_DATA_UPDATES,
                "Kemas Kini Data",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Kemas kini harga minyak mingguan, PriceCatcher harian dan data kategori terpilih"
            },
            NotificationChannel(
                CHANNEL_APP_UPDATES,
                "Kemas Kini Aplikasi",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Makluman apabila versi baharu MYDataHub tersedia"
            }
        )
        channels.forEach { nm.createNotificationChannel(it) }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notifyWeatherWarning(
        context: Context,
        title: String,
        summary: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        postNotification(
            context = context,
            channelId = CHANNEL_WEATHER_WARNINGS,
            notificationId = NOTIF_ID_WEATHER_WARNING,
            title = title,
            body = summary,
            navTarget = TARGET_WEATHER_ALERTS,
            priority = NotificationCompat.PRIORITY_HIGH
        )
    }

    fun notifyEarthquake(
        context: Context,
        title: String,
        summary: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        postNotification(
            context = context,
            channelId = CHANNEL_EARTHQUAKES,
            notificationId = NOTIF_ID_EARTHQUAKE,
            title = title,
            body = summary,
            navTarget = TARGET_WEATHER_QUAKES,
            priority = NotificationCompat.PRIORITY_HIGH
        )
    }

    fun notifyFloodPps(
        context: Context,
        title: String,
        summary: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        postNotification(
            context = context,
            channelId = CHANNEL_FLOOD_PPS,
            notificationId = NOTIF_ID_FLOOD_PPS,
            title = title,
            body = summary,
            navTarget = TARGET_FLOOD_PPS,
            priority = NotificationCompat.PRIORITY_HIGH
        )
    }

    fun notifyDataUpdate(
        context: Context,
        title: String,
        summary: String,
        navTarget: String = TARGET_FUEL
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val notifId = if (navTarget == TARGET_PRICECATCHER) {
            NOTIF_ID_PRICECATCHER_UPDATE
        } else {
            NOTIF_ID_DATA_UPDATE
        }
        postNotification(
            context = context,
            channelId = CHANNEL_DATA_UPDATES,
            notificationId = notifId,
            title = title,
            body = summary,
            navTarget = navTarget,
            priority = NotificationCompat.PRIORITY_DEFAULT
        )
    }

    fun notifyAppUpdate(
        context: Context,
        versionName: String,
        releaseNotes: String,
        language: AppLanguage
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val title = if (language == AppLanguage.EN) {
            "MYDataHub v$versionName available"
        } else {
            "Kemas kini MYDataHub v$versionName tersedia"
        }
        val body = releaseNotes.ifBlank {
            if (language == AppLanguage.EN) {
                "Tap to open MYDataHub and choose Download Now or Later."
            } else {
                "Ketik untuk buka MYDataHub dan pilih Muat Turun Sekarang atau Nanti."
            }
        }
        postNotification(
            context = context,
            channelId = CHANNEL_APP_UPDATES,
            notificationId = NOTIF_ID_APP_UPDATE,
            title = title,
            body = body,
            navTarget = TARGET_APP_UPDATE,
            priority = NotificationCompat.PRIORITY_DEFAULT
        )
    }

    fun showTestNotification(context: Context, language: AppLanguage): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)
        val title = if (language == AppLanguage.EN) {
            "MYDataHub Notifications Active"
        } else {
            "Notifikasi MYDataHub Aktif"
        }
        val body = if (language == AppLanguage.EN) {
            "Weather warnings, data updates, and new app releases will appear here cleanly."
        } else {
            "Amaran cuaca, kemas kini data, dan versi baharu app akan dipaparkan di sini."
        }
        postNotification(
            context = context,
            channelId = CHANNEL_DATA_UPDATES,
            notificationId = NOTIF_ID_TEST,
            title = title,
            body = body,
            navTarget = TARGET_WEATHER_ALERTS,
            priority = NotificationCompat.PRIORITY_DEFAULT
        )
        return true
    }

    private fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        navTarget: String,
        priority: Int
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAV_TARGET, navTarget)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(notificationId, notification)
    }
}
