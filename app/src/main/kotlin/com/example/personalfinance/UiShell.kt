package com.example.personalfinance

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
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
            setPadding(16, 12, 16, 20)
            background = ThemeTokens.surfaceDrawable(
                fillColor = p.surface,
                strokeColor = p.border,
                radiusPx = 0f,
                strokeWidthPx = 2
            )
        }

        val switcherBtn = Button(activity).apply {
            text = when (currentSection) {
                AppSection.DASHBOARD -> "Home"
                AppSection.FINANCE -> "Finance"
                AppSection.NOTES -> "Notes"
                AppSection.CALENDAR -> "Calendar"
            }
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textPrimary)
            background = ThemeTokens.surfaceDrawable(
                fillColor = p.surfaceElevated,
                strokeColor = p.border,
                radiusPx = 14f,
                strokeWidthPx = 1
            )
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1.2f
            ).apply { rightMargin = 8 }
            setOnClickListener { view ->
                val popup = PopupMenu(activity, view)
                popup.menu.add(0, 1, 0, "Dashboard")
                popup.menu.add(0, 2, 1, "Personal Finance")
                popup.menu.add(0, 3, 2, "Notes")
                popup.menu.add(0, 4, 3, "Calendar (Dashboard)")
                popup.menu.add(1, 10, 4, "Theme: ${ThemeTokens.loadMode(activity).label}")
                popup.setOnMenuItemClickListener { item ->
                    when (item.itemId) {
                        1 -> navigateTo(activity, MainActivity::class.java, currentSection == AppSection.DASHBOARD)
                        2 -> navigateTo(activity, FinanceActivity::class.java, currentSection == AppSection.FINANCE)
                        3 -> navigateTo(activity, NotesActivity::class.java, currentSection == AppSection.NOTES)
                        4 -> navigateTo(activity, MainActivity::class.java, currentSection == AppSection.DASHBOARD)
                        10 -> openThemeChooser(activity, onThemeChanged)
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
            setTextColor(p.onAccent)
            background = ThemeTokens.surfaceDrawable(
                fillColor = p.accent,
                strokeColor = p.accent,
                radiusPx = 22f,
                strokeWidthPx = 0
            )
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                0.85f
            ).apply {
                leftMargin = 6
                rightMargin = 6
            }
            setOnClickListener {
                showAddChooser(
                    activity = activity,
                    currentSection = currentSection,
                    onQuickCreateNote = onQuickCreateNote,
                    onQuickCreateFinance = onQuickCreateFinance
                )
            }
        }

        val notesBtn = Button(activity).apply {
            text = "Notes"
            textSize = 12f
            isEnabled = currentSection != AppSection.NOTES
            setTextColor(if (isEnabled) p.textPrimary else p.textMuted)
            background = ThemeTokens.surfaceDrawable(
                fillColor = if (isEnabled) p.surfaceElevated else p.canvas,
                strokeColor = p.border,
                radiusPx = 14f,
                strokeWidthPx = 1
            )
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
            val enabled = currentSection != AppSection.DASHBOARD
            isEnabled = enabled
            setTextColor(if (enabled) p.textPrimary else p.textMuted)
            background = ThemeTokens.surfaceDrawable(
                fillColor = if (enabled) p.surfaceElevated else p.canvas,
                strokeColor = p.border,
                radiusPx = 14f,
                strokeWidthPx = 1
            )
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                0.9f
            ).apply { leftMargin = 4 }
            setOnClickListener {
                onQuickCreateEvent()
                navigateTo(activity, MainActivity::class.java, currentSection == AppSection.DASHBOARD)
            }
        }

        outer.addView(switcherBtn)
        outer.addView(addBtn)
        outer.addView(notesBtn)
        outer.addView(calBtn)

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
        onQuickCreateFinance: () -> Unit
    ) {
        val options = arrayOf(
            "New Finance Entry",
            "Create Note"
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
                    else -> Unit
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
        fillColor = android.graphics.Color.parseColor(bgHex),
        strokeColor = android.graphics.Color.parseColor(borderHex),
        radiusPx = radius,
        strokeWidthPx = 1
    )

    fun sectionLabel(activity: Activity, text: String): TextView =
        ThemeTokens.sectionLabel(activity, text)
}