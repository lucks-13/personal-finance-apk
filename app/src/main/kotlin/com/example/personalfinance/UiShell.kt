package com.example.personalfinance

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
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
        onQuickCreateFinance: () -> Unit = {},
        onThemeChanged: (() -> Unit)? = null
    ): View {
        val p = ThemeTokens.palette(activity)

        val outer = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 8, 12, 8)
            background = ThemeTokens.surfaceDrawable(
                fillColor = p.surfaceElevated,
                strokeColor = p.borderStrong,
                radiusPx = 44f,
                strokeWidthPx = 1
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = 20
                rightMargin = 20
                bottomMargin = 14
                topMargin = 6
            }
        }

        val navBtn = Button(activity).apply {
            text = when (currentSection) {
                AppSection.DASHBOARD -> "Finance"
                AppSection.FINANCE -> "Home"
                AppSection.NOTES -> "Home"
                AppSection.CALENDAR -> "Home"
            }
            textSize = 13f
            isAllCaps = false
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textPrimary)
            setPadding(12, 18, 12, 18)
            background = ThemeTokens.surfaceDrawable(
                fillColor = p.surfaceElevated,
                strokeColor = p.border,
                radiusPx = 20f,
                strokeWidthPx = 1
            )
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply { rightMargin = 12 }
            setOnClickListener {
                when (currentSection) {
                    AppSection.DASHBOARD -> navigateTo(activity, FinanceActivity::class.java, false)
                    else -> navigateTo(activity, MainActivity::class.java, false)
                }
            }
            setOnLongClickListener { view ->
                val popup = PopupMenu(activity, view)
                popup.menu.add(0, 1, 0, "Dashboard")
                popup.menu.add(0, 2, 1, "Personal Finance")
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
                true
            }
        }

        val addBtn = Button(activity).apply {
            text = "+"
            textSize = 21f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.onAccent)
            background = ThemeTokens.surfaceDrawable(
                fillColor = p.accent,
                strokeColor = p.accent,
                radiusPx = 18f,
                strokeWidthPx = 0
            )
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                0.75f
            ).apply {
                leftMargin = 4
                rightMargin = 4
            }
            setOnClickListener {
                showAddChooser(
                    activity = activity,
                    currentSection = currentSection,
                    onQuickCreateNote = onQuickCreateNote,
                    onQuickCreateEvent = onQuickCreateEvent,
                    onQuickCreateFinance = onQuickCreateFinance
                )
            }
        }

        val secondaryBtn = Button(activity).apply {
            val isNotes = currentSection == AppSection.NOTES
            text = if (isNotes) "Finance" else "Notes"
            textSize = 13f
            isAllCaps = false
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textPrimary)
            background = ThemeTokens.surfaceDrawable(
                fillColor = p.canvas,
                strokeColor = p.border,
                radiusPx = 14f,
                strokeWidthPx = 1
            )
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply { leftMargin = 10 }
            setOnClickListener {
                if (isNotes) {
                    navigateTo(activity, FinanceActivity::class.java, false)
                } else {
                    navigateTo(activity, NotesActivity::class.java, false)
                }
            }
        }

        outer.addView(navBtn)
        outer.addView(addBtn)
        outer.addView(secondaryBtn)

        return outer
    }

    private fun openThemeChooser(activity: Activity, onThemeChanged: (() -> Unit)?) {
        val modes = AppThemeMode.entries
        val labels = modes.map { it.label }.toTypedArray()
        val currentIdx = modes.indexOf(ThemeTokens.loadMode(activity)).coerceAtLeast(0)
        AlertDialog.Builder(activity)
            .setTitle("Appearance")
            .setSingleChoiceItems(labels, currentIdx) { dialog, which ->
                ThemeTokens.saveMode(activity, modes[which])
                dialog.dismiss()
                if (onThemeChanged != null) {
                    onThemeChanged()
                } else {
                    activity.recreate()
                }
            }
            .show()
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
            "Create Note"
        )
        AlertDialog.Builder(activity)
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
                    else -> {
                        onQuickCreateEvent()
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

    fun cardDrawable(
        bgHex: String = "#FFFFFF",
        borderHex: String = "#DADCE0",
        radius: Float = 20f
    ) = ThemeTokens.surfaceDrawable(
        fillColor = Color.parseColor(bgHex),
        strokeColor = Color.parseColor(borderHex),
        radiusPx = radius,
        strokeWidthPx = 1
    )

    fun sectionLabel(activity: Activity, text: String): TextView =
        ThemeTokens.sectionLabel(activity, text)
}