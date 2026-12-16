package com.example.personalfinance

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView

enum class AppSection {
    DASHBOARD,
    FINANCE,
    NOTES,
    CALENDAR
}

object UiShell {

    fun buildBottomNavBar(
        activity: Activity,
        currentSection: AppSection,
        onQuickCreateNote: (Boolean) -> Unit,
        onQuickCreateEvent: () -> Unit,
        onQuickCreateFinance: () -> Unit = {}
    ): View {
        val bar = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(16, 12, 16, 16)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(Color.WHITE)
                setStroke(2, Color.parseColor("#E0E3E7"))
            }
        }

        val switcherBtn = Button(activity).apply {
            text = when (currentSection) {
                AppSection.DASHBOARD -> "Home"
                AppSection.FINANCE -> "Finance"
                AppSection.NOTES -> "Notes"
                AppSection.CALENDAR -> "Calendar"
            }
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1.2f
            ).apply {
                rightMargin = 8
            }
            setOnClickListener { view ->
                val popup = PopupMenu(activity, view)
                popup.menu.add(0, 1, 0, "Dashboard (Home)")
                popup.menu.add(0, 2, 1, "Personal Finance")
                popup.menu.add(0, 3, 2, "Keep Notes")
                popup.menu.add(0, 4, 3, "Calendar & Alarms")
                popup.setOnMenuItemClickListener { item ->
                    when (item.itemId) {
                        1 -> navigateTo(activity, MainActivity::class.java, currentSection == AppSection.DASHBOARD)
                        2 -> navigateTo(activity, FinanceActivity::class.java, currentSection == AppSection.FINANCE)
                        3 -> navigateTo(activity, NotesActivity::class.java, currentSection == AppSection.NOTES)
                        4 -> navigateTo(activity, CalendarActivity::class.java, currentSection == AppSection.CALENDAR)
                    }
                    true
                }
                popup.show()
            }
        }

        val addBtn = Button(activity).apply {
            text = "+"
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 32f
                setColor(Color.parseColor("#1A73E8"))
            }
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                0.9f
            ).apply {
                leftMargin = 6
                rightMargin = 6
            }
            setOnClickListener {
                showAddChooser(
                    activity,
                    currentSection,
                    onQuickCreateNote,
                    onQuickCreateEvent,
                    onQuickCreateFinance
                )
            }
        }

        val notesBtn = Button(activity).apply {
            text = "Notes"
            textSize = 12f
            isEnabled = currentSection != AppSection.NOTES
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                leftMargin = 6
                rightMargin = 4
            }
            setOnClickListener {
                navigateTo(activity, NotesActivity::class.java, false)
            }
        }

        val calBtn = Button(activity).apply {
            text = "Cal"
            textSize = 12f
            isEnabled = currentSection != AppSection.CALENDAR
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                0.9f
            ).apply {
                leftMargin = 4
            }
            setOnClickListener {
                navigateTo(activity, CalendarActivity::class.java, false)
            }
        }

        bar.addView(switcherBtn)
        bar.addView(addBtn)
        bar.addView(notesBtn)
        bar.addView(calBtn)

        return bar
    }

    private fun showAddChooser(
        activity: Activity,
        currentSection: AppSection,
        onQuickCreateNote: (Boolean) -> Unit,
        onQuickCreateEvent: () -> Unit,
        onQuickCreateFinance: () -> Unit
    ) {
        val options = arrayOf(
            "New Finance Entry",
            "New Keep Note",
            "New Checklist Note",
            "New Calendar Event / Alarm"
        )
        AlertDialog.Builder(activity)
            .setTitle("Add to ${currentSection.name.lowercase().replaceFirstChar { it.uppercase() }}")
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
                    2 -> {
                        if (activity is NotesActivity) onQuickCreateNote(true)
                        else activity.startActivity(
                            Intent(activity, NotesActivity::class.java).putExtra("OPEN_NEW_CHECKLIST", true)
                        )
                    }
                    3 -> {
                        if (activity is CalendarActivity) onQuickCreateEvent()
                        else activity.startActivity(
                            Intent(activity, CalendarActivity::class.java).putExtra("OPEN_NEW_EVENT", true)
                        )
                    }
                }
            }
            .show()
    }

    private fun navigateTo(activity: Activity, target: Class<out Activity>, alreadyHere: Boolean) {
        if (alreadyHere) return
        val intent = Intent(activity, target).apply {
            flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
        }
        activity.startActivity(intent)
    }

    fun cardDrawable(bgHex: String = "#FFFFFF", borderHex: String = "#DADCE0", radius: Float = 20f): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(Color.parseColor(bgHex))
            setStroke(2, Color.parseColor(borderHex))
        }
    }

    fun sectionLabel(activity: Activity, text: String): TextView {
        return TextView(activity).apply {
            this.text = text
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#5F6368"))
            setPadding(4, 14, 0, 8)
        }
    }
}