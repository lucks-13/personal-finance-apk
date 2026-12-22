package com.example.personalfinance

import android.Manifest
import android.app.AlarmManager
import android.app.AlertDialog
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Space
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var dashboardContent: LinearLayout

    private val themeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == UiShell.ACTION_THEME_CHANGED) {
                buildScreen()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermissionIfNeeded()
        registerThemeReceiver()
        buildScreen()
        VoiceControl.handleAssistantIntent(this, intent) {
            if (::dashboardContent.isInitialized) {
                renderDashboardCards()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        VoiceControl.handleAssistantIntent(this, intent) {
            if (::dashboardContent.isInitialized) {
                renderDashboardCards()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::dashboardContent.isInitialized) {
            renderDashboardCards()
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(themeReceiver) }
        super.onDestroy()
    }

    private fun registerThemeReceiver() {
        val filter = IntentFilter(UiShell.ACTION_THEME_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(themeReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(themeReceiver, filter)
        }
    }

    private fun buildScreen() {
        val p = ThemeTokens.palette(this)
        ThemeTokens.applySystemBars(this, p)

        val rootContainer = FrameLayout(this).apply {
            setBackgroundColor(p.canvas)
        }

        val scrollView = ScrollView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            clipToPadding = false
            setPadding(24, 22, 24, 260)
        }

        ViewCompat.setOnApplyWindowInsetsListener(scrollView) { view, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(24, sysBars.top + 18, 24, sysBars.bottom + 240)
            insets
        }
        scrollView.post { ViewCompat.requestApplyInsets(scrollView) }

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
        ).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        }
        rootContainer.addView(bottomBar)

        setContentView(rootContainer)
        renderDashboardCards()
    }

    private fun renderDashboardCards() {
        val p = ThemeTokens.palette(this)
        dashboardContent.removeAllViews()

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 18 }
        }

        val title = TextView(this).apply {
            text = "Today"
            textSize = 28f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val themeBtn = TextView(this).apply {
            text = ThemeTokens.loadMode(this@MainActivity).label
            ThemeTokens.stylePillChip(this, p, filled = false)
            setOnClickListener {
                val modes = AppThemeMode.entries
                val nextIdx = (modes.indexOf(ThemeTokens.loadMode(this@MainActivity)) + 1) % modes.size
                ThemeTokens.saveMode(this@MainActivity, modes[nextIdx])
                UiShell.broadcastThemeChange(this@MainActivity)
                buildScreen()
            }
        }

        headerRow.addView(title)
        headerRow.addView(themeBtn)
        dashboardContent.addView(headerRow)
        dashboardContent.addView(
            VoiceControl.buildBar(this, p) { renderDashboardCards() }.apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 20 }
            }
        )

        val finEntries = FinanceStorage.loadEntries(this)
        val income = finEntries.filter { it.isIncome }.sumOf { it.amount }
        val expense = finEntries.filter { !it.isIncome }.sumOf { it.amount }

        val heroCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 22, 24, 22)
            background = ThemeTokens.surfaceDrawable(p.surface, p.border, 18f, 1)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 22 }
            setOnClickListener {
                startActivity(Intent(this@MainActivity, FinanceActivity::class.java))
            }
        }
        heroCard.addView(TextView(this).apply {
            text = "LEFT TO SPEND"
            textSize = 11f
            letterSpacing = 0.12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textMuted)
        })
        heroCard.addView(TextView(this).apply {
            text = String.format(Locale.getDefault(), " ₹ %.2f", income - expense)
            textSize = 30f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textPrimary)
            setPadding(0, 6, 0, 4)
            ThemeTokens.applyTabularNumbers(this)
        })
        heroCard.addView(TextView(this).apply {
            text = String.format(Locale.getDefault(), "+ ₹ %.0f in  ·  - ₹ %.0f out", income, expense)
            textSize = 13f
            setTextColor(p.textSecondary)
            ThemeTokens.applyTabularNumbers(this)
        })
        dashboardContent.addView(heroCard)

        dashboardContent.addView(buildCalendarCard(p))

        val alarmRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 6
                bottomMargin = 22
            }
        }
        val test30Btn = Button(this).apply {
            text = "30s Alarm"
            ThemeTokens.styleActionButton(this, p, primary = true)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = 10
            }
            setOnClickListener { scheduleTestAlarm(delayMillis = 30_000L) }
        }
        val stopBtn = Button(this).apply {
            text = "Stop Alarm"
            ThemeTokens.styleActionButton(this, p, primary = false)
            setTextColor(p.negative)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = 10
            }
            setOnClickListener {
                AlarmReceiver.stopActiveAlarm(this@MainActivity)
                Toast.makeText(this@MainActivity, "Alarm stopped", Toast.LENGTH_SHORT).show()
            }
        }
        alarmRow.addView(test30Btn)
        alarmRow.addView(stopBtn)
        dashboardContent.addView(alarmRow)

        val upcomingAlarms = CalendarStorage.loadEvents(this)
            .filter { it.status == AlarmStatus.UPCOMING }
            .take(3)

        if (upcomingAlarms.isNotEmpty()) {
            dashboardContent.addView(ThemeTokens.sectionLabel(this, "Upcoming Alarms"))
            for (ev in upcomingAlarms) {
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(20, 16, 20, 16)
                    background = ThemeTokens.surfaceDrawable(p.surface, p.border, 16f, 1)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = 14 }
                }
                card.addView(TextView(this).apply {
                    text = ev.title.ifBlank { "Finance Alarm" }
                    textSize = 15f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(p.textPrimary)
                })
                card.addView(TextView(this).apply {
                    text = "${CalendarStorage.formatDateLabel(ev.startAtMillis)} · ${CalendarStorage.formatTimeLabel(ev.startAtMillis)}"
                    textSize = 12f
                    setTextColor(p.textMuted)
                    setPadding(0, 4, 0, 12)
                })
                val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                val stopItemBtn = Button(this).apply {
                    text = "Stop"
                    ThemeTokens.styleActionButton(this, p, primary = false)
                    setTextColor(p.negative)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                        .apply { rightMargin = 8 }
                    setOnClickListener {
                        AlarmReceiver.stopActiveAlarm(this@MainActivity)
                        CalendarStorage.markSkipped(this@MainActivity, ev.id)
                        renderDashboardCards()
                    }
                }
                val updateItemBtn = Button(this).apply {
                    text = "Update"
                    ThemeTokens.styleActionButton(this, p, primary = false)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                        .apply { leftMargin = 8 }
                    setOnClickListener { openUpdateAlarmDialog(ev) }
                }
                btnRow.addView(stopItemBtn)
                btnRow.addView(updateItemBtn)
                card.addView(btnRow)
                dashboardContent.addView(card)
            }
        }

        val notes = NoteStorage.loadNotes(this).filter { it.pinned && !it.archived }.take(2)
        if (notes.isNotEmpty()) {
            dashboardContent.addView(ThemeTokens.sectionLabel(this, "Pinned Notes"))
            for (note in notes) {
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(22, 18, 22, 18)
                    background = ThemeTokens.surfaceDrawable(
                        fillColor = ThemeTokens.noteSurfaceColor(this@MainActivity, note.colorHex),
                        strokeColor = if (note.pinned) p.borderStrong else p.border,
                        radiusPx = 16f,
                        strokeWidthPx = 1
                    )
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = 22 }
                    setOnClickListener {
                        startActivity(Intent(this@MainActivity, NotesActivity::class.java))
                    }
                }
                card.addView(TextView(this).apply {
                    val prefix = if (note.pinned) "Pinned · " else ""
                    text = "$prefix${note.title.ifBlank { "(Untitled)" }}"
                    textSize = 15f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(p.textPrimary)
                })

                if (note.content.isNotBlank()) {
                    val bodyBox = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(0, 8, 0, 0)
                    }
                    MarkdownRenderer.renderInto(this, bodyBox, note.content, p, maxLinesForPreview = 4)
                    card.addView(bodyBox)
                } else if (note.checklist.isNotEmpty()) {
                    card.addView(TextView(this).apply {
                        text = "${note.checklist.count { it.checked }}/${note.checklist.size} done"
                        textSize = 13f
                        setTextColor(p.textSecondary)
                        setPadding(0, 6, 0, 0)
                    })
                }
                dashboardContent.addView(card)
            }
        }
    }

    private fun openUpdateAlarmDialog(event: CalendarEventItem) {
        val p = ThemeTokens.palette(this)
        var updatedMillis = event.startAtMillis
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 24, 32, 12)
        }
        val timeBtn = TextView(this).apply {
            text = "New Time: ${CalendarStorage.formatTimeLabel(updatedMillis)}"
            ThemeTokens.stylePillChip(this, p, filled = false)
            setOnClickListener {
                val c = Calendar.getInstance().apply { timeInMillis = updatedMillis }
                TimePickerDialog(this@MainActivity, { _, h, m ->
                    val upd = Calendar.getInstance().apply {
                        timeInMillis = updatedMillis
                        set(Calendar.HOUR_OF_DAY, h)
                        set(Calendar.MINUTE, m)
                        set(Calendar.SECOND, 0)
                    }
                    updatedMillis = upd.timeInMillis
                    text = "New Time: ${CalendarStorage.formatTimeLabel(updatedMillis)}"
                }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), false).show()
            }
        }
        layout.addView(timeBtn)
        val dialog = AlertDialog.Builder(this)
            .setTitle("Update ${event.title}")
            .setView(layout)
            .setPositiveButton("Update") { _, _ ->
                CalendarStorage.updateAlarmTime(this, event.id, updatedMillis)
                renderDashboardCards()
            }
            .setNegativeButton("Cancel", null)
            .create()
        dialog.show()
        UiShell.styleDialog(dialog, this)
    }

    private fun buildCalendarCard(p: ThemePalette): LinearLayout {
        val now = Calendar.getInstance()
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 18, 20, 18)
            background = ThemeTokens.surfaceDrawable(p.surface, p.border, 18f, 1)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 20 }
        }
        card.addView(TextView(this).apply {
            text = "${CalendarStorage.formatDateLabel(now.timeInMillis)} · ${CalendarStorage.formatTimeLabel(now.timeInMillis)}"
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textPrimary)
            setPadding(0, 0, 0, 12)
            ThemeTokens.applyTabularNumbers(this)
        })

        val weekdayRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 8 }
        }
        for (label in listOf("M", "T", "W", "T", "F", "S", "S")) {
            weekdayRow.addView(TextView(this).apply {
                text = label
                textSize = 11f
                setTypeface(null, Typeface.BOLD)
                setTextColor(p.textMuted)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
        }
        card.addView(weekdayRow)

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
        val firstDayOffset = (monthCal.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7

        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        var day = 1
        var isFirstRow = true
        while (day <= daysInMonth) {
            val weekRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 8 }
            }
            for (col in 0 until 7) {
                if ((isFirstRow && col < firstDayOffset) || day > daysInMonth) {
                    weekRow.addView(Space(this).apply {
                        layoutParams = LinearLayout.LayoutParams(0, 104, 1f).apply {
                            rightMargin = 5
                            leftMargin = 5
                        }
                    })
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

                val cell = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(8, 8, 2, 8)
                    background = ThemeTokens.surfaceDrawable(
                        fillColor = if (isToday) p.accent else p.surfaceElevated,
                        strokeColor = if (hasDot && !isToday) p.borderStrong else p.border,
                        radiusPx = 12f,
                        strokeWidthPx = 1
                    )
                    layoutParams = LinearLayout.LayoutParams(0, 104, 1f).apply {
                        rightMargin = 5
                        leftMargin = 5
                    }
                    setOnClickListener {
                        showDayDetailsDialog(d, matchingEvents, matchingNotes)
                    }
                }

                cell.addView(TextView(this).apply {
                    text = "$d"
                    textSize = 12f
                    setTypeface(null, if (isToday) Typeface.BOLD else Typeface.NORMAL)
                    setTextColor(if (isToday) p.onAccent else p.textPrimary)
                    ThemeTokens.applyTabularNumbers(this)
                })
                cell.addView(TextView(this).apply {
                    text = if (hasDot) "•" else " "
                    textSize = 11f
                    gravity = Gravity.CENTER
                    setPadding(0, 2, 0, 0)
                    setTextColor(if (isToday) p.onAccent else p.textSecondary)
                })
                weekRow.addView(cell)
                day++
            }
            grid.addView(weekRow)
            isFirstRow = false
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
            append("Day $day\n\n")
            if (events.isNotEmpty()) {
                append("Events & Alarms:\n")
                for (ev in events) {
                    append("- ${CalendarStorage.formatTimeLabel(ev.startAtMillis)}: ${ev.title} [${ev.status.name}]\n")
                }
                append("\n")
            }
            if (notes.isNotEmpty()) {
                append("Notes & Reminders:\n")
                for (n in notes) {
                    val tag = if (n.pinned) "[Pinned] " else ""
                    append("- $tag${n.title.ifBlank { "(Untitled)" }}\n")
                }
            }
            if (events.isEmpty() && notes.isEmpty()) {
                append("Nothing scheduled for this day.")
            }
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Schedule Details")
            .setMessage(message.trim())
            .setPositiveButton("OK", null)
            .create()
        dialog.show()
        UiShell.styleDialog(dialog, this)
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