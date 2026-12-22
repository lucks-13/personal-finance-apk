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

        val deepLink = Intent(Intent.ACTION_VIEW, Uri.parse("personalfinance://voice?cmd=new%20note%20DeepLinkNote"))
        assertTrue(VoiceControl.handleAssistantIntent(context, deepLink))

        val emptyIntent = Intent(VoiceControl.ACTION_ASSISTANT_COMMAND)
        assertFalse(VoiceControl.handleAssistantIntent(context, emptyIntent))

        val entries = FinanceStorage.loadEntries(context)
        assertTrue(entries.any { it.title == "Coffee" && it.amount == 250.0 && !it.isIncome })

        val notes = NoteStorage.loadNotes(context)
        assertTrue(notes.any { it.title == "Pay SIP" })
        assertTrue(notes.any { it.title == "Review UPI" })
        assertTrue(notes.any { it.title == "DeepLinkNote" })
    }

    @Test
    fun financeFlow() {
        val split = IncomeSplitConfig(survivalPercent = 60.0, investmentPercent = 25.0, lifestylePercent = 15.0)
        FinanceStorage.saveIncomeSplit(context, split)
        val loadedSplit = FinanceStorage.loadIncomeSplit(context)
        assertEquals(60.0, loadedSplit.survivalPercent, 0.001)
        assertEquals(25.0, loadedSplit.investmentPercent, 0.001)
        assertEquals(15.0, loadedSplit.lifestylePercent, 0.001)

        val funds = mutableListOf(
            InvestmentFund(name = "Nifty 50 Index", market = "India", allocationPercent = 70.0, symbol = "^NSEI", lastPrice = 24000.0),
            InvestmentFund(name = "S&P 500 ETF", market = "Global", allocationPercent = 30.0, symbol = "SPY", lastPrice = 590.0)
        )
        FinanceStorage.saveFunds(context, funds)
        val loadedFunds = FinanceStorage.loadFunds(context)
        assertEquals(2, loadedFunds.size)
        assertEquals(24000.0, loadedFunds.first().lastPrice ?: 0.0, 0.001)
    }

    @Test
    fun notesFlow() {
        val note = NoteItem(
            title = "Bills",
            content = "Check autopay",
            checklist = mutableListOf(ChecklistEntry(text = "Electricity", checked = false)),
            pinned = true,
            labels = mutableListOf("Finance")
        )
        NoteStorage.saveNotes(context, listOf(note), NoteSortMode.DATE_MODIFIED)
        NoteStorage.saveSortMode(context, NoteSortMode.DATE_MODIFIED)

        assertEquals(NoteSortMode.DATE_MODIFIED, NoteStorage.loadSortMode(context))
        val loaded = NoteStorage.loadNotes(context)
        assertTrue(loaded.any { it.title == "Bills" && it.pinned && it.checklist.size == 1 })
    }

    @Test
    fun alarmFlow() {
        ThemeTokens.saveMode(context, AppThemeMode.DARK)
        assertEquals(AppThemeMode.DARK, ThemeTokens.loadMode(context))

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

    @Test
    fun Th



}