package com.example.personalfinance

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_STOP_ALARM) {
            stopActiveAlarm(context)
            return
        }

        val eventId = intent.getStringExtra("EVENT_ID")?.trim().orEmpty()
        val eventTitle = intent.getStringExtra("EVENT_TITLE")?.takeIf { it.isNotBlank() }
            ?: "Personal Finance Alarm"
        val eventNotes = intent.getStringExtra("EVENT_NOTES")?.trim().orEmpty()
        val eventTag = intent.getStringExtra("EVENT_TAG")?.trim().orEmpty()
        val ringEnabled = intent.getBooleanExtra("RING_ENABLED", true)
        val repeatDays = intent.getIntArrayExtra("REPEAT_DAYS")

        val reasonText = buildString {
            if (eventTag.isNotEmpty()) append("[$eventTag] ")
            if (eventNotes.isNotEmpty()) append(eventNotes)
            else append(if (ringEnabled) "Scheduled alarm is ringing." else "Scheduled reminder.")
        }

        ensureChannel(context)
        if (ringEnabled) {
            startRingtone(context)
        }
        showAlarmNotification(context, eventTitle, reasonText, ringEnabled)

        val isRepeatingNote = repeatDays != null && repeatDays.isNotEmpty()
        if (eventId.isNotEmpty() && !isRepeatingNote) {
            val events = CalendarStorage.loadEvents(context)
            val target = events.firstOrNull { it.id == eventId }
            if (target != null) {
                target.status = AlarmStatus.COMPLETED
                target.alarmEnabled = false
                CalendarStorage.saveEvents(context, events)
            }
        }

        if (isRepeatingNote) {
            val hour = intent.getIntExtra("REPEAT_HOUR", 9)
            val minute = intent.getIntExtra("REPEAT_MINUTE", 0)
            if (eventId.isNotEmpty()) {
                CalendarAlarmScheduler.scheduleNoteReminder(
                    context = context,
                    noteId = eventId,
                    title = eventTitle,
                    body = eventNotes,
                    triggerAtMillis = System.currentTimeMillis() + 60_000L,
                    ringEnabled = ringEnabled,
                    repeatDays = repeatDays.toList(),
                    hour = hour,
                    minute = minute
                )
            }
        }
    }

    private fun startRingtone(context: Context) {
        stopRingtoneOnly()
        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val ringtone = RingtoneManager.getRingtone(context, alarmUri)
        ringtone?.audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ringtone?.isLooping = true
        }
        activeRingtone = ringtone
        ringtone?.play()
    }

    private fun showAlarmNotification(
        context: Context,
        title: String,
        reason: String,
        ringEnabled: Boolean
    ) {
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            ALARM_OPEN_REQ_CODE,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_STOP_ALARM
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            context,
            ALARM_STOP_REQ_CODE,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(reason)
            .setStyle(NotificationCompat.BigTextStyle().bigText(reason))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (ringEnabled) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(ringEnabled)
            .setAutoCancel(!ringEnabled)
            .setContentIntent(openAppPendingIntent)

        if (ringEnabled) {
            builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop Alarm", stopPendingIntent)
        }
        val notification = builder.build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(ALARM_NOTIFICATION_ID, notification)
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Finance Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "High-priority alerts for scheduled finance and event alarms"
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val ACTION_STOP_ALARM = "com.example.personalfinance.ACTION_STOP_ALARM"
        const val CHANNEL_ID = "finance_alarm_channel"
        const val ALARM_NOTIFICATION_ID = 3001
        private const val ALARM_OPEN_REQ_CODE = 3002
        private const val ALARM_STOP_REQ_CODE = 3003

        @Volatile
        private var activeRingtone: Ringtone? = null

        private fun stopRingtoneOnly() {
            try {
                if (activeRingtone?.isPlaying == true) {
                    activeRingtone?.stop()
                }
            } finally {
                activeRingtone = null
            }
        }

        fun stopActiveAlarm(context: Context) {
            stopRingtoneOnly()
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.cancel(ALARM_NOTIFICATION_ID)
        }
    }
}