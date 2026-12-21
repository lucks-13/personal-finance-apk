package com.example.personalfinance

import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Calendar

enum class AppSection {
    DASHBOARD,
    FINANCE,
    NOTES,
    CALENDAR
}

object UiShell {

    const val ACTION_THEME_CHANGED = "com.example.personalfinance.ACTION_THEME_CHANGED"

    fun styleDialog(dialog: AlertDialog, activity: Activity) {
        val p = ThemeTokens.palette(activity)
        dialog.window?.setBackgroundDrawable(
            ThemeTokens.surfaceDrawable(p.surface, p.borderStrong, 26f, 1)
        )
        dialog.findViewById<TextView>(android.R.id.message)?.setTextColor(p.textSecondary)
        val titleId = activity.resources.getIdentifier("alertTitle", "id", "android")
        if (titleId != 0) {
            dialog.findViewById<TextView>(titleId)?.apply {
                setTextColor(p.textPrimary)
                setTypeface(null, Typeface.BOLD)
            }
        }
        val listView = dialog.listView
        if (listView != null) {
            listView.setBackgroundColor(p.surface)
            listView.dividerHeight = 1
            listView.post {
                for (i in 0 until listView.childCount) {
                    (listView.getChildAt(i) as? TextView)?.apply {
                        setTextColor(p.textPrimary)
                        setPadding(36, 28, 36, 28)
                    }
                }
            }
        }
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.apply {
            setTextColor(p.accent)
            setTypeface(null, Typeface.BOLD)
        }
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(p.textMuted)
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL)?.setTextColor(p.warning)
    }

    fun broadcastThemeChange(activity: Activity) {
        activity.sendBroadcast(
            Intent(ACTION_THEME_CHANGED).setPackage(activity.packageName)
        )
    }

    fun buildBottomNavBar(
        activity: Activity,
        currentSection: AppSection,
        onQuickCreateNote: (Boolean) -> Unit,
        onQuickCreateEvent: () -> Unit,
        onQuickCreateFinance: () -> Unit = {},
        onThemeChanged: (() -> Unit)? = null
    ): View {
        val p = ThemeTokens.palette(activity)

        val wrapper = FrameLayout(activity).apply {
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(24, 6, 24, 16)
        }

        val pill = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 8, 12, 8)
            background = ThemeTokens.surfaceDrawable(
                fillColor = p.navOverlay,
                strokeColor = p.borderStrong,
                radiusPx = 64f,
                strokeWidthPx = 1
            )
            elevation = 10f
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        }

        fun navTab(label: String, isActive: Boolean, onClick: () -> Unit): LinearLayout {
            return LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                minimumHeight = 112
                setPadding(6, 10, 6, 10)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener { onClick() }
                setOnLongClickListener { view ->
                    showQuickMenu(activity, currentSection, view, onThemeChanged)
                    true
                }

                val tv = TextView(activity).apply {
                    text = label
                    textSize = 11.5f
                    maxLines = 1
                    setTypeface(null, if (isActive) Typeface.BOLD else Typeface.NORMAL)
                    setTextColor(if (isActive) p.textPrimary else p.textMuted)
                    gravity = Gravity.CENTER
                }
                val indicator = View(activity).apply {
                    layoutParams = LinearLayout.LayoutParams(24, 4).apply {
                        topMargin = 6
                    }
                    background = ThemeTokens.surfaceDrawable(
                        fillColor = if (isActive) p.accent else Color.TRANSPARENT,
                        strokeColor = Color.TRANSPARENT,
                        radiusPx = 8f,
                        strokeWidthPx = 0
                    )
                }
                addView(tv)
                addView(indicator)
            }
        }

        val homeTab = navTab("Home", currentSection == AppSection.DASHBOARD) {
            navigateTo(activity, MainActivity::class.java, currentSection == AppSection.DASHBOARD)
        }
        val financeTab = navTab("Finance", currentSection == AppSection.FINANCE) {
            navigateTo(activity, FinanceActivity::class.java, currentSection == AppSection.FINANCE)
        }
        val addCircle = TextView(activity).apply {
            text = "+"
            textSize = 21f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.onAccent)
            background = ThemeTokens.surfaceDrawable(
                fillColor = p.accent,
                strokeColor = p.accent,
                radiusPx = 999f,
                strokeWidthPx = 0
            )
            layoutParams = LinearLayout.LayoutParams(96, 96).apply {
                leftMargin = 6
                rightMargin = 6
            }
            setOnClickListener {
                showAddChooser(activity, onQuickCreateNote, onQuickCreateEvent, onQuickCreateFinance)
            }
            setOnLongClickListener { view ->
                showQuickMenu(activity, currentSection, view, onThemeChanged)
                true
            }
        }
        val notesTab = navTab("Notes", currentSection == AppSection.NOTES) {
            navigateTo(activity, NotesActivity::class.java, currentSection == AppSection.NOTES)
        }
        val calendarTab = navTab("Calendar", currentSection == AppSection.CALENDAR) {
            navigateTo(activity, CalendarActivity::class.java, currentSection == AppSection.CALENDAR)
        }

        pill.addView(homeTab)
        pill.addView(financeTab)
        pill.addView(addCircle)
        pill.addView(notesTab)
        pill.addView(calendarTab)
        wrapper.addView(pill)

        return wrapper
    }

    fun openCalendarHubDialog(activity: Activity, onChanged: () -> Unit) {
        val p = ThemeTokens.palette(activity)
        val events = CalendarStorage.loadEvents(activity)
        val upcoming = events.filter { it.status == AlarmStatus.UPCOMING }
        val completed = events.filter { it.status == AlarmStatus.COMPLETED }
        val skipped = events.filter { it.status == AlarmStatus.SKIPPED }

        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 22, 28, 18)
        }

        fun addSection(title: String, items: List<CalendarEventItem>, mode: String) {
            root.addView(ThemeTokens.sectionLabel(activity, "$title (${items.size})"))
            if (items.isEmpty()) {
                root.addView(TextView(activity).apply {
                    text = "None"
                    textSize = 13f
                    setTextColor(p.textMuted)
                    setPadding(4, 4, 0, 10)
                })
                return
            }
            for (ev in items) {
                val row = LinearLayout(activity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(16, 12, 16, 12)
                    background = ThemeTokens.surfaceDrawable(p.surfaceElevated, p.border, 14f, 1)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = 10 }
                }
                val info = TextView(activity).apply {
                    text = "${ev.title.ifBlank { "Alarm" }}\n${CalendarStorage.formatDateLabel(ev.startAtMillis)} · ${CalendarStorage.formatTimeLabel(ev.startAtMillis)}"
                    textSize = 13f
                    setTextColor(p.textPrimary)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }
                val actionBtn = TextView(activity).apply {
                    text = when (mode) {
                        "COMPLETED" -> "Delete Now"
                        "SKIPPED" -> "Retry"
                        else -> "Stop"
                    }
                    ThemeTokens.styleHeaderChip(this, p, primary = false)
                    setTextColor(if (mode == "COMPLETED") p.negative else p.warning)
                    setOnClickListener {
                        when (mode) {
                            "COMPLETED" -> {
                                CalendarStorage.deleteNow(activity, ev.id)
                                Toast.makeText(activity, "Deleted", Toast.LENGTH_SHORT).show()
                            }
                            "SKIPPED" -> {
                                CalendarStorage.updateAlarmTime(
                                    activity,
                                    ev.id,
                                    System.currentTimeMillis() + 300_000L
                                )
                                Toast.makeText(activity, "Rescheduled +5m", Toast.LENGTH_SHORT).show()
                            }
                            else -> {
                                AlarmReceiver.stopActiveAlarm(activity)
                                CalendarStorage.markCompleted(activity, ev.id)
                                Toast.makeText(activity, "Marked completed", Toast.LENGTH_SHORT).show()
                            }
                        }
                        onChanged()
                        openCalendarHubDialog(activity, onChanged)
                    }
                }
                row.addView(info)
                row.addView(actionBtn)
                root.addView(row)
            }
        }

        addSection("Upcoming Alarms", upcoming, "UPCOMING")
        addSection("Completed (Waiting to Delete)", completed, "COMPLETED")
        addSection("Skipped / Unable to Ring", skipped, "SKIPPED")

        val scroll = ScrollView(activity).apply { addView(root) }
        val dialog = AlertDialog.Builder(activity)
            .setTitle("Calendar & Alarms")
            .setView(scroll)
            .setPositiveButton("+ New Alarm") { _, _ -> openCreateAlarmDialog(activity, onChanged) }
            .setNegativeButton("Close", null)
            .create()
        dialog.show()
        styleDialog(dialog, activity)
    }

    fun openCreateAlarmDialog(activity: Activity, onChanged: () -> Unit) {
        val p = ThemeTokens.palette(activity)
        val layout = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 24, 32, 12)
        }
        val titleInput = EditText(activity).apply {
            hint = "Alarm title (e.g., Rent Due)"
            setTextColor(p.textPrimary)
            setHintTextColor(p.textMuted)
        }
        val notesInput = EditText(activity).apply {
            hint = "Notes (optional)"
            setTextColor(p.textPrimary)
            setHintTextColor(p.textMuted)
        }
        val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, 10) }
        var chosenMillis = cal.timeInMillis

        val timeBtn = TextView(activity).apply {
            text = "Time: ${CalendarStorage.formatTimeLabel(chosenMillis)}"
            ThemeTokens.styleHeaderChip(this, p, primary = false)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 12; bottomMargin = 12 }
            setOnClickListener {
                val c = Calendar.getInstance().apply { timeInMillis = chosenMillis }
                TimePickerDialog(activity, { _, h, m ->
                    val upd = Calendar.getInstance().apply {
                        timeInMillis = chosenMillis
                        set(Calendar.HOUR_OF_DAY, h)
                        set(Calendar.MINUTE, m)
                        set(Calendar.SECOND, 0)
                    }
                    chosenMillis = upd.timeInMillis
                    text = "Time: ${CalendarStorage.formatTimeLabel(chosenMillis)}"
                }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), false).show()
            }
        }
        val ringCheck = CheckBox(activity).apply {
            text = "Ring alarm"
            isChecked = true
            setTextColor(p.textPrimary)
        }
        layout.addView(titleInput)
        layout.addView(notesInput)
        layout.addView(timeBtn)
        layout.addView(ringCheck)

        val dialog = AlertDialog.Builder(activity)
            .setTitle("New Alarm")
            .setView(layout)
            .setPositiveButton("Save") { _, _ ->
                val cleanTitle = titleInput.text.toString().trim().ifEmpty { "Finance Alarm" }
                val events = CalendarStorage.loadEvents(activity)
                val item = CalendarEventItem(
                    title = cleanTitle,
                    notes = notesInput.text.toString().trim(),
                    startAtMillis = chosenMillis,
                    alarmEnabled = ringCheck.isChecked,
                    amountTag = "Alarm",
                    status = AlarmStatus.UPCOMING
                )
                events.add(item)
                CalendarStorage.saveEvents(activity, events)
                CalendarAlarmScheduler.scheduleEventAlarm(activity, item)
                onChanged()
            }
            .setNegativeButton("Cancel", null)
            .create()
        dialog.show()
        styleDialog(dialog, activity)
    }

    private fun showQuickMenu(
        activity: Activity,
        currentSection: AppSection,
        anchor: View,
        onThemeChanged: (() -> Unit)?
    ) {
        val popup = PopupMenu(activity, anchor)
        popup.menu.add(0, 1, 0, "Home")
        popup.menu.add(0, 2, 1, "Finance")
        popup.menu.add(0, 3, 2, "Notes")
        popup.menu.add(1, 10, 3, "Theme: ${ThemeTokens.loadMode(activity).label}")
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> navigateTo(activity, MainActivity::class.java, currentSection == AppSection.DASHBOARD)
                2 -> navigateTo(activity, FinanceActivity::class.java, currentSection == AppSection.FINANCE)
                3 -> navigateTo(activity, NotesActivity::class.java, currentSection == AppSection.NOTES)
                10 -> openThemeChooser(activity, onThemeChanged)
            }
            true
        }
        popup.show()
    }

    private fun openThemeChooser(activity: Activity, onThemeChanged: (() -> Unit)?) {
        val modes = AppThemeMode.entries
        val labels = modes.map { it.label }.toTypedArray()
        val currentIdx = modes.indexOf(ThemeTokens.loadMode(activity)).coerceAtLeast(0)
        val dialog = AlertDialog.Builder(activity)
            .setTitle("Appearance")
            .setSingleChoiceItems(labels, currentIdx) { dlg, which ->
                ThemeTokens.saveMode(activity, modes[which])
                broadcastThemeChange(activity)
                dlg.dismiss()
                if (onThemeChanged != null) onThemeChanged() else activity.recreate()
            }
            .create()
        dialog.show()
        styleDialog(dialog, activity)
    }

    private fun showAddChooser(
        activity: Activity,
        onQuickCreateNote: (Boolean) -> Unit,
        onQuickCreateEvent: () -> Unit,
        onQuickCreateFinance: () -> Unit
    ) {
        val options = arrayOf("New Money Entry", "New Note", "New Alarm")
        val dialog = AlertDialog.Builder(activity)
            .setTitle("Quick Add")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        if (activity is FinanceActivity) onQuickCreateFinance()
                        else activity.startActivity(
                            Intent(activity, FinanceActivity::class.java).putExtra("OPEN_NEW_FINANCE", true)
                        )
                    }
                    1 -> {
                        if (activity is NotesActivity) onQuickCreateNote(false)
                        else activity.startActivity(
                            Intent(activity, NotesActivity::class.java).putExtra("OPEN_NEW_CHECKLIST", false)
                        )
                    }
                    else -> openCreateAlarmDialog(activity, onQuickCreateEvent)
                }
            }
            .create()
        dialog.show()
        styleDialog(dialog, activity)
    }

    private fun navigateTo(activity: Activity, target: Class<out Activity>, alreadyHere: Boolean) {
        if (alreadyHere) return
        activity.startActivity(
            Intent(activity, target).apply { flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT }
        )
    }

    fun cardDrawable(bgHex: String = "#FFFFFF", borderHex: String = "#DADCE0", radius: Float = 20f) =
        ThemeTokens.surfaceDrawable(Color.parseColor(bgHex), Color.parseColor(borderHex), radius, 1)

    fun sectionLabel(activity: Activity, text: String): TextView = ThemeTokens.sectionLabel(activity, text)
}