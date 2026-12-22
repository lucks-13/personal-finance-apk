package com.example.personalfinance

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppEndToEndTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("personal_finance_prefs", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("keep_notes_prefs", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("gcal_events_prefs", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("app_theme_prefs", Context.MODE_PRIVATE).edit().clear().apply()
    }

    @Test
    fun VoiceCommandsAndDeepLinksFlow() {
        val commands = listOf(
            "expense 250 Coffee",
            "new note Pay SIP",
            "create note Review UPI",
            "stop alarm",
            "open finance",
            "open notes",
            "open home",
            "dashboard"
        )
        for (cmd in commands) {
            val intent = Intent(VoiceControl.ACTION_ASSISTANT_COMMAND).apply {
                putExtra(VoiceControl.EXTRA_ASSISTANT_COMMAND, cmd)
            }
            assertTrue("Expected command to be handled: $cmd", VoiceControl.handleAssistantIntent(context, intent))
        }

        val deepLink = Intent(VoiceControl.ACTION_ASSISTANT_COMMAND)
        assertFalse(VoiceControl.handleAssistantIntent(context, deepLink))

        val emptyIntent = Intent(VoiceControl.ACTION_ASSISTANT_COMMAND)
        assertFalse()
    }

    @Test
    fun financeAndAssistantExpenseFlow() {
        val intent = Intent(VoiceControl.ACTION_ASSISTANT_COMMAND).apply {
            putExtra(VoiceControl.EXTRA_ASSISTANT_COMMAND, "expense 250 Coffee")
        }
        assertTrue(VoiceControl.handleAssistantIntent(context, intent))

        val entries = FinanceStorage.loadEntries(context)
        assertTrue(entries.any { it.title == "Coffee" && it.amount == 250.0 && !it.isIncome })
    }

    @Test
    fun deepLinkNoteFlow() {
        val deepLink = Intent(Intent.ACTION_VIEW, Uri.parse("personalfinance://voice?cmd=new%20note%20Pay%20SIP"))
        assertTrue(VoiceControl.handleAssistantIntent(context, deepLink))

        val notes = NoteStorage.loadNotes(context)
        assertTrue(notes.any { it.title == "Pay SIP" })
    }

    @Test
    fun alarmLifecycleFlow() {
        val item = CalendarEventItem(
            title = "Rent Due",
            startAtMillis = System.currentTimeMillis() + 60_000L,
            alarmEnabled = false,
            status = AlarmStatus.UPCOMING
        )
        CalendarStorage.saveEvents(context, listOf(item))

        val receiver = AlarmReceiver()
        val fireIntent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("EVENT_ID", item.id)
            putExtra("EVENT_TITLE", item.title)
            putExtra("RING_ENABLED", false)
        }
        receiver.onReceive(context, fireIntent)

        val updated = CalendarStorage.loadEvents(context).first { it.id == item.id }
        assertEquals(AlarmStatus.COMPLETED, updated.status)

        CalendarStorage.deleteNow(context, item.id)
        assertTrue(CalendarStorage.loadEvents(context).none { it.id == item.id })
    }
}