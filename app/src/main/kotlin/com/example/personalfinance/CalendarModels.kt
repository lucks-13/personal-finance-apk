package com.example.personalfinance

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class CalendarEventItem(
    val id: String = UUID.randomUUID().toString(),
    var title: String = "",
    var notes: String = "",
    var startAtMillis: Long = System.currentTimeMillis() + 3_600_000L,
    var alarmEnabled: Boolean = true,
    var amountTag: String = ""
)

object CalendarStorage {
    private const val PREFS_NAME = "gcal_events_prefs"
    private const val KEY_EVENTS = "events_json"

    fun loadEvents(context: Context): MutableList<CalendarEventItem> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_EVENTS, null) ?: return seedSampleEvents(context)
        val list = mutableListOf<CalendarEventItem>()
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            list.add(
                CalendarEventItem(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    title = obj.optString("title", ""),
                    notes = obj.optString("notes", ""),
                    startAtMillis = obj.optLong("startAtMillis", System.currentTimeMillis() + 3_600_000L),
                    alarmEnabled = obj.optBoolean("alarmEnabled", true),
                    amountTag = obj.optString("amountTag", "")
                )
            )
        }
        return list.sortedBy { it.startAtMillis }.toMutableList()
    }

    fun saveEvents(context: Context, events: List<CalendarEventItem>) {
        val sorted = events.sortedBy { it.startAtMillis }
        val arr = JSONArray()
        for (item in sorted) {
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("notes", item.notes)
                    put("startAtMillis", item.startAtMillis)
                    put("alarmEnabled", item.alarmEnabled)
                    put("amountTag", item.amountTag)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_EVENTS, arr.toString())
            .apply()
    }

    fun dayStartMillis(timestampMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestampMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun formatDateLabel(timestampMillis: Long): String {
        return SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()).format(Date(timestampMillis))
    }

    fun formatTimeLabel(timestampMillis: Long): String {
        return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(timestampMillis))
    }

    private fun seedSampleEvents(context: Context): MutableList<CalendarEventItem> {
        val now = System.currentTimeMillis()
        val starter = mutableListOf(
            CalendarEventItem(
                title = "SIP & Bill Check",
                notes = "Verify monthly investments and card due dates",
                startAtMillis = now + 3_600_000L,
                alarmEnabled = true,
                amountTag = "Finance"
            ),
            CalendarEventItem(
                title = "Expense Review",
                notes = "Log receipts and notes before closing the day",
                startAtMillis = now + 86_400_000L,
                alarmEnabled = false,
                amountTag = "Routine"
            )
        )
        saveEvents(context, starter)
        return starter
    }
}

object CalendarAlarmScheduler {

    fun scheduleEventAlarm(context: Context, event: CalendarEventItem): Boolean {
        if (!event.alarmEnabled) {
            cancelEventAlarm(context, event.id)
            return true
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return false
        }

        val triggerAt = maxOf(event.startAtMillis, System.currentTimeMillis() + 1_000L)
        val reqCode = requestCodeFor(event.id)

        val receiverIntent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("EVENT_ID", event.id)
            putExtra("EVENT_TITLE", event.title)
            putExtra("EVENT_NOTES", event.notes)
            putExtra("EVENT_TAG", event.amountTag)
        }
        val alarmPendingIntent = PendingIntent.getBroadcast(
            context,
            reqCode,
            receiverIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = Intent(context, CalendarActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            reqCode + 100_000,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val info = AlarmManager.AlarmClockInfo(triggerAt, showPendingIntent)
        alarmManager.setAlarmClock(info, alarmPendingIntent)
        return true
    }

    fun nextTriggerForDays(days: List<Int>, hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val candidate = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        for (offset in 0..7) {
            val check = (candidate.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            if (check.timeInMillis > now.timeInMillis && check.get(Calendar.DAY_OF_WEEK) in days) {
                return check.timeInMillis
            }
        }
        return candidate.apply { add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis
    }

    fun scheduleNoteReminder(
        context: Context,
        noteId: String,
        title: String,
        body: String,
        triggerAtMillis: Long,
        ringEnabled: Boolean,
        repeatDays: List<Int>,
        hour: Int,
        minute: Int
    ): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return false
        }

        val targetMillis = if (repeatDays.isNotEmpty()) {
            nextTriggerForDays(repeatDays, hour, minute)
        } else {
            maxOf(triggerAtMillis, System.currentTimeMillis() + 1_000L)
        }

        val reqCode = requestCodeFor(noteId)
        val receiverIntent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("EVENT_ID", noteId)
            putExtra("EVENT_TITLE", title.ifBlank { "Note Reminder" })
            putExtra("EVENT_NOTES", body)
            putExtra("EVENT_TAG", "Note")
            putExtra("RING_ENABLED", ringEnabled)
            if (repeatDays.isNotEmpty()) {
                putExtra("REPEAT_DAYS", repeatDays.toIntArray())
                putExtra("REPEAT_HOUR", hour)
                putExtra("REPEAT_MINUTE", minute)
            }
        }
        val alarmPendingIntent = PendingIntent.getBroadcast(
            context,
            reqCode,
            receiverIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = Intent(context, NotesActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            reqCode + 100_000,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val info = AlarmManager.AlarmClockInfo(targetMillis, showPendingIntent)
        alarmManager.setAlarmClock(info, alarmPendingIntent)
        return true
    }

    fun cancelEventAlarm(context: Context, eventId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCodeFor(eventId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun requestCodeFor(eventId: String): Int {
        val positiveHash = eventId.hashCode() and 0x0FFFFFFF
        return 10_000 + (positiveHash % 80_000)
    }
}