package com.example.personalfinance

import android.Manifest
import android.app.AlarmManager
import android.app.AlertDialog
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Calendar

class MainActivity : AppCompatActivity() {

    private lateinit var dashboardContent: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermissionIfNeeded()
        buildScreen()
    }

    override fun onResume() {
        super.onResume()
        if (::dashboardContent.isInitialized) {
            renderDashboardCards()
        }
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F5F6F8"))
        }

        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            setPadding(28, 28, 28, 20)
        }

        dashboardContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        scrollView.addView(dashboardContent)
        root.addView(scrollView)

        val bottomBar = UiShell.buildBottomNavBar(
            activity = this,
            currentSection = AppSection.DASHBOARD,
            onQuickCreateNote = { isChecklist ->
                startActivity(Intent(this, NotesActivity::class.java).putExtra("OPEN_NEW_CHECKLIST", isChecklist))
            },
            onQuickCreateEvent = {
                renderDashboardCards()
            }
        )
        root.addView(bottomBar)

        setContentView(root)
        renderDashboardCards()
    }

    private fun renderDashboardCards() {
        dashboardContent.removeAllViews()

        val title = TextView(this).apply {
            text = "Dashboard"
            textSize = 24f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#202124"))
        }
        dashboardContent.addView(title)

        val subtitle = TextView(this).apply {
            text = "Upcoming events, alarms & pinned notes"
            textSize = 13f
            setTextColor(Color.parseColor("#5F6368"))
            setPadding(0, 4, 0, 14)
        }
        dashboardContent.addView(subtitle)
        dashboardContent.addView(buildCalendarCard())

        val alarmCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 18, 22, 18)
            background = UiShell.cardDrawable("#FFFFFF", "#DADCE0", 20f)
        }
        val alarmHeader = TextView(this).apply {
            text = "Alarm Quick Controls"
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#202124"))
            setPadding(0, 0, 0, 10)
        }
        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val test30Btn = Button(this).apply {
            text = "30s Test Alarm"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = 8
            }
            setOnClickListener { scheduleTestAlarm(delayMillis = 30_000L) }
        }
        val stopBtn = Button(this).apply {
            text = "Stop Alarm"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = 8
            }
            setOnClickListener {
                AlarmReceiver.stopActiveAlarm(this@MainActivity)
                Toast.makeText(this@MainActivity, "Alarm stopped", Toast.LENGTH_SHORT).show()
            }
        }
        btnRow.addView(test30Btn)
        btnRow.addView(stopBtn)
        alarmCard.addView(alarmHeader)
        alarmCard.addView(btnRow)
        dashboardContent.addView(alarmCard)

        dashboardContent.addView(UiShell.sectionLabel(this, "FINANCE OVERVIEW"))
        val finEntries = FinanceStorage.loadEntries(this)
        val income = finEntries.filter { it.isIncome }.sumOf { it.amount }
        val expense = finEntries.filter { !it.isIncome }.sumOf { it.amount }
        val financeCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 16, 20, 16)
            background = UiShell.cardDrawable("#FFFFFF", "#DADCE0", 18f)
            setOnClickListener {
                startActivity(Intent(this@MainActivity, FinanceActivity::class.java))
            }
        }
        val finSummary = TextView(this).apply {
            text = String.format(
                java.util.Locale.getDefault(),
                "Balance: ₹%.2f  (+₹%.0f / -₹%.0f)",
                income - expense,
                income,
                expense
            )
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#202124"))
        }
        financeCard.addView(finSummary)
        dashboardContent.addView(financeCard)

        dashboardContent.addView(UiShell.sectionLabel(this, "UPCOMING FROM CALENDAR"))
        val now = System.currentTimeMillis()
        val upcomingEvents = CalendarStorage.loadEvents(this)
            .filter { it.startAtMillis >= now - 300_000L }
            .take(3)

        if (upcomingEvents.isEmpty()) {
            dashboardContent.addView(emptyCard("No upcoming events scheduled. Tap + at bottom center to add one."))
        } else {
            for (ev in upcomingEvents) {
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(20, 16, 20, 16)
                    background = UiShell.cardDrawable("#FFFFFF", "#DADCE0", 18f)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = 12 }
                    setOnClickListener {
                        showDayDetailsDialog(
                            Calendar.getInstance().apply { timeInMillis = ev.startAtMillis }.get(Calendar.DAY_OF_MONTH),
                            listOf(ev),
                            emptyList()
                        )
                    }
                }
                val meta = TextView(this).apply {
                    val alarmText = if (ev.alarmEnabled) "Alarm" else "Event"
                    text = "$alarmText • ${CalendarStorage.formatDateLabel(ev.startAtMillis)} at ${CalendarStorage.formatTimeLabel(ev.startAtMillis)}"
                    textSize = 12f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#1A73E8"))
                }
                val evTitle = TextView(this).apply {
                    text = ev.title
                    textSize = 16f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#202124"))
                    setPadding(0, 4, 0, 0)
                }
                card.addView(meta)
                card.addView(evTitle)
                dashboardContent.addView(card)
            }
        }

        dashboardContent.addView(UiShell.sectionLabel(this, "NOTES SNAPSHOT"))
        val notes = NoteStorage.loadNotes(this).take(3)
        if (notes.isEmpty()) {
            dashboardContent.addView(emptyCard("No notes yet. Tap + at bottom center to take a note."))
        } else {
            for (note in notes) {
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(20, 16, 20, 16)
                    background = UiShell.cardDrawable(note.colorHex, "#DADCE0", 18f)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = 12 }
                    setOnClickListener {
                        startActivity(Intent(this@MainActivity, NotesActivity::class.java))
                    }
                }
                val nTitle = TextView(this).apply {
                    val pinPrefix = if (note.pinned) "[Pinned] " else ""
                    text = "$pinPrefix${note.title.ifBlank { "(Untitled)" }}"
                    textSize = 15f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#202124"))
                }
                val nBody = TextView(this).apply {
                    text = if (note.content.isNotBlank()) note.content
                    else "${note.checklist.count { it.checked }}/${note.checklist.size} checklist items done"
                    textSize = 13f
                    setTextColor(Color.parseColor("#3C4043"))
                    setPadding(0, 4, 0, 0)
                }
                card.addView(nTitle)
                card.addView(nBody)
                dashboardContent.addView(card)
            }
        }
    }

    private fun emptyCard(message: String): TextView {
        return TextView(this).apply {
            text = message
            textSize = 13f
            setTextColor(Color.parseColor("#5F6368"))
            setPadding(20, 18, 20, 18)
            background = UiShell.cardDrawable("#FFFFFF", "#DADCE0", 18f)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }
    }

    private fun scheduleTestAlarm(delayMillis: Long) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            Toast.makeText(this, "Enable Alarms & reminders permission", Toast.LENGTH_LONG).show()
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
            return
        }

        val triggerAtMillis = System.currentTimeMillis() + delayMillis

        val receiverIntent = Intent(this, AlarmReceiver::class.java)
        val alarmPendingIntent = PendingIntent.getBroadcast(
            this,
            2001,
            receiverIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = Intent(this, MainActivity::class.java)
        val showPendingIntent = PendingIntent.getActivity(
            this,
            2002,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showPendingIntent)
        alarmManager.setAlarmClock(alarmClockInfo, alarmPendingIntent)

        Toast.makeText(this, "Alarm set for 30 seconds", Toast.LENGTH_SHORT).show()
    }

    private fun buildCalendarCard(): LinearLayout {
        val now = Calendar.getInstance()
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 16, 20, 16)
            background = UiShell.cardDrawable("#FFFFFF", "#DADCE0", 20f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 14 }
        }
        val header = TextView(this).apply {
            text = "Calendar • ${CalendarStorage.formatDateLabel(now.timeInMillis)} (${CalendarStorage.formatTimeLabel(now.timeInMillis)})"
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#202124"))
        }
        card.addView(header)

        val notes = NoteStorage.loadNotes(this)
        val events = CalendarStorage.loadEvents(this)
        val monthCal = (now.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val daysInMonth = now.getActualMaximum(Calendar.DAY_OF_MONTH)
        val todayDay = now.get(Calendar.DAY_OF_MONTH)

        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 10, 0, 0)
        }

        var day = 1
        while (day <= daysInMonth) {
            val weekRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 6 }
            }
            for (col in 0 until 7) {
                if (day > daysInMonth) {
                    val spacer = TextView(this).apply {
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    }
                    weekRow.addView(spacer)
                    continue
                }
                val d = day
                val dayStart = (monthCal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, d) }.timeInMillis
                val dayEnd = dayStart + 86_400_000L
                val matchingEvents = events.filter { it.startAtMillis in dayStart until dayEnd }
                val matchingNotes = notes.filter {
                    val remMatch = it.reminderAtMillis != null && it.reminderAtMillis!! in dayStart until dayEnd
                    val pinToday = it.pinned && d == todayDay
                    remMatch || pinToday
                }
                val dot = if (matchingEvents.isNotEmpty() || matchingNotes.isNotEmpty()) "•" else ""
                val cell = Button(this).apply {
                    text = if (dot.isNotEmpty()) "$d\n$dot" else "$d"
                    textSize = 11f
                    setTypeface(null, if (d == todayDay) Typeface.BOLD else Typeface.NORMAL)
                    layoutParams = LinearLayout.LayoutParams(0, 104, 1f).apply {
                        rightMargin = 4
                        leftMargin = 4
                    }
                    setOnClickListener {
                        showDayDetailsDialog(d, matchingEvents, matchingNotes)
                    }
                }
                weekRow.addView(cell)
                day++
            }
            grid.addView(weekRow)
        }
        card.addView(grid)
        return card
    }

    private fun showDayDetailsDialog(
        day: Int,
        events: List<CalendarEventItem>,
        notes: List<NoteItem>
    ) {
        val message = buildString {
            append("Day $day details\n\n")
            if (events.isNotEmpty()) {
                append("Alarms / Events:\n")
                for (ev in events) {
                    append("- ${CalendarStorage.formatTimeLabel(ev.startAtMillis)}: ${ev.title}\n")
                }
                append("\n")
            }
            if (notes.isNotEmpty()) {
                append("Notes / Reminders:\n")
                for (n in notes) {
                    val tag = if (n.pinned) "[Pinned] " else ""
                    append("- $tag${n.title.ifBlank { "(Untitled)" }}\n")
                }
            }
            if (events.isEmpty() && notes.isEmpty()) {
                append("No alarms, reminders or pinned notes for this day.")
            }
        }
        AlertDialog.Builder(this)
            .setTitle("Schedule Details")
            .setMessage(message.trim())
            .setPositiveButton("OK", null)
            .show()
    }
}