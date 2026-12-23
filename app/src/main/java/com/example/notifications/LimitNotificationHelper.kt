package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AlertSeverity

object LimitNotificationHelper {

    const val CHANNEL_ID = "soraia_limit_alerts"
    const val EXTRA_TITLE = "extra_alert_title"
    const val EXTRA_BODY = "extra_alert_body"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_SEVERITY = "extra_severity"

    private const val REQUEST_WARNING = 4101
    private const val REQUEST_EXCEEDED = 4102

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
                enableVibration(true)
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun postLimitNotification(
        context: Context,
        title: String,
        body: String,
        severity: AlertSeverity,
        notificationId: Int = (System.currentTimeMillis() and 0x7FFFFFFF).toInt()
    ): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return false

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val smallIconRes = when (severity) {
            AlertSeverity.EXCEEDED -> android.R.drawable.ic_dialog_alert
            AlertSeverity.WARNING -> android.R.drawable.ic_lock_idle_alarm
            AlertSeverity.OVERRIDE -> android.R.drawable.ic_dialog_info
            AlertSeverity.TEST -> android.R.drawable.ic_dialog_info
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(smallIconRes)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun scheduleTimerAlarms(
        context: Context,
        childName: String,
        ruleTitle: String,
        warningInSeconds: Int?,
        exceededInSeconds: Int?
    ) {
        cancelTimerAlarms(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val nowMs = System.currentTimeMillis()

        if (warningInSeconds != null && warningInSeconds > 0) {
            val pending = buildReceiverIntent(
                context = context,
                requestCode = REQUEST_WARNING,
                title = "Approaching limit: $ruleTitle",
                body = "$childName is nearing the daily limit for $ruleTitle. Consider a friendly heads-up.",
                severity = AlertSeverity.WARNING
            )
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                nowMs + warningInSeconds * 1000L,
                pending
            )
        }

        if (exceededInSeconds != null && exceededInSeconds > 0) {
            val pending = buildReceiverIntent(
                context = context,
                requestCode = REQUEST_EXCEEDED,
                title = "Limit passed: $ruleTitle",
                body = "$childName has reached the daily limit for $ruleTitle. Time to pause and switch activities.",
                severity = AlertSeverity.EXCEEDED
            )
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                nowMs + exceededInSeconds * 1000L,
                pending
            )
        }
    }

    fun cancelTimerAlarms(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        listOf(REQUEST_WARNING, REQUEST_EXCEEDED).forEach { code ->
            val intent = Intent(context, LimitAlertReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                context,
                code,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pending)
        }
    }

    private fun buildReceiverIntent(
        context: Context,
        requestCode: Int,
        title: String,
        body: String,
        severity: AlertSeverity
    ): PendingIntent {
        val intent = Intent(context, LimitAlertReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(EXTRA_SEVERITY, severity.name)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
