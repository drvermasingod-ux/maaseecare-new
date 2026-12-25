package com.example.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE)?.ifBlank { "Maa See Care Reminder" }
            ?: "Maa See Care Reminder"
        val body = intent.getStringExtra(EXTRA_BODY)?.ifBlank {
            "Check your scheduled care plan, hydration, or doctor-prescribed medicine."
        } ?: "Check your scheduled care plan, hydration, or doctor-prescribed medicine."
        val notificationId = intent.getIntExtra(
            EXTRA_NOTIFICATION_ID,
            (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
        )
        ReminderNotificationHelper.showReminderNotification(
            context = context,
            title = title,
            body = body,
            notificationId = notificationId
        )
    }

    companion object {
        const val EXTRA_TITLE = "extra_reminder_title"
        const val EXTRA_BODY = "extra_reminder_body"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
