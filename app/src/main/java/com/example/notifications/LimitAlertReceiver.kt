package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.AlertSeverity

class LimitAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(LimitNotificationHelper.EXTRA_TITLE)
            ?: "Soraia habit alert"
        val body = intent.getStringExtra(LimitNotificationHelper.EXTRA_BODY)
            ?: "A tracked family screen-time limit has been reached."
        val severity = AlertSeverity.fromRaw(
            intent.getStringExtra(LimitNotificationHelper.EXTRA_SEVERITY) ?: AlertSeverity.EXCEEDED.name
        )
        val notificationId = intent.getIntExtra(
            LimitNotificationHelper.EXTRA_NOTIFICATION_ID,
            (System.currentTimeMillis() and 0x7FFFFFFF).toInt()
        )
        LimitNotificationHelper.postLimitNotification(
            context = context,
            title = title,
            body = body,
            severity = severity,
            notificationId = notificationId
        )
    }
}
