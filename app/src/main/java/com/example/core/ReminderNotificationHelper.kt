package com.example.core

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.CareReminder
import com.example.data.model.DateUtilsCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object ReminderNotificationHelper {
    private const val CHANNEL_ID = "maa_see_care_reminders"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Maa See Care Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Medicine, hydration, appointment, AI voice check-in, and vaccination reminders"
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun showReminderNotification(
        context: Context,
        title: String,
        body: String,
        notificationId: Int = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        ensureChannel(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val contentPending = if (launchIntent != null) {
            PendingIntent.getActivity(
                context,
                notificationId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        } else null

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .apply { if (contentPending != null) setContentIntent(contentPending) }
            .build()
        manager.notify(notificationId, notification)
        return true
    }

    fun scheduleReminderAlarm(context: Context, reminder: CareReminder): Boolean {
        if (reminder.completed) {
            cancelReminderAlarm(context, reminder.id)
            return false
        }
        val triggerMs = computeTriggerTimeMillis(reminder.dueDate, reminder.scheduleText) ?: return false
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false

        // 1) Due-time alarm
        if (triggerMs > System.currentTimeMillis() - 60_000L) {
            val requestCode = reminder.id.hashCode()
            val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                putExtra(ReminderAlarmReceiver.EXTRA_TITLE, "${reminder.reminderType}: ${reminder.title}")
                putExtra(
                    ReminderAlarmReceiver.EXTRA_BODY,
                    listOf(reminder.scheduleText, reminder.notes).filter { it.isNotBlank() }.joinToString(" • ")
                        .ifBlank { "Scheduled care reminder for ${DateUtilsCompat.formatDisplay(reminder.dueDate)}" }
                )
                putExtra(ReminderAlarmReceiver.EXTRA_NOTIFICATION_ID, requestCode)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val finalTrigger = maxOf(triggerMs, System.currentTimeMillis() + 5_000L)
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, finalTrigger, pending)
        }

        // 2) 1-day-advance reminder for Appointments, Tests, and Procedures ("Kal aapki appointment hai")
        if (reminder.reminderType.uppercase(Locale.US) in listOf("APPOINTMENT", "TEST", "PROCEDURE")) {
            val prevDayIso = DateUtilsCompat.addDaysIso(reminder.dueDate, -1)
            val advanceMs = computeTriggerTimeMillis(prevDayIso, "08:30 AM")
            if (advanceMs != null && advanceMs > System.currentTimeMillis() + 5_000L) {
                val advCode = "${reminder.id}_prevday".hashCode()
                val advIntent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                    putExtra(
                        ReminderAlarmReceiver.EXTRA_TITLE,
                        "Tomorrow / कल: ${reminder.title}"
                    )
                    putExtra(
                        ReminderAlarmReceiver.EXTRA_BODY,
                        "Tomorrow is your ${reminder.reminderType.lowercase(Locale.US)} (${reminder.scheduleText}). कल आपकी डॉक्टर से अपॉइंटमेंट / जाँच है — पुरानी रिपोर्ट्स साथ रखें।"
                    )
                    putExtra(ReminderAlarmReceiver.EXTRA_NOTIFICATION_ID, advCode)
                }
                val advPending = PendingIntent.getBroadcast(
                    context,
                    advCode,
                    advIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, advanceMs, advPending)
            }
        }
        return true
    }

    fun cancelReminderAlarm(context: Context, reminderId: String) {
        if (reminderId.isBlank()) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        listOf(reminderId.hashCode(), "${reminderId}_prevday".hashCode()).forEach { reqCode ->
            val intent = Intent(context, ReminderAlarmReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pending != null) {
                alarmManager.cancel(pending)
                pending.cancel()
            }
        }
    }

    fun resolveDailySlotHourMinute(slot: String, customTimeText: String = ""): Pair<Int, Int> {
        val timeMatch = Regex("(\\d{1,2}):(\\d{2})\\s*(AM|PM)?", RegexOption.IGNORE_CASE).find(customTimeText.trim())
        if (timeMatch != null) {
            var hour = timeMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: 9
            val minute = timeMatch.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
            val amPm = timeMatch.groupValues[3].uppercase(Locale.US)
            if (amPm == "PM" && hour < 12) hour += 12
            if (amPm == "AM" && hour == 12) hour = 0
            return hour to minute
        }
        return when (slot.uppercase(Locale.US)) {
            "AFTERNOON" -> 14 to 0
            "EVENING" -> 19 to 30
            else -> 9 to 0
        }
    }

    fun scheduleDailyVoiceCheckInAlarm(
        context: Context,
        enabled: Boolean,
        slot: String,
        babyNickname: String,
        lang: AppLang,
        customTimeText: String = "",
        journeyLabel: String = "Care"
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val requestCode = 9091001
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            val label = babyNickname.ifBlank { "Maa See Care ($journeyLabel)" }
            putExtra(
                ReminderAlarmReceiver.EXTRA_TITLE,
                tr(lang, "$label • Scheduled Voice Check-In", "$label • निर्धारित वॉयस चेक-इन")
            )
            putExtra(
                ReminderAlarmReceiver.EXTRA_BODY,
                tr(
                    lang,
                    "Tap when ready to talk with your $journeyLabel AI Assistant and log today's care updates.",
                    "अपने $journeyLabel AI सहायक से बात करने और आज के स्वास्थ्य अपडेट दर्ज करने के लिए टैप करें।"
                )
            )
            putExtra(ReminderAlarmReceiver.EXTRA_NOTIFICATION_ID, requestCode)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (!enabled) {
            alarmManager.cancel(pending)
            return
        }
        val (hour, minute) = resolveDailySlotHourMinute(slot, customTimeText)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pending
        )
    }

    private fun computeTriggerTimeMillis(dueDateIso: String, scheduleText: String): Long? {
        val baseDate = DateUtilsCompat.parseIso(dueDateIso) ?: return null
        val cal = Calendar.getInstance().apply { time = baseDate }
        val timeMatch = Regex("(\\d{1,2}):(\\d{2})\\s*(AM|PM)?", RegexOption.IGNORE_CASE).find(scheduleText)
        if (timeMatch != null) {
            var hour = timeMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: 9
            val minute = timeMatch.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
            val amPm = timeMatch.groupValues[3].uppercase(Locale.US)
            if (amPm == "PM" && hour < 12) hour += 12
            if (amPm == "AM" && hour == 12) hour = 0
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, minute)
        } else {
            cal.set(Calendar.HOUR_OF_DAY, 9)
            cal.set(Calendar.MINUTE, 0)
        }
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        // Also support 1-day advance reminder if date is in future and past 9 AM today
        return cal.timeInMillis
    }

    fun scheduleTrialCountdownNotifications(
        context: Context,
        trialState: TrialCountdownState,
        config: RemoteFreeTrialConfig,
        babyNickname: String,
        lang: AppLang
    ) {
        if (trialState.isPaidMember || !trialState.isTrialEnabled || !trialState.isTrialActive) {
            cancelTrialCountdownNotifications(context)
            return
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val nowMs = System.currentTimeMillis()
        val expiresMs = runCatching {
            if (trialState.expiresAtIso.isNotBlank()) {
                java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                }.parse(trialState.expiresAtIso.take(19))?.time
            } else null
        }.getOrNull() ?: (nowMs + trialState.daysRemaining.toLong() * 86_400_000L)

        listOf(3, 2, 1).forEach { daysLeft ->
            val reqCode = 9092000 + daysLeft
            val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                putExtra(
                    ReminderAlarmReceiver.EXTRA_TITLE,
                    tr(
                        lang,
                        "Baby Reminder • $daysLeft day${if (daysLeft == 1) "" else "s"} left!",
                        "बेबी रिमाइंडर • सिर्फ $daysLeft दिन बाकी!"
                    )
                )
                putExtra(
                    ReminderAlarmReceiver.EXTRA_BODY,
                    TrialVoiceAssistantHelper.buildTrialBabyReminderText(daysLeft, lang, config, babyNickname)
                )
                putExtra(ReminderAlarmReceiver.EXTRA_NOTIFICATION_ID, reqCode)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (daysLeft !in config.reminderDaysLeft) {
                alarmManager.cancel(pending)
                return@forEach
            }
            val rawTriggerMs = expiresMs - daysLeft.toLong() * 86_400_000L + (10L * 3600L * 1000L) // ~10 AM reminder
            val triggerMs = TrialVoiceAssistantHelper.adjustTimestampOutOfQuietHours(rawTriggerMs, config)
            if (triggerMs > nowMs + 60_000L) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pending)
            } else {
                alarmManager.cancel(pending)
            }
        }
    }

    fun cancelTrialCountdownNotifications(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        listOf(9092003, 9092002, 9092001).forEach { reqCode ->
            val intent = Intent(context, ReminderAlarmReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pending != null) {
                alarmManager.cancel(pending)
                pending.cancel()
            }
        }
    }
}
