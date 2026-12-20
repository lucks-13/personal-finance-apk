package com.example.personalfinance

import android.Manifest
import android.app.AlarmManager
import android.app.AlertDialog
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var rootContainer: LinearLayout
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
        val p = ThemeTokens.palette(this)

        rootContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(p.canvas)
        }

        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            setPadding(24, 24, 24, 18)
        }

        dashboardContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        scrollView.addView(dashboardContent)
        rootContainer.addView(scrollView)

        val bottomBar = UiShell.buildBottomNavBar(
            activity = this,
            currentSection = AppSection.DASHBOARD,
            onQuickCreateNote = { isChecklist ->
                startActivity(
                    Intent(this, NotesActivity::class.java)
                        .putExtra("OPEN_NEW_CHECKLIST", isChecklist)
                )
            },
            onQuickCreateEvent = {
                renderDashboardCards()
            },
            onThemeChanged = {
                buildScreen()
            }
        )
        rootContainer.addView(bottomBar)

        setContentView(rootContainer)
        renderDashboardCards()
    }

    private fun renderDashboardCards() {
        val p = ThemeTokens.palette(this)
        rootContainer.setBackgroundColor(p.canvas)
        dashboardContent.removeAllViews()

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 6 }
        }

        val title = TextView(this).apply {
            text = "Dashboard"
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val currentMode = ThemeTokens.loadMode(this)
        val themeBtn = Button(this).apply {
            text = currentMode.label
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.accent)
            background = ThemeTokens.surfaceDrawable(
                fillColor = p.accentSoft,
                strokeColor = p.border,
                radiusPx = 14f,
                strokeWidthPx = 1
            )
            setPadding(24, 10, 24, 10)
            setOnClickListener {
                val next = when (ThemeTokens.loadMode(this@MainActivity)) {
                    AppThemeMode.SYSTEM -> AppThemeMode.LIGHT
                    AppThemeMode.LIGHT -> AppThemeMode.DARK
                    AppThemeMode.DARK -> AppThemeMode.SYSTEM
                }
                ThemeTokens.saveMode(this@MainActivity, next)
                buildScreen()
            }
        }

        headerRow.addView(title)
        headerRow.addView(themeBtn)
        dashboardContent.addView(headerRow)

        val subtitle = TextView(this).apply {
            text = "Calendar, alarms, ledger & pinned notes"
            textSize = 13f
            setTextColor(p.textSecondary)
            setPadding(0, 0, 0, 14)
        }
        dashboardContent.addView(subtitle)

        dashboardContent.addView(buildCalendarCard(p))

        val alarmCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 18, 22, 18)
            background = ThemeTokens.surfaceDrawable(p.surface, p.border, 20f, 1)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 14 }
        }
        val alarmHeader = TextView(this).apply {
            text = "Alarm Quick Controls"
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textPrimary)
            setPadding(0, 0, 0, 10)
        }
        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val test30Btn = Button(this).apply {
            text = "30s Test Alarm"
            setTextColor(p.onAccent)
            background = ThemeTokens.surfaceDrawable(p.accent, p.accent, 14f, 0)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = 8
            }
            setOnClickListener { scheduleTestAlarm(delayMillis = 30_000L) }
        }
        val stopBtn = Button(this).apply {
            text = "Stop Alarm"
            setTextColor(p.negative)
            background = ThemeTokens.surfaceDrawable(p.surfaceElevated, p.border, 14f, 1)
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

        dashboardContent.addView(ThemeTokens.sectionLabel(this, "Finance Overview"))
        val finEntries = FinanceStorage.loadEntries(this)
        val income = finEntries.filter { it.isIncome }.sumOf { it.amount }
        val expense = finEntries.filter { !it.isIncome }.sumOf { it.amount }
        val financeCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 18, 22, 18)
            background = ThemeTokens.surfaceDrawable(p.surface, p.border, 20f, 1)
            setOnClickListener {
                startActivity(Intent(this@MainActivity, FinanceActivity::class.java))
            }
        }
        val finSummary = TextView(this).apply {
            text = String.format(
                Locale.getDefault(),
                "Balance: ₹%.2f",
                income - expense
            )
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textPrimary)
            ThemeTokens.applyTabularNumbers(this)
        }
        val finBreakdown = TextView(this).apply {
            text = String.format(
                Locale.getDefault(),
                "+₹%.0f income   ·   -₹%.0f expense",
                income,
                expense
            )
            textSize = 13f
            setTextColor(p.textSecondary)
            setPadding(0, 6, 0, 0)
            ThemeTokens.applyTabularNumbers(this)
        }
        financeCard.addView(finSummary)
        financeCard.addView(finBreakdown)
        dashboardContent.addView(financeCard)

        dashboardContent.addView(ThemeTokens.sectionLabel(this, "Upcoming From Calendar"))
        val now = System.currentTimeMillis()
        val upcomingEvents = CalendarStorage.loadEvents(this)
            .filter { it.startAtMillis >= now - 300_000L }
            .take(3)

        if (upcomingEvents.isEmpty()) {
            dashboardContent.addView(emptyCard("No upcoming events scheduled.", p))
        } else {
            for (ev in upcomingEvents) {
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(20, 16, 20, 16)
                    background = ThemeTokens.surfaceDrawable(p.surface, p.border, 18f, 1)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = 10 }
                    setOnClickListener {
                        val day = Calendar.getInstance().apply { timeInMillis = ev.startAtMillis }
                            .get(Calendar.DAY_OF_MONTH)
                        showDayDetailsDialog(day, listOf(ev), emptyList())
                    }
                }
                val meta = TextView(this).apply {
                    val alarmText = if (ev.alarmEnabled) "ALARM" else "EVENT"
                    text = "$alarmText · ${CalendarStorage.formatDateLabel(ev.startAtMillis)} · ${CalendarStorage.formatTimeLabel(ev.startAtMillis)}"
                    textSize = 11f
                    letterSpacing = 0.06f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(p.accent)
                }
                val evTitle = TextView(this).apply {
                    text = ev.title
                    textSize = 16f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(p.textPrimary)
                    setPadding(0, 4, 0, 0)
                }
                card.addView(meta)
                card.addView(evTitle)
                dashboardContent.addView(card)
            }
        }

        dashboardContent.addView(ThemeTokens.sectionLabel(this, "Notes Snapshot"))
        val notes = NoteStorage.loadNotes(this).take(3)
        if (notes.isEmpty()) {
            dashboardContent.addView(emptyCard("No notes yet. Tap + below to create one.", p))
        } else {
            for (note in notes) {
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(20, 16, 20, 16)
                    background = ThemeTokens.surfaceDrawable(
                        fillColor = ThemeTokens.noteSurfaceColor(this@MainActivity, note.colorHex),
                        strokeColor = p.border,
                        radiusPx = 18f,
                        strokeWidthPx = 1
                    )
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = 10 }
                    setOnClickListener {
                        startActivity(Intent(this@MainActivity, NotesActivity::class.java))
                    }
                }
                val nTitle = TextView(this).apply {
                    val pinPrefix = if (note.pinned) "PINNED · " else ""
                    text = "$pinPrefix${note.title.ifBlank { "(Untitled)" }}"
                    textSize = 15f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(p.textPrimary)
                }
                val nBody = TextView(this).apply {
                    text = if (note.content.isNotBlank()) note.content
                    else "${note.checklist.count { it.checked }}/${note.checklist.size} checklist items done"
                    textSize = 13f
                    setTextColor(p.textSecondary)
                    setPadding(0, 4, 0, 0)
                    maxLines = 3
                }
                card.addView(nTitle)
                card.addView(nBody)
                dashboardContent.addView(card)
            }
        }
    }

    private fun buildCalendarCard(p: ThemePalette): LinearLayout {
        val now = Calendar.getInstance()
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 18, 20, 18)
            background = ThemeTokens.surfaceDrawable(p.surface, p.border, 20f, 1)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 14 }
        }
        val header = TextView(this).apply {
            text = "${CalendarStorage.formatDateLabel(now.timeInMillis)} · ${CalendarStorage.formatTimeLabel(now.timeInMillis)}"
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textPrimary)
            ThemeTokens.applyTabularNumbers(this)
        }
        card.addView(header)

        val legend = TextView(this).apply {
            text = "Dots mark scheduled alarms, reminders, or pinned notes"
            textSize = 12f
            setTextColor(p.textMuted)
            setPadding(0, 4, 0, 10)
        }
        card.addView(legend)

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
                val hasDot = matchingEvents.isNotEmpty() || matchingNotes.isNotEmpty()
                val isToday = d == todayDay

                val cell = Button(this).apply {
                    text = if (hasDot) "$d\n•" else "$d"
                    textSize = 11f
                    setTypeface(null, if (isToday) Typeface.BOLD else Typeface.NORMAL)
                    setTextColor(
                        when {
                            isToday -> p.onAccent
                            hasDot -> p.accent
                            else -> p.textPrimary
                        }
                    )
                    background = ThemeTokens.surfaceDrawable(
                        fillColor = if (isToday) p.accent else p.surfaceElevated,
                        strokeColor = if (hasDot && !isToday) p.accent else p.border,
                        radiusPx = 12f,
                        strokeWidthPx = 1
                    )
                    layoutParams = LinearLayout.LayoutParams(0, 102, 1f).apply {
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
                append("No alarms, reminders, or pinned notes for this day.")
            }
        }
        AlertDialog.Builder(this)
            .setTitle("Schedule Details")
            .setMessage(message.trim())
            .setPositiveButton("OK", null)
            .show()
    }

    private fun emptyCard(message: String, p: ThemePalette): TextView {
        return TextView(this).apply {
            text = message
            textSize = 13f
            setTextColor(p.textMuted)
            setPadding(20, 18, 20, 18)
            background = ThemeTokens.surfaceDrawable(p.surface, p.border, 18f, 1)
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
}