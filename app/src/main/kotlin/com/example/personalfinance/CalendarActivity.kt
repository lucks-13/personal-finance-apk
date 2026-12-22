package com.example.personalfinance

import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Space
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CalendarActivity : AppCompatActivity() {

    private var allEvents: MutableList<CalendarEventItem> = mutableListOf()
    private var monthOffset: Int = 0
    private var selectedDay: Int? = null

    private lateinit var pageContent: LinearLayout

    private val themeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == UiShell.ACTION_THEME_CHANGED) {
                buildScreen()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        registerThemeReceiver()
        buildScreen()
    }

    override fun onResume() {
        super.onResume()
        if (::pageContent.isInitialized) {
            allEvents = CalendarStorage.loadEvents(this)
            renderPage()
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
        allEvents = CalendarStorage.loadEvents(this)

        val rootContainer = FrameLayout(this).apply { setBackgroundColor(p.canvas) }

        val scrollView = ScrollView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            clipToPadding = false
            setPadding(22, 18, 22, 260)
        }
        ViewCompat.setOnApplyWindowInsetsListener(scrollView) { view, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(22, sysBars.top + 18, 22, sysBars.bottom + 240)
            insets
        }
        scrollView.post { ViewCompat.requestApplyInsets(scrollView) }

        pageContent = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scrollView.addView(pageContent)
        rootContainer.addView(scrollView)

        val bottomBar = UiShell.buildBottomNavBar(
            activity = this,
            currentSection = AppSection.CALENDAR,
            onQuickCreateNote = { isChecklist ->
                startActivity(
                    Intent(this, NotesActivity::class.java)
                        .putExtra("OPEN_NEW_CHECKLIST", isChecklist)
                )
            },
            onQuickCreateEvent = {
                allEvents = CalendarStorage.loadEvents(this)
                renderPage()
            },
            onQuickCreateFinance = {
                startActivity(
                    Intent(this, FinanceActivity::class.java)
                        .putExtra("OPEN_NEW_FINANCE", true)
                )
            },
            onThemeChanged = { buildScreen() }
        ).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        }
        rootContainer.addView(bottomBar)

        setContentView(rootContainer)
        renderPage()
    }

    private fun renderPage() {
        val p = ThemeTokens.palette(this)
        pageContent.removeAllViews()

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 14 }
        }
        headerRow.addView(TextView(this).apply {
            text = "Schedule"
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        if (monthOffset != 0 || selectedDay != null) {
            headerRow.addView(TextView(this).apply {
                text = "Today"
                ThemeTokens.stylePillChip(this, p, filled = false)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { rightMargin = 8 }
                setOnClickListener {
                    monthOffset = 0
                    selectedDay = null
                    renderPage()
                }
            })
        }
        headerRow.addView(TextView(this).apply {
            text = "+ Alarm"
            ThemeTokens.stylePillChip(this, p, filled = true)
            setOnClickListener { openCreateAlarmDialog() }
        })
        pageContent.addView(headerRow)

        val upcoming = allEvents.filter { it.status == AlarmStatus.UPCOMING }
        val completed = allEvents.filter { it.status == AlarmStatus.COMPLETED }
        val skipped = allEvents.filter { it.status == AlarmStatus.SKIPPED }
        pageContent.addView(buildStatsStrip(p, upcoming.size, completed.size, skipped.size))

        val monthCal = Calendar.getInstance().apply {
            add(Calendar.MONTH, monthOffset)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        pageContent.addView(buildMonthCard(p, monthCal))

        val dayFiltered = if (selectedDay != null) {
            val d = selectedDay!!
            val dayStart = (monthCal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, d) }.timeInMillis
            val dayEnd = dayStart + 86_400_000L
            val matches = allEvents.filter { it.startAtMillis in dayStart until dayEnd }
            pageContent.addView(ThemeTokens.sectionLabel(this, "Day $d Alarms (${matches.size})"))
            matches
        } else {
            null
        }

        if (dayFiltered != null) {
            if (dayFiltered.isEmpty()) {
                pageContent.addView(TextView(this).apply {
                    text = "No alarms scheduled on this day."
                    textSize = 13f
                    setTextColor(p.textMuted)
                    setPadding(4, 4, 0, 12)
                })
            } else {
                for (ev in dayFiltered) addAlarmRow(ev, ev.status.name, p)
            }
        } else {
            addAlarmSection("Upcoming", upcoming, "UPCOMING", p)
            addAlarmSection("Completed · Waiting to Delete", completed, "COMPLETED", p)
            addAlarmSection("Skipped / Unable to Ring", skipped, "SKIPPED", p)
        }
    }

    private fun buildStatsStrip(
        p: ThemePalette,
        upcomingCount: Int,
        completedCount: Int,
        skippedCount: Int
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 16 }

            fun statBox(label: String, count: Int, tint: Int, marginRight: Int): LinearLayout {
                return LinearLayout(this@CalendarActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(14, 12, 14, 12)
                    background = ThemeTokens.surfaceDrawable(p.surface, p.border, 14f, 1)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                        .apply { rightMargin = marginRight }
                    addView(TextView(this@CalendarActivity).apply {
                        text = "$count"
                        textSize = 19f
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(tint)
                        ThemeTokens.applyTabularNumbers(this)
                    })
                    addView(TextView(this@CalendarActivity).apply {
                        text = label
                        textSize = 11f
                        setTextColor(p.textMuted)
                    })
                }
            }

            addView(statBox("Upcoming", upcomingCount, p.accent, 8))
            addView(statBox("Done", completedCount, p.positive, 8))
            addView(statBox("Skipped", skippedCount, p.warning, 0))
        }
    }

    private fun buildMonthCard(p: ThemePalette, monthCal: Calendar): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 16, 18, 16)
            background = ThemeTokens.surfaceDrawable(p.surface, p.border, 18f, 1)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 12 }
        }

        val navRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 14 }
        }
        navRow.addView(TextView(this).apply {
            text = "<"
            ThemeTokens.styleIconStepper(this, p)
            setOnClickListener {
                monthOffset--
                selectedDay = null
                renderPage()
            }
        })
        navRow.addView(TextView(this).apply {
            text = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(monthCal.time)
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textPrimary)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        navRow.addView(TextView(this).apply {
            text = ">"
            ThemeTokens.styleIconStepper(this, p)
            setOnClickListener {
                monthOffset++
                selectedDay = null
                renderPage()
            }
        })
        card.addView(navRow)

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

        val todayCal = Calendar.getInstance()
        val sameMonth = monthCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
            monthCal.get(Calendar.MONTH) == todayCal.get(Calendar.MONTH)
        val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)
        val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDayOffset = (monthCal.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7

        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        var day = 1
        var firstRow = true
        while (day <= daysInMonth) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 8 }
            }
            for (col in 0 until 7) {
                if ((firstRow && col < firstDayOffset) || day > daysInMonth) {
                    row.addView(Space(this).apply {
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
                val dayEvents = allEvents.filter { it.startAtMillis in dayStart until dayEnd }
                val isSelected = selectedDay == d
                val isToday = sameMonth && d == todayDay

                val cell = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(8, 8, 2, 8)
                    background = ThemeTokens.surfaceDrawable(
                        fillColor = when {
                            isSelected -> p.accentSoft
                            isToday -> p.accent
                            else -> p.surfaceElevated
                        },
                        strokeColor = when {
                            isSelected -> p.accent
                            dayEvents.isNotEmpty() -> p.borderStrong
                            else -> p.border
                        },
                        radiusPx = 12f,
                        strokeWidthPx = if (isSelected) 2 else 1
                    )
                    layoutParams = LinearLayout.LayoutParams(0, 104, 1f).apply {
                        rightMargin = 5
                        leftMargin = 5
                    }
                    setOnClickListener {
                        selectedDay = if (selectedDay == d) null else d
                        renderPage()
                    }
                }
                cell.addView(TextView(this).apply {
                    text = "$d"
                    textSize = 12f
                    setTypeface(null, if (isToday || isSelected) Typeface.BOLD else Typeface.NORMAL)
                    setTextColor(if (isToday && !isSelected) p.onAccent else p.textPrimary)
                    ThemeTokens.applyTabularNumbers(this)
                })
                cell.addView(TextView(this).apply {
                    text = if (dayEvents.isNotEmpty()) "•" else " "
                    textSize = 11f
                    gravity = Gravity.CENTER
                    setPadding(0, 2, 0, 0)
                    setTextColor(if (isToday && !isSelected) p.onAccent else p.accent)
                })
                row.addView(cell)
                day++
            }
            grid.addView(row)
            firstRow = false
        }
        card.addView(grid)
        return card
    }

    private fun addAlarmSection(
        title: String,
        items: List<CalendarEventItem>,
        mode: String,
        p: ThemePalette
    ) {
        pageContent.addView(ThemeTokens.sectionLabel(this, "$title (${items.size})"))
        if (items.isEmpty()) {
            pageContent.addView(TextView(this).apply {
                text = "Nothing here"
                textSize = 13f
                setTextColor(p.textMuted)
                setPadding(4, 2, 0, 10)
            })
            return
        }
        for (ev in items) addAlarmRow(ev, mode, p)
    }

    private fun addAlarmRow(ev: CalendarEventItem, mode: String, p: ThemePalette) {
        val stripeColor = when (mode) {
            "COMPLETED" -> p.positive
            "SKIPPED" -> p.warning
            else -> p.accent
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 14, 18, 14)
            background = ThemeTokens.surfaceDrawable(p.surface, p.border, 16f, 1)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 12 }
        }
        row.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(8, 84).apply { rightMargin = 14 }
            background = ThemeTokens.surfaceDrawable(stripeColor, stripeColor, 999f, 0)
        })
        val info = TextView(this).apply {
            text = "${ev.title.ifBlank { "Alarm" }}\n${CalendarStorage.formatDateLabel(ev.startAtMillis)} · ${CalendarStorage.formatTimeLabel(ev.startAtMillis)}"
            textSize = 13f
            setTextColor(p.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val actionBtn = TextView(this).apply {
            text = when (mode) {
                "COMPLETED" -> "Delete Now"
                "SKIPPED" -> "Retry"
                else -> "Stop"
            }
            ThemeTokens.stylePillChip(
                this,
                p,
                filled = false,
                tintColor = if (mode == "COMPLETED") p.negative else p.warning
            )
            setOnClickListener {
                when (mode) {
                    "COMPLETED" -> {
                        CalendarStorage.deleteNow(this@CalendarActivity, ev.id)
                        Toast.makeText(this@CalendarActivity, "Deleted", Toast.LENGTH_SHORT).show()
                    }
                    "SKIPPED" -> {
                        CalendarStorage.updateAlarmTime(
                            this@CalendarActivity,
                            ev.id,
                            System.currentTimeMillis() + 300_000L
                        )
                        Toast.makeText(this@CalendarActivity, "Rescheduled +5m", Toast.LENGTH_SHORT).show()
                    }
                    else -> {
                        AlarmReceiver.stopActiveAlarm(this@CalendarActivity)
                        CalendarStorage.deleteNow(this@CalendarActivity, ev.id)
                        Toast.makeText(this@CalendarActivity, "Alarm stopped", Toast.LENGTH_SHORT).show()
                    }
                }
                allEvents = CalendarStorage.loadEvents(this@CalendarActivity)
                renderPage()
            }
        }
        row.addView(info)
        row.addView(actionBtn)
        pageContent.addView(row)
    }

    private fun openCreateAlarmDialog() {
        val p = ThemeTokens.palette(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 24, 32, 12)
        }
        val titleInput = EditText(this).apply {
            hint = "Alarm title (e.g., Rent Due)"
            setTextColor(p.textPrimary); setHintTextColor(p.textMuted)
        }
        val notesInput = EditText(this).apply {
            hint = "Notes (optional)"
            setTextColor(p.textPrimary); setHintTextColor(p.textMuted)
        }
        var chosenMillis = System.currentTimeMillis() + 600_000L
        val timeBtn = TextView(this).apply {
            text = "Time: ${CalendarStorage.formatTimeLabel(chosenMillis)}"
            ThemeTokens.stylePillChip(this, p, filled = false)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 12; bottomMargin = 12 }
            setOnClickListener {
                val c = Calendar.getInstance().apply { timeInMillis = chosenMillis }
                TimePickerDialog(this@CalendarActivity, { _, h, m ->
                    val upd = Calendar.getInstance().apply {
                        timeInMillis = chosenMillis
                        set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m); set(Calendar.SECOND, 0)
                    }
                    chosenMillis = upd.timeInMillis
                    text = "Time: ${CalendarStorage.formatTimeLabel(chosenMillis)}"
                }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), false).show()
            }
        }
        val ringCheck = CheckBox(this).apply {
            text = "Ring alarm"; isChecked = true; setTextColor(p.textPrimary)
        }
        layout.addView(titleInput); layout.addView(notesInput); layout.addView(timeBtn); layout.addView(ringCheck)

        val dialog = AlertDialog.Builder(this)
            .setTitle("New Alarm")
            .setView(layout)
            .setPositiveButton("Save") { _, _ ->
                val item = CalendarEventItem(
                    title = titleInput.text.toString().trim().ifEmpty { "Finance Alarm" },
                    notes = notesInput.text.toString().trim(),
                    startAtMillis = chosenMillis,
                    alarmEnabled = ringCheck.isChecked,
                    amountTag = "Alarm",
                    status = AlarmStatus.UPCOMING
                )
                allEvents.add(item)
                CalendarStorage.saveEvents(this, allEvents)
                CalendarAlarmScheduler.scheduleEventAlarm(this, item)
                renderPage()
            }
            .setNegativeButton("Cancel", null)
            .create()
        dialog.show()
        UiShell.styleDialog(dialog, this)
    }
}