package com.example.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R

object ProtectionNotificationManager {

    private const val CHANNEL_STATUS = "reels_block_status_channel"
    private const val CHANNEL_ALERTS = "reels_block_alerts_channel"
    private const val CHANNEL_VPN = "reels_block_vpn_channel"
    private const val CHANNEL_STUDY = "reels_block_study_channel"

    private const val NOTIF_ID_STATUS = 1001
    private const val NOTIF_ID_ALERT = 1002
    const val NOTIF_ID_VPN = 1003
    private const val NOTIF_ID_LIMIT_WARNING = 1004
    private const val NOTIF_ID_LIMIT_REACHED = 1005
    private const val NOTIF_ID_REMOTE_BROADCAST = 1006

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

            val statusChannel = NotificationChannel(
                CHANNEL_STATUS,
                context.getString(R.string.notif_channel_status_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notif_channel_status_desc)
                setShowBadge(false)
            }

            val alertsChannel = NotificationChannel(
                CHANNEL_ALERTS,
                context.getString(R.string.notif_channel_alerts_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_alerts_desc)
            }

            val vpnChannel = NotificationChannel(
                CHANNEL_VPN,
                context.getString(R.string.notif_channel_vpn_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notif_channel_vpn_desc)
                setShowBadge(false)
            }

            val studyChannel = NotificationChannel(
                CHANNEL_STUDY,
                context.getString(R.string.notif_channel_study_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_study_desc)
            }

            manager.createNotificationChannel(statusChannel)
            manager.createNotificationChannel(alertsChannel)
            manager.createNotificationChannel(vpnChannel)
            manager.createNotificationChannel(studyChannel)
        }
    }

    fun syncProtectionStatusNotification(
        context: Context,
        isProtectionEnabled: Boolean,
        isServiceActive: Boolean,
        enabledAppCount: Int,
        notificationsEnabled: Boolean,
        ongoingStatusEnabled: Boolean,
        explicitToggleAction: Boolean = false
    ) {
        ensureChannels(context)
        val nm = NotificationManagerCompat.from(context)

        if (!notificationsEnabled || !PermissionChecker.isNotificationPermissionGranted(context)) {
            nm.cancel(NOTIF_ID_STATUS)
            return
        }

        if (!isProtectionEnabled && !explicitToggleAction && !ongoingStatusEnabled) {
            nm.cancel(NOTIF_ID_STATUS)
            return
        }

        val tapIntent = mainPendingIntent(context, 0)

        val (title, body, ongoing) = when {
            isProtectionEnabled && isServiceActive -> Triple(
                context.getString(R.string.notif_protection_active_title),
                "Short-form video protection is active for $enabledAppCount apps.",
                ongoingStatusEnabled
            )
            isProtectionEnabled && !isServiceActive -> Triple(
                context.getString(R.string.notif_protection_inactive_service_title),
                "Protection is switched ON, but Accessibility Service is inactive. Tap to complete setup.",
                false
            )
            else -> Triple(
                context.getString(R.string.notif_protection_paused_title),
                context.getString(R.string.notif_protection_paused_body),
                false
            )
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_STATUS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(tapIntent)
            .setOngoing(ongoing)
            .setOnlyAlertOnce(!explicitToggleAction)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        runCatching { nm.notify(NOTIF_ID_STATUS, notification) }
    }

    fun notifyReelBlocked(
        context: Context,
        contentType: String,
        todayCount: Int,
        notificationsEnabled: Boolean,
        blockAlertsEnabled: Boolean
    ) {
        if (!notificationsEnabled || !blockAlertsEnabled) return
        if (!PermissionChecker.isNotificationPermissionGranted(context)) return

        ensureChannels(context)
        val body = "$contentType was restricted by Reels Block ($todayCount blocked today)."
        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Short-Form Video Blocked")
            .setContentText(body)
            .setContentIntent(mainPendingIntent(context, 1))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching { NotificationManagerCompat.from(context).notify(NOTIF_ID_ALERT, notification) }
    }

    fun notifyTimeLimitWarning(
        context: Context,
        appName: String,
        remainingMinutes: Int
    ) {
        if (!PermissionChecker.isNotificationPermissionGranted(context)) return
        ensureChannels(context)
        val body = "$appName has only $remainingMinutes min remaining today in Asia/Dhaka schedule."
        val notification = NotificationCompat.Builder(context, CHANNEL_STUDY)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("App Time Limit Warning")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(mainPendingIntent(context, 2))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(NOTIF_ID_LIMIT_WARNING, notification) }
    }

    fun notifyTimeLimitReached(
        context: Context,
        appName: String,
        reason: String
    ) {
        if (!PermissionChecker.isNotificationPermissionGranted(context)) return
        ensureChannels(context)
        val body = "$appName restricted: $reason"
        val notification = NotificationCompat.Builder(context, CHANNEL_STUDY)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Usage Limit Reached")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(mainPendingIntent(context, 3))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(NOTIF_ID_LIMIT_REACHED, notification) }
    }

    fun notifyRemoteMessage(
        context: Context,
        title: String,
        body: String
    ) {
        if (!PermissionChecker.isNotificationPermissionGranted(context)) return
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_STUDY)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(mainPendingIntent(context, 4))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(NOTIF_ID_REMOTE_BROADCAST, notification) }
    }

    fun buildVpnForegroundNotification(context: Context, blockedCount: Int): Notification {
        ensureChannels(context)
        return NotificationCompat.Builder(context, CHANNEL_VPN)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Reels Block Website Filter Active")
            .setContentText("Filtering DNS locally for $blockedCount restricted domains.")
            .setContentIntent(mainPendingIntent(context, 5))
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun mainPendingIntent(context: Context, requestCode: Int): PendingIntent {
        return PendingIntent.getActivity(
            context,
            requestCode,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
